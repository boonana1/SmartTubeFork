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

    @Override
    public void onViewCreated(View view, Bundle state) {
        FocusHighlightHelper.setupHeaderItemFocusHighlight(getBridgeAdapter(), false);
        super.onViewCreated(view, state);
        Context c = view.getContext();
        GradientDrawable panel = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xe52a3949, 0xee192330, 0xf4141e28});
        panel.setStroke(Math.max(1, dp(c, 1) / 2), 0x1affffff);
        if (android.os.Build.VERSION.SDK_INT >= 21) view.setElevation(dp(c, 6));
        panel.setCornerRadius(dp(c, 14));
        view.setBackground(new InsetDrawable(panel, dp(c, 10), dp(c, 14), 0, dp(c, 14)));
        view.setPaddingRelative(dp(c, 16), dp(c, 96), dp(c, 6), dp(c, 20));
        view.findViewById(R.id.fade_out_edge).setVisibility(View.GONE);
        VerticalGridView grid = getVerticalGridView();
        grid.setBackgroundColor(Color.TRANSPARENT);
        grid.setPadding(0, 0, 0, 0);
        grid.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
        grid.setColumnWidth(0);
        grid.setVerticalSpacing(dp(c, 2));
        grid.setClipChildren(true);
        // Leanback wraps each header in a FrameLayout. Its width must follow the drawer,
        // even while its label is measured at zero width in the compact state.
        grid.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(View child) {
                child.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
                child.setActivated(grid.getChildAdapterPosition(child) == grid.getSelectedPosition());
            }

            @Override
            public void onChildViewDetachedFromWindow(View child) {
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
            glyph.setDuplicateParentStateEnabled(true);
            if (!photo && android.os.Build.VERSION.SDK_INT >= 21) glyph.setImageTintList(colors);
            TextView label = row.findViewById(R.id.header_label);
            label.setDuplicateParentStateEnabled(true);
            label.setTextColor(colors);
            label.setTextSize(15);
            HybridType.apply(label, 500);
            row.setOnFocusChangeListener((v, focused) -> HybridType.apply(label, focused ? 700 : 500));
            label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            return holder;
        }

        @Override
        public void onBindViewHolder(Presenter.ViewHolder holder, Object item) {
            super.onBindViewHolder(holder, item);
            if (photo || !(item instanceof Row)) return;
            int icon = iconFor(((Row) item).getHeaderItem().getId());
            if (icon != 0) {
                ImageView glyph = holder.view.findViewById(R.id.header_icon);
                glyph.setImageResource(icon);
            }
        }

        private static int iconFor(long id) {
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
