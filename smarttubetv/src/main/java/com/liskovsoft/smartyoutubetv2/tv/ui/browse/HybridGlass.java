package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.graphics.Bitmap;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.ViewTreeObserver;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.PixelCopy;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;
import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.Color;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;

/** Small shared backdrops for navigation, sheets and playback. Never draw the panel itself into its own snapshot. */
@TargetApi(21)
public final class HybridGlass {
    private HybridGlass() {}

    public static Drawable panel(View source, boolean fromEnd, float fraction, float density) {
        return surface(source == null ? null : source.getResources(), snapshot(source, fromEnd, fraction), density);
    }

    /** Keep one backdrop for the whole dialog stack, with independent drawable bounds per sheet. */
    public static final class Sheet {
        private Bitmap image;
        private Feed feed;
        private final java.util.WeakHashMap<View, Drawable> backgrounds = new java.util.WeakHashMap<>();

        public Sheet(View source, float fraction) {
            image = snapshot(source, true, fraction);
        }

        public void apply(View target) {
            Drawable background = surface(target.getResources(), image, target.getResources().getDisplayMetrics().density);
            target.setBackground(background);
            backgrounds.put(target, background);
        }

        public void loadVideo(View target, boolean left) {
            feed = new Feed(target, true, bitmap -> {
                if (image == bitmap) {
                    for (View view : backgrounds.keySet()) {
                        if (view != null && view.isShown()) view.invalidate();
                    }
                    return;
                }
                image = bitmap;
                for (View view : new java.util.ArrayList<>(backgrounds.keySet())) {
                    if (view != null && view.getBackground() == backgrounds.get(view)) apply(view);
                }
            });
            feed.fromLeft = left;
            feed.start();
        }

        public void release() {
            if (feed != null) feed.stop();
            backgrounds.clear();
        }
    }

    private static GradientDrawable tint(float density, int radius, int[] colors) {
        GradientDrawable layer = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        layer.setCornerRadius(radius * density);
        layer.setStroke(Math.max(1, Math.round(density * 0.6f)), EDGE);
        return layer;
    }

    public interface VideoBackdrop {
        void ready(Bitmap image);
    }

    private static final Executor BLUR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    public static final int GLASS_TOP = 0x75233852;
    public static final int GLASS_BOTTOM = 0x99101c30;
    public static final int EDGE = 0x59ffffff;

    // Owned by one opening. A late PixelCopy never writes into a reopened overlay.
    private static final class Frames {
        final Bitmap capture = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888);
        final Bitmap next, previous, display;
        final Canvas output, saved;
        final Paint mix = new Paint();
        final int[] pixels, scratch;

        Frames(boolean sheet) {
            int width = sheet ? 60 : 160;
            next = Bitmap.createBitmap(width, 90, Bitmap.Config.ARGB_8888);
            previous = Bitmap.createBitmap(width, 90, Bitmap.Config.ARGB_8888);
            display = Bitmap.createBitmap(width, 90, Bitmap.Config.ARGB_8888);
            output = new Canvas(display);
            saved = new Canvas(previous);
            pixels = new int[width * 90];
            scratch = new int[pixels.length];
        }

        void prepare(boolean left) {
            int width = next.getWidth();
            capture.getPixels(pixels, 0, width, left ? 0 : 160 - width, 0, width, 90);
            blur(next, pixels, scratch);
        }

        void blend(int alpha) {
            if (alpha < 255) output.drawBitmap(previous, 0, 0, null);
            mix.setAlpha(alpha);
            output.drawBitmap(next, 0, 0, mix);
        }
    }

    /** One in-flight sample per visible overlay. Never sample UI or protected surfaces. */
    public static final class Feed implements Runnable, View.OnAttachStateChangeListener,
            ViewTreeObserver.OnGlobalFocusChangeListener {
        private Frames frames;
        private GlassTiming timing;
        private long fadeStart;
        private final Runnable fade = this::step;
        private final View target;
        private final boolean sheet;
        private boolean fromLeft;
        private final VideoBackdrop callback;
        private int generation;
        private boolean running;
        private boolean sampled;
        private boolean playing;
        private int failures;

        public Feed(View target, boolean sheet, VideoBackdrop callback) {
            this.target = target;
            this.sheet = sheet;
            this.callback = callback;
        }

        public void start() {
            if (running || android.os.Build.VERSION.SDK_INT < 26) return;
            running = true;
            failures = 0;
            sampled = false;
            timing = new GlassTiming();
            target.addOnAttachStateChangeListener(this);
            if (target.isAttachedToWindow()) onViewAttachedToWindow(target);
        }

        public void stop() {
            if (!running) return;
            running = false;
            frames = null;
            MAIN.removeCallbacks(fade);
            ViewTreeObserver observer = target.getViewTreeObserver();
            if (observer.isAlive()) observer.removeOnGlobalFocusChangeListener(this);
            generation++;
            MAIN.removeCallbacks(this);
            target.removeOnAttachStateChangeListener(this);
        }

        @Override public void onViewAttachedToWindow(View view) {
            view.getViewTreeObserver().addOnGlobalFocusChangeListener(this);
            MAIN.post(this);
        }

        @Override public void onViewDetachedFromWindow(View view) {
            stop();
        }

        @Override public void onGlobalFocusChanged(View oldFocus, View newFocus) {
            if (sampled) timing.pause(SystemClock.uptimeMillis());
        }

        private boolean visible() {
            return target.isShown() && target.getWindowVisibility() == View.VISIBLE && target.hasWindowFocus();
        }

        private void step() {
            if (!running) return;
            long now = SystemClock.uptimeMillis();
            if (timing.delay(now) > 0 || !visible()) {
                // Keep the current blend while navigating. Resume from it with a fresh frame.
                playing = true;
                MAIN.postDelayed(this, Math.max(50, timing.delay(now)));
                return;
            }
            int alpha = GlassTiming.alpha(now - fadeStart);
            frames.blend(alpha);
            callback.ready(frames.display);
            if (!running) return;
            if (alpha < 255) MAIN.postDelayed(fade, 40);
            else MAIN.postDelayed(this, sheet ? 180 : 40);
        }

        @Override public void run() {
            if (!running || android.os.Build.VERSION.SDK_INT < 26) return;
            long wait = timing.delay(SystemClock.uptimeMillis());
            if (wait > 0) {
                MAIN.postDelayed(this, wait);
                return;
            }
            if (!visible()) {
                MAIN.postDelayed(this, 500);
                return;
            }
            Object active = PlaybackPresenter.instance(target.getContext()).getView();
            if (!(active instanceof PlaybackFragment)) {
                stop();
                return;
            }
            PlaybackFragment player = (PlaybackFragment) active;
            View source = player.getView() == null ? null : player.getSurfaceView();
            if (source == null || !source.isShown() || !player.isEngineInitialized()) {
                retry();
                return;
            }
            boolean wasPlaying = playing;
            playing = player.isPlaying();
            if (sampled && !playing && !wasPlaying) {
                MAIN.postDelayed(this, 500);
                return;
            }
            int token = generation;
            if (frames == null) frames = new Frames(sheet);
            Frames buffers = frames;
            sample(source, buffers.capture, frame -> {
                if (token != generation) return;
                if (frame == null) {
                    retry();
                    return;
                }
                BLUR.execute(() -> {
                    buffers.prepare(fromLeft);
                    MAIN.post(() -> {
                        if (token != generation) return;
                        failures = 0;
                        if (sampled && buffers.next.sameAs(buffers.display)) {
                            MAIN.postDelayed(this, sheet ? 500 : 350);
                            return;
                        }
                        boolean initial = !sampled;
                        sampled = true;
                        if (initial) {
                            buffers.blend(255);
                            callback.ready(buffers.display);
                            if (running) MAIN.postDelayed(this, sheet ? 500 : 350);
                        } else {
                            buffers.saved.drawBitmap(buffers.display, 0, 0, null);
                            fadeStart = SystemClock.uptimeMillis();
                            MAIN.postDelayed(fade, 40);
                        }
                    });
                });
            });
        }

        private void retry() {
            if (++failures < 3) MAIN.postDelayed(this, 500);
            else stop();
        }
    }

    @TargetApi(26)
    private static void sample(View source, Bitmap frame, VideoBackdrop callback) {
        try {
            if (source instanceof SurfaceView) {
                SurfaceView surface = (SurfaceView) source;
                if (surface.getHolder().getSurface().isValid()) {
                    PixelCopy.request(surface, frame, result ->
                            callback.ready(result == PixelCopy.SUCCESS ? frame : null), MAIN);
                    return;
                }
            } else if (source instanceof TextureView && ((TextureView) source).isAvailable()) {
                callback.ready(((TextureView) source).getBitmap(frame));
                return;
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException unavailable) {
            // The decoder surface may have been replaced while opening a menu.
        }
        callback.ready(null);
    }

    private static Drawable surface(android.content.res.Resources resources, Bitmap image, float density) {
        // The same subtle highlight remains visible even over black video and empty grids.
        GradientDrawable wash = tint(density, 15, new int[]{GLASS_TOP, 0x83142236, GLASS_BOTTOM});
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
        return blur(bitmap);
    }

    private static Bitmap blur(Bitmap bitmap) {
        int width = bitmap.getWidth(), height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        int[] temp = new int[pixels.length];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        return blur(bitmap, pixels, temp);
    }

    private static Bitmap blur(Bitmap bitmap, int[] pixels, int[] temp) {
        int width = bitmap.getWidth(), height = bitmap.getHeight();
        for (int pass = 0; pass < 3; pass++) {
            filter(pixels, temp, width, height);
            filter(temp, pixels, height, width);
        }
        // Limit the white focus halo without losing hue on dark content.
        for (int i = 0; i < pixels.length; i++) pixels[i] = compress(pixels[i]);
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return bitmap;
    }

    static int compress(int pixel) {
        int r = Color.red(pixel), g = Color.green(pixel), b = Color.blue(pixel);
        int peak = Math.max(r, Math.max(g, b));
        if (peak <= 110) return pixel;
        int level = 110 + (peak - 110) / 3;
        return Color.rgb(r * level / peak, g * level / peak, b * level / peak);
    }

    // Transpose on write so the next pass filters the other axis.
    static void filter(int[] src, int[] dst, int width, int height) {
        final int radius = 3, count = 2 * radius + 1;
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
