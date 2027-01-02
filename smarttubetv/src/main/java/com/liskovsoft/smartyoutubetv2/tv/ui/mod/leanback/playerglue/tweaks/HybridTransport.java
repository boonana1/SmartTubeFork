package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.widget.FrameLayout;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;

/** The two control adapters retain their order, click and long-click listeners. */
public final class HybridTransport {
    private final PlaybackTransportRowPresenter.ViewHolder holder;
    private final RelativeLayout top;
    private final RelativeLayout bottom;
    private final TextView hint;
    private final TextView chapter;
    private final LinearLayout info;
    private final View header;
    private final PlaybackTransportRowView bar;
    private final float density;
    private boolean visible;

    public static boolean enabled(Context context) {
        return android.os.Build.VERSION.SDK_INT >= 21 &&
                MainUIData.instance(context).getColorScheme().browseThemeResId == R.style.App_Theme_AppleTv_Browse;
    }

    @TargetApi(21)
    HybridTransport(PlaybackTransportRowPresenter.ViewHolder vh) {
        holder = vh;
        bar = vh.view.findViewById(R.id.transport_row);
        density = bar.getResources().getDisplayMetrics().density;
        top = (RelativeLayout) vh.mControlsDock.getParent();
        bottom = (RelativeLayout) vh.mSecondaryControlsDock.getParent();
        // The row is bottom-aligned by Leanback. Give the preview area the spare
        // height so the header stays at the top even with just one action row.
        header = vh.view.findViewById(R.id.controls_card);
        FrameLayout.LayoutParams card = (FrameLayout.LayoutParams) header.getLayoutParams();
        card.gravity = Gravity.TOP;
        card.bottomMargin = 0;
        card.topMargin = dp(26);
        View stage = (View) header.getParent();
        stage.setLayoutParams(new LinearLayout.LayoutParams(-1, -2, 1));
        bar.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
        vh.view.setMinimumHeight(bar.getResources().getDisplayMetrics().heightPixels -
                bar.getResources().getDimensionPixelSize(R.dimen.lb_playback_controls_padding_bottom));
        vh.view.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xec040911, 0xb0040911, 0x00040911, 0x22040911, 0xd3040911, 0xf5040911}));
        bar.setPadding(bar.getPaddingLeft(), 0, bar.getPaddingRight(), 0);
        vh.mProgressBar.setProgressColor(0xff87d8fc);
        vh.mProgressBar.setSecondaryProgressColor(0x88ffffff);
        vh.mProgressBar.setBarHeight(dp(3));
        vh.mProgressBar.setActiveBarHeight(dp(6));
        vh.mProgressBar.setActiveRadius(dp(7));
        vh.mThumbsBar.setHybridPreview();
        vh.mThumbsBarTitle.setTextColor(Color.WHITE);
        vh.mThumbsBarTitle.setTextSize(15);
        vh.mThumbsBarTitle.setShadowLayer(dp(4), 0, dp(1), Color.BLACK);
        HybridType.apply(vh.mThumbsBarTitle, 600);
        style(vh.mAdditionalInfo);
        style(vh.mTimeInfo);
        hint = new TextView(bar.getContext());
        hint.setTextColor(0xffade4ff);
        hint.setTextSize(13);
        hint.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        hint.setMaxLines(1);
        hint.setEllipsize(TextUtils.TruncateAt.END);
        HybridType.apply(hint, 600);
        // End-aligned RelativeLayout children can consume the whole row under AT_MOST.
        // Measure the actual labels horizontally and give the hint the remainder.
        info = line(bar);
        chapter = new TextView(bar.getContext());
        chapter.setTextColor(Color.WHITE);
        chapter.setTextSize(13);
        chapter.setMaxLines(1);
        chapter.setEllipsize(TextUtils.TruncateAt.END);
        chapter.setPaddingRelative(0, 0, dp(12), 0);
        chapter.setVisibility(View.GONE);
        HybridType.apply(chapter, 600);
        info.addView(chapter, new LinearLayout.LayoutParams(0, -2, 1));
        hint.setMinHeight(dp(22));
        info.setPadding(0, 0, 0, dp(7));
        hint.setMaxWidth(Math.round(bar.getResources().getDisplayMetrics().widthPixels * .32f));
        info.addView(hint, new LinearLayout.LayoutParams(-2, -2, 1));
        top.removeView(vh.mAdditionalInfo);
        LinearLayout details = line(bar);
        move(vh.mQualityInfo, details, 12);
        // Keep the existing clock and its visibility preference.
        LinearLayout titleRow = (LinearLayout) header;
        vh.mDescriptionDock.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        move(vh.mDateTime, titleRow, 16);
        vh.mDateTime.setTextSize(15);
        vh.mAdditionalInfo.addView(details, new RelativeLayout.LayoutParams(-2, -2));
        info.addView(vh.mAdditionalInfo, new LinearLayout.LayoutParams(-2, -2));
        info.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        bar.addView(info, bar.indexOfChild(top), new LinearLayout.LayoutParams(-1, -2));
        bar.actionHint = hint;
        vh.mControlsVh.onControlsChanged = this::arrange;
        vh.mSecondaryControlsVh.onControlsChanged = this::arrange;

        // Leave both control docks independent of clock, duration and remaining time.
        bottom.removeView(vh.mTimeInfo);
        LinearLayout timeline = line(bar);
        int index = bar.indexOfChild(vh.mProgressBar);
        int height = vh.mProgressBar.getLayoutParams().height;
        bar.removeView(vh.mProgressBar);
        move(vh.mCurrentTime, timeline, 0);
        LinearLayout.LayoutParams track = new LinearLayout.LayoutParams(0, height, 1);
        track.setMargins(dp(12), 0, dp(12), 0);
        timeline.addView(vh.mProgressBar, track);
        move(vh.mTotalTime, timeline, 0);
        move(vh.mEndingTime, timeline, 14);
        timeline.setMinimumHeight(dp(37));
        bar.addView(timeline, index, new LinearLayout.LayoutParams(-1, -2));
        ((ViewGroup.MarginLayoutParams) top.getLayoutParams()).leftMargin = 0;
        ((ViewGroup.MarginLayoutParams) bottom.getLayoutParams()).leftMargin = 0;
    }

    // Use the author already present in the metadata. No extra image request.
    static void bindChannel(TextView subtitle, String author) {
        if (TextUtils.isEmpty(author) || TextUtils.isEmpty(subtitle.getText())) {
            subtitle.setCompoundDrawablesRelative(null, null, null, null);
            return;
        }
        float density = subtitle.getResources().getDisplayMetrics().density;
        String initial = author.substring(0, author.offsetByCodePoints(0, 1));
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(15 * density);
        paint.setColor(Color.WHITE);
        GradientDrawable avatar = new GradientDrawable() {
            @Override public void draw(Canvas canvas) {
                super.draw(canvas);
                canvas.drawText(initial, getBounds().exactCenterX(),
                        getBounds().exactCenterY() - (paint.ascent() + paint.descent()) / 2, paint);
            }
        };
        avatar.setShape(GradientDrawable.OVAL);
        avatar.setColor(0xff28665e);
        int size = Math.round(28 * density);
        avatar.setBounds(0, 0, size, size);
        subtitle.setCompoundDrawablePadding(Math.round(9 * density));
        subtitle.setCompoundDrawablesRelative(avatar, null, null, null);
    }

    void setChapter(CharSequence title) {
        if (TextUtils.equals(chapter.getText(), title)) return;
        chapter.setText(title);
        chapter.setVisibility(TextUtils.isEmpty(title) ? View.GONE : View.VISIBLE);
        // Keep quality right-aligned even when there is no chapter.
        ((LinearLayout.LayoutParams) hint.getLayoutParams()).weight = TextUtils.isEmpty(title) ? 1 : 0;
        info.requestLayout();
    }

    void setSeeking(boolean seeking) {
        header.setVisibility(seeking ? View.INVISIBLE : View.VISIBLE);
        info.setVisibility(seeking ? View.GONE : View.VISIBLE);
    }

    // TrackInfoFormatter2 emits the requested speed before the decoder catches up.
    // It omits the speed token at 1x. Keep this value even when quality is hidden.
    String formatQuality(String content) {
        if (content.isEmpty()) {
            bar.speedLabel = null;
            return content;
        }
        java.text.NumberFormat number = java.text.NumberFormat.getInstance();
        bar.speedLabel = number.format(1) + "×";
        String[] parts = content.split("/");
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.matches("[0-9]+([.][0-9]+)?x")) {
                float rate = Float.parseFloat(part.substring(0, part.length() - 1));
                bar.speedLabel = number.format(rate) + "×";
                parts[i] = bar.speedLabel;
                return android.text.TextUtils.join("/", parts);
            }
        }
        return content;
    }

    void refreshHint() {
        if (visible) bar.updateHint(bar.findFocus());
    }

    @TargetApi(21)
    void onOverlay(boolean show) {
        if (show) bar.updateHint(bar.findFocus());
        visible = show;
    }

    private static LinearLayout line(View parent) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    @TargetApi(21)
    private void move(TextView field, LinearLayout row, int gap) {
        ((ViewGroup) field.getParent()).removeView(field);
        field.setTextSize(13);
        field.setFontFeatureSettings("tnum");
        // Preserve room for both the focused action and the track at large text scales.
        int screen = field.getResources().getDisplayMetrics().widthPixels;
        float limit = field == holder.mQualityInfo ? .37f :
                field == holder.mDateTime || field == holder.mEndingTime ? .28f : .16f;
        field.setMaxWidth(Math.round(screen * limit));
        field.setMaxLines(1);
        field.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginStart(dp(gap));
        row.addView(field, lp);
    }

    private int dp(int value) {
        return Math.round(density * value);
    }

    private void style(View view) {
        if (view instanceof TextView) {
            TextView label = (TextView) view;
            label.setTextColor(0xffe6edf7);
            HybridType.apply(label, 500);
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) style(group.getChildAt(i));
        }
    }

    void arrange() {
        int main = holder.mControlsVh.mControlBar.getChildCount();
        int extra = holder.mSecondaryControlsVh.mControlBar.getChildCount();
        top.setVisibility(main > 0 ? View.VISIBLE : View.GONE);
        bottom.setVisibility(extra > 0 ? View.VISIBLE : View.GONE);
        boolean tips = main + extra > 0 && PlayerData.instance(top.getContext()).isTooltipsEnabled();
        hint.setVisibility(tips ? View.VISIBLE : View.GONE);
        bar.updateHint(bar.findFocus());
    }

    // IDs stay stable when the user removes actions from either adapter.
    static int group(long id) {
        if (id == R.id.action_repeat || id == R.id.action_video_speed) return 1;
        if (id == R.id.action_pip || id == R.id.action_screen_dimming) return 9;
        if (id == R.id.action_chat || id == R.id.action_search) return 10;
        if (id == R.id.action_share || id == R.id.action_seek_interval) return 2;
        if (id == R.id.action_video_zoom || id == R.id.action_rotate || id == R.id.action_flip ||
                id == R.id.action_sound_off || id == R.id.action_afr) return 3;
        if (id == R.id.lb_control_high_quality || id == R.id.action_channel) return 4;
        if (id == R.id.action_thumbs_up || id == R.id.action_thumbs_down) return 5;
        if (id == R.id.lb_control_closed_captioning || id == R.id.action_playlist_add || id == R.id.action_subscribe) return 6;
        if (id == R.id.action_info || id == R.id.action_playback_queue) return 7;
        if (id == R.id.action_content_block || id == R.id.action_video_stats) return 8;
        return 0;
    }
}
