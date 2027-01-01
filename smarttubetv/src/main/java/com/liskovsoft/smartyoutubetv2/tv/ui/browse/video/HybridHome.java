package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.annotation.TargetApi;
import android.graphics.Color;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Non-focusable hero for the current video. Leanback owns D-pad navigation. */
@TargetApi(21)
public final class HybridHome extends FrameLayout {
    static final int SURFACE = 0xff0a1018;
    private static final int PREVIEW_DELAY_MS = 400;
    private final BrowseFragment owner;
    private final RequestManager images;
    private final ImageView backdrop;
    private final TextView heading;
    private boolean compact;
    private boolean hasSearch;
    private boolean searchPage;
    private final TextView title;
    private final TextView detail;
    private final LinearLayout caption;
    private final float density;
    private final View rows;
    private final FrameLayout banner;
    private Video pending;
    private final Runnable preview = this::renderPreview;

    public HybridHome(androidx.fragment.app.Fragment fragment, View rows) {
        super(rows.getContext());
        owner = fragment instanceof BrowseFragment ? (BrowseFragment) fragment : null;
        this.rows = rows;
        density = getResources().getDisplayMetrics().density;
        images = Glide.with(fragment);
        setBackgroundColor(SURFACE);
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);

        banner = new FrameLayout(getContext());
        addView(banner, new LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        backdrop = new ImageView(getContext());
        backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
        banner.addView(backdrop, new LayoutParams(MATCH_PARENT, MATCH_PARENT));
        shade(GradientDrawable.Orientation.LEFT_RIGHT, 0xf30a1018, 0xcd0a1018, 0x770a1018, 0x290a1018, 0x080a1018);
        shade(GradientDrawable.Orientation.TOP_BOTTOM, 0x410a1018, 0x080a1018, 0x120a1018, SURFACE);

        heading = label(22, Color.WHITE);
        HybridType.apply(heading, 700);
        if (owner != null) heading.setText(R.string.header_home);
        else heading.setMaxWidth(dp(540));
        LayoutParams headingParams = new LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.START);
        headingParams.setMarginStart(dp(84));
        headingParams.topMargin = dp(14);
        banner.addView(heading, headingParams);

        caption = new LinearLayout(getContext());
        caption.setOrientation(LinearLayout.VERTICAL);
        title = label(23, Color.WHITE);
        title.setSingleLine(false);
        title.setMaxLines(2);
        title.setIncludeFontPadding(false);
        HybridType.apply(title, 700);
        detail = label(14, 0xffcbd1da);
        HybridType.apply(detail, 400);
        caption.addView(title);
        caption.addView(detail);
        LayoutParams text = new LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.START | Gravity.TOP);
        text.setMarginStart(dp(84));
        text.topMargin = dp(owner == null ? 103 : 58);
        banner.addView(caption, text);

        LayoutParams list = new LayoutParams(MATCH_PARENT, MATCH_PARENT);
        list.setMarginStart(dp(28)); // Leanback adds its own 56dp leading inset.
        addView(rows, list);

        // Clip the scrolled-off thumbnail before it reaches the navigation rail.
        rows.addOnLayoutChangeListener((view, left, top, right, bottom, ol, ot, or, ob) -> {
            int inset = dp(40);
            boolean rtl = view.getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            // The scaled suggestion row can leave a narrow edge above the selected result.
            int topInset = searchPage && !compact ? dp(4) : 0;
            view.setClipBounds(new android.graphics.Rect(rtl ? 0 : inset, topInset,
                    right - left - (rtl ? inset : 0), bottom - top));
        });
    }

    /** Standalone search has no rail. Match the native row inset and keep the search controls fixed. */
    public TextView configureSearch() {
        searchPage = true;
        // Fade into the page color before the results start, even with bright artwork.
        View fade = new View(getContext());
        fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x990a1018, 0x300a1018, 0x560a1018, 0x8c0a1018, SURFACE, SURFACE}));
        banner.addView(fade, 1, new LayoutParams(MATCH_PARENT, MATCH_PARENT));

        LinearLayout line = new LinearLayout(getContext());
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setBaselineAligned(false);
        LayoutParams bounds = new LayoutParams(MATCH_PARENT, dp(40), Gravity.START | Gravity.TOP);
        bounds.topMargin = dp(5);
        bounds.setMarginStart(dp(56));
        bounds.setMarginEnd(dp(270)); // Brand and optional clock.
        banner.removeView(heading);
        heading.setMaxWidth(dp(190));
        line.addView(heading, WRAP_CONTENT, WRAP_CONTENT);
        TextView status = label(14, 0xffcbd9ed);
        HybridType.apply(status, 500);
        status.setPaddingRelative(dp(16), 0, 0, 0);
        line.addView(status, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
        banner.addView(line, bounds);
        ((LayoutParams) caption.getLayoutParams()).setMarginStart(dp(56));
        ((LayoutParams) rows.getLayoutParams()).setMarginStart(0);
        showChannel(getResources().getString(R.string.title_search), true, true);
        return status;
    }

    /** Mounted once, behind the channel artwork labels and above the backdrop. */
    public void shadeChannelHeader() {
        View fade = new View(getContext());
        fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xb009121c, 0x8509121c, 0x0009121c}));
        banner.addView(fade, 1, new LayoutParams(MATCH_PARENT, dp(79), Gravity.TOP));
    }

    public void showChannel(String name, boolean collapse, boolean searchEnabled) {
        hasSearch = searchEnabled;
        ((LayoutParams) caption.getLayoutParams()).topMargin = dp(searchPage ? 112 : hasSearch ? 103 : 58);
        heading.setText(name);
        if (compact == collapse) return;
        compact = collapse;
        caption.setVisibility(compact ? GONE : VISIBLE);
        backdrop.setAlpha(compact ? .22f : 1f);
        requestLayout();
    }

    public int dp(int value) {
        return Math.round(value * density);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int height = MeasureSpec.getSize(heightSpec);
        int start = Math.max(dp(146), Math.round(height * 0.29f));
        if (owner == null) {
            if (hasSearch) start = Math.max(dp(193), Math.round(height * .36f));
            if (compact) start = dp(hasSearch ? 100 : 52);
        }
        caption.getLayoutParams().width = Math.round(MeasureSpec.getSize(widthSpec) * 0.57f);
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

    public void select(Video video) {
        removeCallbacks(preview);
        pending = video;
        postDelayed(preview, PREVIEW_DELAY_MS);
    }

    private void renderPreview() {
        Video video = pending;
        if (video == null) return;
        String name = video.getTitle();
        // Keep separators with the preceding word when the heading wraps.
        title.setText(name == null ? null : name.replace(" | ", "\u00a0· "));
        detail.setText(video.getSecondTitle());
        String thumbnail = video.getCardImageUrl();
        String url = TextUtils.isEmpty(video.bgImageUrl) ? thumbnail : video.bgImageUrl;
        images.load(url).disallowHardwareConfig().override(1280, 720)
                .error(images.load(thumbnail).disallowHardwareConfig().override(960, 540))
                .transition(DrawableTransitionOptions.withCrossFade(240))
                .into(backdrop);
        if (owner != null) owner.scheduleGlassRefresh();
    }

    public void clearPreview() {
        removeCallbacks(preview);
        pending = null;
        images.clear(backdrop);
        title.setText(null);
        detail.setText(null);
    }
}
