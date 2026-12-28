package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.graphics.Bitmap;
import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.Color;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;

/** A small, static backdrop. Never draw the panel itself into its own snapshot. */
@TargetApi(21)
public final class HybridGlass {
    private HybridGlass() {}

    public static Drawable panel(View source, boolean fromEnd, float fraction, float density) {
        Bitmap image = snapshot(source, fromEnd, fraction);
        int[] colors;
        if (image == null) {
            colors = new int[]{0xf1243343, 0xf719232e};
        } else if (fromEnd) {
            colors = new int[]{0xb0172433, 0x9c101b29, 0xb3111c29};
        } else {
            // Keep the text readable while allowing adjacent thumbnail colors through.
            colors = new int[]{0x8c172433, 0x78101b29, 0x89111c29};
        }
        GradientDrawable tint = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
        tint.setCornerRadius(15 * density);
        tint.setStroke(Math.max(1, Math.round(density * 0.6f)), 0x66ffffff);
        if (image == null) return tint;
        RoundedBitmapDrawable blur = RoundedBitmapDrawableFactory.create(source.getResources(), image);
        blur.setCornerRadius(15 * density);
        blur.setFilterBitmap(true);
        if (!fromEnd) {
            android.graphics.ColorMatrix color = new android.graphics.ColorMatrix();
            color.setSaturation(1.38f);
            blur.setColorFilter(new android.graphics.ColorMatrixColorFilter(color));
        }
        return new LayerDrawable(new Drawable[]{blur, tint});
    }

    private static Bitmap snapshot(View source, boolean end, float fraction) {
        if (source == null || source.getWidth() == 0 || source.getHeight() == 0) return null;
        int w = Math.max(1, Math.round(source.getWidth() * fraction));
        int h = source.getHeight();
        boolean right = end != (source.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL);
        // Cap the working set even for 4K. Capture only once per opening.
        int height = 120;
        int width = Math.max(1, Math.round((float) w * height / h));
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xff101b29);
        canvas.scale((float) width / w, (float) height / h);
        if (right) canvas.translate(w - source.getWidth(), 0);
        try {
            source.draw(canvas);
        } catch (RuntimeException unsupported) {
            // Hardware-only bitmaps cannot be drawn on a software Canvas.
            android.util.Log.w("HybridGlass", "Backdrop unavailable; using gradient", unsupported);
            return null;
        }
        int[] pixels = new int[width * height];
        int[] temp = new int[pixels.length];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        for (int pass = 0; pass < 3; pass++) {
            filter(pixels, temp, width, height);
            filter(temp, pixels, height, width);
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return bitmap;
    }

    // Transpose on write so the next pass filters the other axis.
    static void filter(int[] src, int[] dst, int width, int height) {
        final int radius = 5, count = 2 * radius + 1;
        for (int y = 0; y < height; y++) {
            int offset = y * width;
            int r = 0, g = 0, b = 0;
            for (int x = -radius; x < width; x++) {
                int add = src[offset + Math.min(width - 1, x + radius)];
                int remove = x > 0 ? src[offset + Math.max(0, x - radius - 1)] : 0;
                int copies = x == -radius ? radius + 1 : 1;
                r += Color.red(add) * copies - Color.red(remove);
                g += Color.green(add) * copies - Color.green(remove);
                b += Color.blue(add) * copies - Color.blue(remove);
                if (x >= 0) dst[x * height + y] = Color.rgb(r / count, g / count, b / count);
            }
        }
    }
}
