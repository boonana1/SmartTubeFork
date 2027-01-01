package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.Row;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.leanback.widget.FocusHighlightHelper;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.RowHeaderPresenter;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.IconHeaderItemPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.headers.ExtendedHeadersSupportFragment;

/** The same native section list stays mounted at both widths. */
public final class HybridHeaders extends ExtendedHeadersSupportFragment {
    static int dp(Context context, int value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }

    static GradientDrawable rounded(Context context, int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(context, 9));
        shape.setColor(color);
        return shape;
    }

    void refreshGlass(View content, boolean expanded) {
        View view = getView();
        if (view == null) return;
        Context c = view.getContext();
        float fraction = content == null || content.getWidth() == 0 ? 0.21f :
                Math.min(1f, (float) dp(c, expanded ? 290 : 176) / content.getWidth());
        view.setBackground(new InsetDrawable(HybridGlass.panel(content, false, fraction,
                c.getResources().getDisplayMetrics().density), dp(c, 10), dp(c, 14), 0, dp(c, 14)));
        view.setPaddingRelative(dp(c, 16), dp(c, 96), dp(c, 6), dp(c, 20));
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        FocusHighlightHelper.setupHeaderItemFocusHighlight(getBridgeAdapter(), false);
        super.onViewCreated(view, state);
        Context c = view.getContext();
        refreshGlass(null, false);
        if (android.os.Build.VERSION.SDK_INT >= 21) view.setElevation(dp(c, 6));

        view.findViewById(R.id.fade_out_edge).setVisibility(View.GONE);
        VerticalGridView grid = getVerticalGridView();
        grid.setBackgroundColor(Color.TRANSPARENT);
        grid.setPadding(0, 0, 0, 0);
        grid.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
        grid.setColumnWidth(0);
        grid.setVerticalSpacing(dp(c, 2));
        // Item move animations reset translationY when an update row is inserted.
        // The drawer retains its own width and scrim transitions.
        grid.setAnimateChildLayout(false);
        grid.setClipChildren(true);
        // Keep Settings in the same adapter and D-pad order. Only use spare
        // space when it is the final item and the whole list fits.
        Runnable placeFooter = () -> alignSettings(grid);
        grid.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> alignSettings(grid));
        // Leanback wraps each header in a FrameLayout. Its width must follow the drawer,
        // even while its label is measured at zero width in the compact state.
        grid.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(View child) {
                child.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
                // Adapter updates can finish without a change to the grid bounds.
                grid.removeCallbacks(placeFooter);
                grid.post(placeFooter);
                child.setActivated(grid.getChildAdapterPosition(child) == grid.getSelectedPosition());
            }

            @Override
            public void onChildViewDetachedFromWindow(View child) {
                child.setTranslationY(0);
                if (grid.isAttachedToWindow()) {
                    grid.removeCallbacks(placeFooter);
                    grid.post(placeFooter);
                }
                child.setActivated(false);
            }
        });
        grid.addOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child,
                                                  int position, int subposition) {
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View row = parent.getChildAt(i);
                    row.setActivated(child != null && child.itemView == row);
                }
            }
        });
    }

    private static void alignSettings(VerticalGridView grid) {
        if (grid.getAdapter() == null) return;
        int count = grid.getAdapter().getItemCount();
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            View label = child.findViewById(R.id.header_label);
            if (label == null) continue;
            boolean footer = Boolean.TRUE.equals(label.getTag(R.id.header_label))
                    && grid.getChildLayoutPosition(child) == count - 1
                    && grid.getChildCount() >= count && grid.getHeight() >= count * dp(grid.getContext(), 36) - dp(grid.getContext(), 2);
            child.setTranslationY(footer ? Math.max(0, grid.getHeight() - grid.getPaddingBottom()
                    - child.getBottom() - dp(grid.getContext(), 4)) : 0);
        }
    }

    @Override
    public void setAlignment(int offset) {
        super.setAlignment(0);
        VerticalGridView grid = getVerticalGridView();
        if (grid != null) {
            grid.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
            grid.setWindowAlignmentOffsetPercent(50);
        }
    }

    static final class Item extends IconHeaderItemPresenter {
        private final boolean photo;

        Item(int icon, String url) {
            super(icon, url);
            photo = url != null;
        }

        @Override
        public RowHeaderPresenter.ViewHolder onCreateViewHolder(ViewGroup parent) {
            RowHeaderPresenter.ViewHolder holder = super.onCreateViewHolder(parent);
            LinearLayout row = (LinearLayout) holder.view;
            Context c = row.getContext();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 34)));
            row.setAlpha(1f);
            int[] focus = {android.R.attr.state_focused};
            StateListDrawable background = new StateListDrawable();
            background.addState(focus, rounded(c, 0xfff8f8f6));
            background.addState(new int[]{android.R.attr.state_activated}, rounded(c, 0x40ffffff));
            row.setBackground(background);
            ColorStateList colors = new ColorStateList(new int[][]{focus, new int[0]},
                    new int[]{0xff101318, Color.WHITE});
            ImageView glyph = row.findViewById(R.id.header_icon);
            glyph.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 38), dp(c, 34)));
            glyph.setPadding(dp(c, 8), dp(c, 6), dp(c, 8), dp(c, 6));
            if (photo && android.os.Build.VERSION.SDK_INT >= 21) {
                glyph.setScaleType(ImageView.ScaleType.CENTER_CROP);
                glyph.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override
                    public void getOutline(View v, android.graphics.Outline outline) {
                        outline.setRoundRect(dp(c, 6), dp(c, 8), v.getWidth() - dp(c, 6),
                                v.getHeight() - dp(c, 8), dp(c, 4));
                    }
                });
                glyph.setPadding(dp(c, 6), dp(c, 8), dp(c, 6), dp(c, 8));
                glyph.setClipToOutline(true);
            }
            glyph.setDuplicateParentStateEnabled(true);
            if (!photo && android.os.Build.VERSION.SDK_INT >= 21) glyph.setImageTintList(colors);
            // Use one native marquee for the drawer. The custom header paints a
            // separate, differently measured TextView when scrolling long titles.
            row.removeView(row.findViewById(R.id.header_label));
            TextView label = new TextView(c);
            label.setId(R.id.header_label);
            label.setSingleLine();
            label.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            label.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
            label.setMarqueeRepeatLimit(-1);
            row.addView(label, new LinearLayout.LayoutParams(0, dp(c, 34), 1));
            label.setTextColor(Color.WHITE);
            label.setPaddingRelative(dp(c, 8), 0, dp(c, 3), 0);
            label.setTextSize(15);
            HybridType.apply(label, 500);
            row.setOnFocusChangeListener((v, focused) -> styleLabel(label, focused));
            return holder;
        }

        private static void styleLabel(TextView label, boolean focused) {
            Object pending = label.getTag(R.id.header_icon);
            if (pending instanceof Runnable) label.removeCallbacks((Runnable) pending);
            label.setSelected(false);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            if (focused && com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData
                    .instance(label.getContext()).isCardTextAutoScrollEnabled()) {
                Runnable scroll = () -> {
                    if (label.isShown() && ((View) label.getParent()).hasFocus()) {
                        label.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
                        label.setSelected(true);
                    }
                };
                label.setTag(R.id.header_icon, scroll);
                label.postDelayed(scroll, 2_000);
            }
            label.setTextColor(focused ? 0xff101318 : Color.WHITE);
            HybridType.apply(label, focused ? 700 : 500);
        }

        @Override
        public void onBindViewHolder(Presenter.ViewHolder holder, Object item) {
            super.onBindViewHolder(holder, item);
            TextView label = holder.view.findViewById(R.id.header_label);
            styleLabel(label, holder.view.hasFocus());
            label.setTag(R.id.header_label, item instanceof Row
                    && ((Row) item).getHeaderItem().getId() == MediaGroup.TYPE_SETTINGS);
            if (photo || !(item instanceof Row)) return;
            int icon = iconFor(((Row) item).getHeaderItem().getId());
            if (icon != 0) {
                ImageView glyph = holder.view.findViewById(R.id.header_icon);
                glyph.setImageResource(icon);
            }
        }

        static int iconFor(long id) {
            if (id == MediaGroup.TYPE_HOME) return R.drawable.hybrid_home;
            if (id == MediaGroup.TYPE_SHORTS) return R.drawable.hybrid_shorts;
            if (id == MediaGroup.TYPE_SPORTS) return R.drawable.hybrid_sports;
            if (id == MediaGroup.TYPE_LIVE) return R.drawable.hybrid_live;
            if (id == MediaGroup.TYPE_GAMING) return R.drawable.hybrid_gaming;
            if (id == MediaGroup.TYPE_MUSIC) return R.drawable.hybrid_music;
            if (id == MediaGroup.TYPE_CHANNEL_UPLOADS) return R.drawable.hybrid_channel_uploads;
            if (id == MediaGroup.TYPE_SUBSCRIPTIONS) return R.drawable.hybrid_subscriptions;
            if (id == MediaGroup.TYPE_HISTORY) return R.drawable.hybrid_history;
            if (id == MediaGroup.TYPE_USER_PLAYLISTS) return R.drawable.hybrid_user_playlists;
            if (id == MediaGroup.TYPE_MY_VIDEOS) return R.drawable.hybrid_my_videos;
            if (id == MediaGroup.TYPE_SETTINGS) return R.drawable.hybrid_settings;
            if (id == MediaGroup.TYPE_NOTIFICATIONS) return R.drawable.hybrid_notifications;
            if (id == MediaGroup.TYPE_PLAYBACK_QUEUE) return R.drawable.hybrid_playback_queue;
            if (id == MediaGroup.TYPE_NEWS) return R.drawable.hybrid_news;
            if (id == MediaGroup.TYPE_KIDS_HOME) return R.drawable.hybrid_kids_home;
            if (id == MediaGroup.TYPE_TRENDING) return R.drawable.hybrid_trending;
            if (id == MediaGroup.TYPE_BLOCKED_CHANNELS) return R.drawable.hybrid_blocked_channels;
            return 0;
        }

        @Override
        protected void onSelectLevelChanged(RowHeaderPresenter.ViewHolder holder) {
            holder.view.setAlpha(1f);
        }
    }
}
