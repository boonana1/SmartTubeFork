package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.leanback.widget.TitleViewAdapter;
import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** Standalone screens have no BrowseFragment parent. Only the overlay changes width. */
@TargetApi(21)
public final class HybridDetailRail extends FrameLayout implements ViewTreeObserver.OnGlobalFocusChangeListener {
    private final View content;
    private final View shade;
    private final HybridTitle title;
    private final ScrollView panel;
    private final LinearLayout sections;
    private View previous;
    private View currentRow;
    private View firstRow;
    private boolean open;

    public static void attach(FrameLayout root, View content) {
        root.addView(new HybridDetailRail(root.getContext(), content), -1, -1);
    }

    private int dp(int value) {
        return HybridHeaders.dp(getContext(), value);
    }

    private HybridDetailRail(Context context, View content) {
        super(context);
        this.content = content;
        shade = new View(context);
        shade.setBackgroundColor(0x70000000);
        shade.setAlpha(0);
        addView(shade, -1, -1);

        FrameLayout surface = new FrameLayout(context);
        surface.setBackground(HybridGlass.panel(null, false, .2f, getResources().getDisplayMetrics().density));
        LayoutParams bounds = new LayoutParams(dp(50), -1, Gravity.START | Gravity.TOP);
        bounds.setMarginStart(dp(10));
        bounds.topMargin = bounds.bottomMargin = dp(14);
        addView(surface, bounds);

        panel = new ScrollView(context);
        panel.setFocusable(false);
        panel.setVerticalScrollBarEnabled(false);
        panel.setFillViewport(true);
        sections = new LinearLayout(context);
        sections.setOrientation(LinearLayout.VERTICAL);
        panel.addView(sections, -1, -2);
        LayoutParams list = new LayoutParams(-1, -1);
        list.topMargin = dp(80);
        list.bottomMargin = dp(4);
        list.setMarginStart(dp(6));
        list.setMarginEnd(dp(6));
        surface.addView(panel, list);

        title = new HybridTitle(context);
        title.setOnSearchClickedListener(v -> SearchPresenter.instance(context).startSearch(null));
        addView(title);
        findViewById(R.id.title_orb).setOnKeyListener(this::handleRailKey);
        findViewById(R.id.account_orb).setOnKeyListener(this::handleRailKey);

        BrowsePresenter browse = BrowsePresenter.instance(context);
        if (browse.getView() instanceof BrowseFragment) {
            for (SectionHeaderItem header : ((BrowseFragment) browse.getView()).visibleHeaders()) {
                addSection(header, browse);
            }
        }
    }

    private void addSection(SectionHeaderItem header, BrowsePresenter browse) {
        Context c = getContext();
        int id = (int) header.getId();
        boolean current = browse.getCurrentSection() != null && id == browse.getCurrentSection().getId();
        LinearLayout row = new LinearLayout(c);
        if (firstRow == null) firstRow = row;
        if (current) currentRow = row;
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setContentDescription(header.getName());
        ImageView icon = new ImageView(c);
        int res = HybridHeaders.Item.iconFor(id);
        boolean thumbnail = res == 0 && !TextUtils.isEmpty(header.getIconUrl());
        if (thumbnail) Glide.with(c).load(header.getIconUrl()).override(dp(26), dp(18)).into(icon);
        else if (res != 0 || header.getResId() > 0) icon.setImageResource(res != 0 ? res : header.getResId());
        icon.setPadding(dp(7), dp(7), dp(7), dp(7));
        row.addView(icon, dp(38), dp(34));
        TextView label = new TextView(c);
        HybridType.apply(label, 500);
        label.setTextSize(15);
        label.setText(header.getName());
        label.setSingleLine();
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPaddingRelative(dp(8), 0, dp(6), 0);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
        OnFocusChangeListener style = (v, focus) -> {
            int color = focus ? Color.BLACK : Color.WHITE;
            row.setBackground(HybridHeaders.rounded(c, focus ? Color.WHITE : current ? 0x44ffffff : 0));
            label.setTextColor(color);
            if (!thumbnail) icon.setColorFilter(color);
        };
        row.setOnFocusChangeListener(style);
        style.onFocusChange(row, false);
        row.setOnClickListener(v -> browse.selectSection(id));
        row.setOnLongClickListener(v -> {
            browse.onSectionLongPressed(id);
            return true;
        });
        row.setOnKeyListener(this::handleRailKey);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(34));
        lp.topMargin = dp(2);
        if (res == R.drawable.hybrid_settings) {
            sections.addView(new View(c), new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        sections.addView(row, lp);
    }

    private boolean handleRailKey(View view, int code, KeyEvent event) {
        // The channel microphone is closer to the first section than the scaled search orb.
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            View search = title.findViewById(R.id.title_orb);
            View account = title.findViewById(R.id.account_orb);
            View lastAction = search.isShown() && search.isFocusable() ? search : account;
            if (view == firstRow && code == KeyEvent.KEYCODE_DPAD_UP) {
                if (lastAction.isShown()) lastAction.requestFocus();
                return true;
            }
            if (view == lastAction && code == KeyEvent.KEYCODE_DPAD_DOWN && firstRow != null) {
                return firstRow.requestFocus();
            }
        }
        int inward = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        if (code != KeyEvent.KEYCODE_BACK && code != inward) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            if (previous == null || !previous.isShown() || !previous.requestFocus()) content.requestFocus();
        }
        return true;
    }

    @Override public void onGlobalFocusChanged(View old, View next) {
        boolean expand = panel.hasFocus() || findViewById(R.id.title_orb).hasFocus()
                || findViewById(R.id.account_orb).hasFocus();
        if (open == expand) return;
        open = expand;
        if (open) {
            previous = old;
            // Geometric focus search often chooses the update badge opposite the first card.
            if (currentRow != null && old != null && next != currentRow) {
                post(() -> {
                    if (open && findFocus() == next) currentRow.requestFocus();
                });
            }
        }
        title.expand(open);
        shade.animate().alpha(open ? 1f : 0f).setDuration(150).start();
        View surface = (View) panel.getParent();
        surface.getLayoutParams().width = dp(open ? 194 : 50);
        surface.setBackground(HybridGlass.panel(open ? content : null, false, .21f,
                getResources().getDisplayMetrics().density));
        surface.requestLayout();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // NavigateTitleView requires a window token to initialise the account and clock.
        title.post(() -> {
            if (title.isAttachedToWindow()) title.updateComponentsVisibility(TitleViewAdapter.FULL_VIEW_VISIBLE);
        });
        getViewTreeObserver().addOnGlobalFocusChangeListener(this);
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnGlobalFocusChangeListener(this);
        super.onDetachedFromWindow();
    }
}
