package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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
    private final RelativeLayout.LayoutParams original;
    private final TextView hint;
    private final float density;

    public static boolean enabled(Context context) {
        return android.os.Build.VERSION.SDK_INT >= 21 &&
                MainUIData.instance(context).getColorScheme().browseThemeResId == R.style.App_Theme_AppleTv_Browse;
    }

    HybridTransport(PlaybackTransportRowPresenter.ViewHolder vh) {
        holder = vh;
        PlaybackTransportRowView bar = vh.view.findViewById(R.id.transport_row);
        density = bar.getResources().getDisplayMetrics().density;
        top = (RelativeLayout) vh.mControlsDock.getParent();
        bottom = (RelativeLayout) vh.mSecondaryControlsDock.getParent();
        original = (RelativeLayout.LayoutParams) vh.mSecondaryControlsDock.getLayoutParams();
        GradientDrawable panel = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xde203044, 0xee0b1421});
        panel.setCornerRadius(dp(21));
        panel.setStroke(dp(1), 0x43ffffff);
        int start = bar.getPaddingLeft(), end = bar.getPaddingRight();
        bar.setBackground(new InsetDrawable(panel, Math.max(0, start - dp(18)), 0,
                Math.max(0, end - dp(18)), 0));
        bar.setPadding(start, dp(7), end, dp(7));
        vh.mProgressBar.setProgressColor(Color.WHITE);
        vh.mProgressBar.setSecondaryProgressColor(0x88ffffff);
        style(vh.mAdditionalInfo);
        style(vh.mTimeInfo);
        hint = new TextView(bar.getContext());
        hint.setTextColor(Color.WHITE);
        hint.setTextSize(13);
        hint.setGravity(Gravity.CENTER);
        hint.setSingleLine();
        hint.setEllipsize(TextUtils.TruncateAt.END);
        HybridType.apply(hint, 600);
        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(-2, -2);
        lp.addRule(RelativeLayout.CENTER_VERTICAL);
        lp.addRule(RelativeLayout.END_OF, R.id.controls_dock);
        lp.addRule(RelativeLayout.START_OF, R.id.additional_info);
        lp.setMarginStart(dp(6));
        lp.setMarginEnd(dp(6));
        top.addView(hint, lp);
        if (PlayerData.instance(bar.getContext()).isTooltipsEnabled()) bar.actionHint = hint;
    }

    void showLabel(CharSequence text) {
        if (PlayerData.instance(top.getContext()).isTooltipsEnabled()) hint.setText(text);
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

    void arrange(int main, int extra) {
        int width = top.getResources().getDisplayMetrics().widthPixels - dp(115);
        boolean compact = extra > 0 && main + extra <= 8 && dp(58 * (main + extra) + 200) <= width;
        ViewGroup dock = holder.mSecondaryControlsDock;
        RelativeLayout target = compact ? top : bottom;
        if (dock.getParent() != target) {
            ((ViewGroup) dock.getParent()).removeView(dock);
            RelativeLayout.LayoutParams params = original;
            if (compact) {
                params = new RelativeLayout.LayoutParams(-2, -2);
                params.addRule(RelativeLayout.END_OF, R.id.controls_dock);
                params.setMarginStart(dp(8));
            }
            target.addView(dock, params);
            RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) hint.getLayoutParams();
            lp.addRule(RelativeLayout.END_OF, compact ? R.id.secondary_controls_dock : R.id.controls_dock);
            hint.setLayoutParams(lp);
        }
        // Keep the time indicators in their own row even when all actions fit above.
        bottom.setMinimumHeight(dp(compact ? 24 : 0));
        int available = Math.max(dp(48), width - dp(165));
        int gap = Math.max(0, available - Math.min(available, dp(55 * (compact ? main + extra : main))) - dp(22));
        RelativeLayout.LayoutParams hintParams = (RelativeLayout.LayoutParams) hint.getLayoutParams();
        hintParams.removeRule(RelativeLayout.START_OF);
        hintParams.width = gap;
        hint.setLayoutParams(hintParams);
        fit(holder.mControlsVh.mControlBar, main, available);
        fit(holder.mSecondaryControlsVh.mControlBar, extra, available);
    }

    private void fit(ControlBar controls, int count, int available) {
        if (count > 0) controls.setChildMarginFromCenter(Math.min(dp(55), available / count));
    }
}
