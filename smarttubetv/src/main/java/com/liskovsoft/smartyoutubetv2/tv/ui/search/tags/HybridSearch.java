package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags;

import android.annotation.TargetApi;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextClock;
import android.widget.TextView;

import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.HybridHome;
import com.liskovsoft.smartyoutubetv2.tv.ui.channel.HybridChannelSearch;

/** Decorations only. The original SearchBar and RowsSupportFragment still own focus and input. */
@TargetApi(21)
final class HybridSearch {
    private final FrameLayout root;
    private final View results;
    private final HybridHome hero;
    private final TextView status;
    private final TextView editor;
    private TextView error;
    private String filters = "";
    private Video selected;
    private Video shown;
    private final Runnable refresh = this::refreshPreview;
    private final ViewTreeObserver.OnGlobalFocusChangeListener focus = (old, next) -> schedule();

    HybridSearch(SearchTagsFragment fragment, FrameLayout root) {
        this.root = root;
        results = root.findViewById(R.id.lb_results_frame);
        // Keep the fragment container and its ID intact, with the original bar above it.
        root.removeView(results);
        hero = new HybridHome(fragment, results);
        status = hero.configureSearch();
        editor = root.findViewById(R.id.lb_search_text_editor);
        root.addView(hero, 0, new FrameLayout.LayoutParams(-1, -1));
        styleBar(root.findViewById(R.id.lb_search_bar));
        addBrand();
        root.getViewTreeObserver().addOnGlobalFocusChangeListener(focus);
    }

    void showError() {
        if (error == null) {
            error = new TextView(root.getContext());
            error.setTextColor(0xffe6edf7);
            error.setGravity(Gravity.CENTER);
            error.setTextSize(17);
            error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            HybridType.apply(error, 500);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
            lp.setMarginStart(hero.dp(130));
            lp.setMarginEnd(hero.dp(130));
            lp.topMargin = hero.dp(24);
            root.addView(error, lp);
        }
        error.setVisibility(View.VISIBLE);
        error.setText(R.string.hybrid_search_load_error);
    }

    void hideError() {
        if (error != null) error.setVisibility(View.GONE);
    }

    void setFilters(String summary) {
        filters = summary;
        updateHint(editor.getText());
    }

    void updateHint(CharSequence query) {
        if (!TextUtils.isEmpty(filters)) {
            status.setText(filters);
        } else if (TextUtils.isEmpty(query) && root.findViewById(R.id.lb_search_bar_speech_orb).getVisibility() == View.VISIBLE) {
            status.setText(R.string.search_voice_tip);
        } else {
            status.setText(null);
        }
    }

    private void styleBar(View bar) {
        FrameLayout.LayoutParams bounds = new FrameLayout.LayoutParams(-1, hero.dp(60));
        bounds.setMarginStart(hero.dp(52));
        bounds.setMarginEnd(hero.dp(36));
        bounds.topMargin = hero.dp(39);
        bar.setLayoutParams(bounds);
        View mic = bar.findViewById(R.id.lb_search_bar_speech_orb);
        ((ViewGroup.MarginLayoutParams) mic.getLayoutParams()).setMarginStart(0);
        View field = bar.findViewById(R.id.lb_search_bar_items);
        RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) field.getLayoutParams();
        params.width = ViewGroup.LayoutParams.MATCH_PARENT;
        params.addRule(RelativeLayout.START_OF, R.id.search_settings_orb);
        params.setMarginStart(hero.dp(8));
        params.setMarginEnd(hero.dp(8));
        HybridChannelSearch.style(bar);
    }

    private void addBrand() {
        TextView brand = new TextView(root.getContext());
        brand.setText("SmartTube");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(17);
        HybridType.apply(brand, 700);
        LinearLayout group = new LinearLayout(root.getContext());
        group.setGravity(Gravity.CENTER_VERTICAL);
        TextView play = new TextView(root.getContext());
        play.setText("\u25b6");
        play.setTextSize(11);
        play.setTextColor(Color.WHITE);
        play.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable badge = new android.graphics.drawable.GradientDrawable();
        badge.setCornerRadius(hero.dp(9));
        badge.setColor(0xffef2228);
        play.setBackground(badge);
        group.addView(play, hero.dp(27), hero.dp(18));
        brand.setPaddingRelative(hero.dp(7), 0, 0, 0);
        group.addView(brand);
        if (GeneralData.instance(root.getContext()).isGlobalClockEnabled()) {
            TextClock clock = new TextClock(root.getContext());
            clock.setTextSize(16);
            clock.setTextColor(Color.WHITE);
            clock.setPaddingRelative(hero.dp(20), 0, 0, 0);
            HybridType.apply(clock, 500);
            group.addView(clock);
        }
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-2, hero.dp(48), Gravity.TOP | Gravity.END);
        params.setMarginEnd(hero.dp(48));
        root.addView(group, params);
    }

    void align(VerticalGridView grid) {
        // The hero already reserves space for the bar. Leave room for the row title only.
        grid.setWindowAlignmentOffset(hero.dp(36));
        schedule();
    }

    void select(Video video) {
        selected = video;
        schedule();
    }

    private void schedule() {
        // Row selection can fire inside RecyclerView layout, before focus has settled.
        root.removeCallbacks(refresh);
        root.post(refresh);
    }

    private void refreshPreview() {
        Video next = results.hasFocus() ? selected : null;
        if (shown == next) return;
        shown = next;
        hero.showChannel(root.getResources().getString(R.string.title_search), next == null, true);
        if (next == null) hero.clearPreview();
        else hero.select(next);
    }

    void release() {
        root.getViewTreeObserver().removeOnGlobalFocusChangeListener(focus);
        root.removeCallbacks(refresh);
        hero.clearPreview();
    }
}
