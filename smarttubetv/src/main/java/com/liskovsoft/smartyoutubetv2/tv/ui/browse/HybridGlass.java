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
        return surface(source == null ? null : source.getResources(), snapshot(source, fromEnd, fraction), density);
    }

    /** Keep one backdrop for the whole dialog stack, with independent drawable bounds per sheet. */
    public static final class Sheet {
        private final Bitmap image;

        public Sheet(View source, float fraction) {
            image = snapshot(source, true, fraction);
        }

        public Drawable background(View target) {
            return surface(target.getResources(), image, target.getResources().getDisplayMetrics().density);
        }
    }

    private static GradientDrawable tint(float density, int radius, int[] colors) {
        GradientDrawable layer = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        layer.setCornerRadius(radius * density);
        layer.setStroke(Math.max(1, Math.round(density * 0.6f)), 0x4dffffff);
        return layer;
    }

    /** Video may be in a separate SurfaceView. Never sample or freeze a video frame. */
    public static Drawable transport(float density) {
        return tint(density, 17, new int[]{0x84243548, 0x730d1928, 0x90132234});
    }

    private static Drawable surface(android.content.res.Resources resources, Bitmap image, float density) {
        // The same subtle highlight remains visible even over black video and empty grids.
        GradientDrawable wash = tint(density, 15, new int[]{0xa337506b, 0x90122133, 0xaa182b40});
        Drawable base;
        if (image == null) {
            GradientDrawable fallback = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xe7233449, 0xf0091321, 0xe8203146});
            fallback.setCornerRadius(15 * density);
            base = fallback;
        } else {
            RoundedBitmapDrawable blur = RoundedBitmapDrawableFactory.create(resources, image);
            blur.setCornerRadius(15 * density);
            blur.setFilterBitmap(true);
            android.graphics.ColorMatrix color = new android.graphics.ColorMatrix();
            color.setSaturation(1.32f);
            blur.setColorFilter(new android.graphics.ColorMatrixColorFilter(color));
            base = blur;
        }
        return new LayerDrawable(new Drawable[]{base, wash});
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
