package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.annotation.TargetApi;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.Row;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.SectionHeaderItem;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** A non-focusable backdrop and compact section indicator. Leanback owns D-pad navigation. */
@TargetApi(21)
final class HybridHome extends FrameLayout {
    private static final int SURFACE = 0xff0a1018;
    private static final int PREVIEW_DELAY_MS = 400;
    private final BrowseFragment browse;
    private final RequestManager images;
    private final ImageView backdrop;
    private final TextView title;
    private final TextView detail;
    private final LinearLayout rail;
    private final float density;
    private final View rows;
    private final FrameLayout banner;
    private Video pending;
    private final Runnable preview = this::renderPreview;

    HybridHome(BrowseFragment browse, View rows) {
        super(rows.getContext());
        this.browse = browse;
        this.rows = rows;
        density = getResources().getDisplayMetrics().density;
        images = Glide.with(browse);
        setBackgroundColor(SURFACE);
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);

        banner = new FrameLayout(getContext());
        addView(banner, new LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        backdrop = new ImageView(getContext());
        backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
        banner.addView(backdrop, new LayoutParams(MATCH_PARENT, MATCH_PARENT));
        shade(GradientDrawable.Orientation.LEFT_RIGHT, 0xff0a1018, 0x990a1018, 0x150a1018);
        shade(GradientDrawable.Orientation.TOP_BOTTOM, 0x740a1018, 0x000a1018, SURFACE);

        LinearLayout caption = new LinearLayout(getContext());
        caption.setOrientation(LinearLayout.VERTICAL);
        title = label(29, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        detail = label(15, 0xffcbd1da);
        caption.addView(title);
        caption.addView(detail);
        LayoutParams text = new LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL);
        text.setMarginStart(dp(84));
        text.setMarginEnd(dp(60));
        banner.addView(caption, text);

        LayoutParams list = new LayoutParams(MATCH_PARENT, MATCH_PARENT);
        list.setMarginStart(dp(28)); // Leanback adds its own 56dp leading inset.
        addView(rows, list);

        rail = new LinearLayout(getContext());
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.CENTER_HORIZONTAL);
        rail.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        rail.setBackground(panel(0xdf24313e, 0xed151e29, 13));
        LayoutParams sidebar = new LayoutParams(dp(48), MATCH_PARENT, Gravity.START);
        sidebar.setMarginStart(dp(12));
        sidebar.topMargin = dp(62);
        sidebar.bottomMargin = dp(16);
        addView(rail, sidebar);
        showRail(!browse.isShowingHeaders());
    }

    int dp(int value) {
        return Math.round(value * density);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int height = MeasureSpec.getSize(heightSpec);
        int start = Math.max(dp(120), Math.round(height * 0.30f));
        ((LayoutParams) rows.getLayoutParams()).topMargin = start;
        banner.getLayoutParams().height = start + dp(40);
        super.onMeasure(widthSpec, heightSpec);
    }

    private TextView label(int size, int color) {
        TextView text = new TextView(getContext());
        text.setTextSize(size);
        text.setTextColor(color);
        text.setSingleLine();
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setShadowLayer(dp(4), 0, dp(1), Color.BLACK);
        return text;
    }

    private void shade(GradientDrawable.Orientation direction, int... colors) {
        View layer = new View(getContext());
        layer.setBackground(new GradientDrawable(direction, colors));
        banner.addView(layer, new LayoutParams(MATCH_PARENT, MATCH_PARENT));
    }

    private GradientDrawable panel(int top, int bottom, int radius) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    void showRail(boolean collapsed) {
        rail.removeAllViews();
        rail.setVisibility(collapsed ? VISIBLE : INVISIBLE);
        if (!collapsed) return;
        ObjectAdapter sections = browse.getAdapter();
        if (sections == null) return;
        // Show a compact subset of enabled shortcuts in the user's configured order.
        for (int i = 0; i < sections.size(); i++) {
            Object entry = sections.get(i);
            if (!(entry instanceof Row)) continue;
            HeaderItem header = ((Row) entry).getHeaderItem();
            if (!(header instanceof SectionHeaderItem)) continue;
            long id = header.getId();
            if (id != MediaGroup.TYPE_HOME && id != MediaGroup.TYPE_SUBSCRIPTIONS
                    && id != MediaGroup.TYPE_HISTORY && id != MediaGroup.TYPE_MUSIC
                    && id != MediaGroup.TYPE_CHANNEL_UPLOADS && id != MediaGroup.TYPE_SETTINGS) continue;
            int icon = ((SectionHeaderItem) header).getResId();
            if (icon <= 0) continue;
            FrameLayout slot = new FrameLayout(getContext());
            ImageView glyph = new ImageView(getContext());
            glyph.setImageResource(icon);
            glyph.setColorFilter(Color.WHITE);
            glyph.setPadding(dp(7), dp(7), dp(7), dp(7));
            if (id == MediaGroup.TYPE_HOME) glyph.setBackground(panel(0x55ffffff, 0x33ffffff, 10));
            slot.addView(glyph, new LayoutParams(dp(36), dp(36), Gravity.CENTER));
            rail.addView(slot, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1));
        }
    }

    void select(Video video) {
        removeCallbacks(preview);
        pending = video;
        postDelayed(preview, PREVIEW_DELAY_MS);
    }

    private void renderPreview() {
        Video video = pending;
        if (video == null) return;
        title.setText(video.getTitle());
        detail.setText(video.getSecondTitle());
        String thumbnail = video.getCardImageUrl();
        String url = TextUtils.isEmpty(video.bgImageUrl) ? thumbnail : video.bgImageUrl;
        images.load(url).override(1280, 720)
                .error(images.load(thumbnail).override(960, 540))
                .transition(DrawableTransitionOptions.withCrossFade(240))
                .into(backdrop);
    }

    void clearPreview() {
        removeCallbacks(preview);
        pending = null;
        images.clear(backdrop);
        title.setText(null);
        detail.setText(null);
    }
}
