package com.liskovsoft.smartyoutubetv2.tv.ui.browse.settings;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;

/** Category focus only previews. OK and Right both use the original, password-checked click. */
@TargetApi(21)
final class HybridSettings extends Presenter {
    private LinearLayout details;
    private int columnWidth;

    private static int dp(Context c, int value) {
        return Math.round(c.getResources().getDisplayMetrics().density * value);
    }

    private static GradientDrawable background(Context c, int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(c, 10));
        return shape;
    }

    private static TextView label(Context c, int size, int weight) {
        TextView text = new TextView(c);
        text.setTextColor(Color.WHITE);
        text.setTextSize(size);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setSingleLine();
        text.setEllipsize(TextUtils.TruncateAt.END);
        HybridType.apply(text, weight);
        return text;
    }

    void attach(View root, VerticalGridView grid) {
        Context c = root.getContext();
        root.setBackgroundColor(0xff0a1018);
        FrameLayout dock = root.findViewById(R.id.browse_grid_dock);
        columnWidth = Math.round(c.getResources().getDisplayMetrics().widthPixels * .32f);
        TextView heading = label(c, 22, 700);
        heading.setText(R.string.header_settings);
        FrameLayout.LayoutParams top = new FrameLayout.LayoutParams(-2, dp(c, 56), Gravity.START);
        top.setMarginStart(dp(c, 84));
        dock.addView(heading, top);

        FrameLayout.LayoutParams left = new FrameLayout.LayoutParams(columnWidth, -1, Gravity.TOP | Gravity.START);
        left.setMarginStart(dp(c, 84));
        left.topMargin = dp(c, 60);
        left.bottomMargin = dp(c, 14);
        grid.setLayoutParams(left);
        grid.setColumnWidth(0);
        grid.setVerticalSpacing(dp(c, 2));
        int gap = dp(c, 6);
        grid.setPadding(gap, gap, gap, gap);
        grid.setBackground(background(c, 0xff172332));

        details = new LinearLayout(c);
        details.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams right = new FrameLayout.LayoutParams(-1, -1, Gravity.TOP | Gravity.START);
        right.setMarginStart(dp(c, 116) + columnWidth);
        right.setMarginEnd(dp(c, 36));
        right.topMargin = dp(c, 70);
        dock.addView(details, right);
    }

    void detach() {
        details = null;
    }

    void preview(SettingsItem item) {
        if (details == null) return;
        Context c = details.getContext();
        details.removeAllViews();
        TextView name = label(c, 21, 700);
        name.setText(item.title);
        details.addView(name, -1, dp(c, 50));
        if (GeneralData.instance(c).getSettingsPassword() != null) {
            line(c, R.string.enter_settings_password, "");
            return;
        }
        // Never call a settings presenter on focus. Some categories start external activities.
        if (item.imageResId == R.drawable.settings_main_ui) {
            MainUIData data = MainUIData.instance(c);
            line(c, R.string.color_scheme, c.getString(data.getColorScheme().nameResId));
            line(c, R.string.scale_ui, Math.round(100 * data.getUIScale()) + "%");
            line(c, R.string.video_grid_scale, Math.round(100 * data.getVideoGridScale()) + "%");
        }
        for (int topic : topics(item.imageResId)) line(c, topic, "");
        TextView open = label(c, 15, 500);
        open.setText("OK    ›");
        open.setGravity(Gravity.CENTER);
        open.setBackground(background(c, 0xff253448));
        LinearLayout.LayoutParams button = new LinearLayout.LayoutParams(dp(c, 85), dp(c, 34));
        button.topMargin = dp(c, 16);
        details.addView(open, button);
    }

    // Localized topic hints only. The actual preference list is built by the original presenter.
    private int[] topics(int icon) {
        if (icon == R.drawable.settings_account) return new int[]{R.string.dialog_account_list, R.string.dialog_add_account};
        if (icon == R.drawable.settings_cast) return new int[]{R.string.remote_control_dial, R.string.dialog_add_device};
        if (icon == R.drawable.settings_language) return new int[]{R.string.dialog_select_language, R.string.dialog_select_country};
        if (icon == R.drawable.settings_app) return new int[]{R.string.side_panel_sections, R.string.hide_shorts_everywhere};
        if (icon == R.drawable.settings_player) return new int[]{R.string.player_ok_button_behavior, R.string.player_toggle_speed};
        if (icon == R.drawable.settings_afr) return new int[]{R.string.auto_frame_rate_pause, R.string.auto_frame_rate_modes};
        if (icon == R.drawable.settings_subtitles) return new int[]{R.string.subtitle_language, R.string.subtitle_style};
        if (icon == R.drawable.settings_search) return new int[]{R.string.speech_engine, R.string.search_exit_shortcut};
        if (icon == R.drawable.settings_block) return new int[]{R.string.content_block_action_type, R.string.sponsor_color_markers};
        if (icon == R.drawable.settings_dearrow) return new int[]{R.string.crowdsoursed_titles, R.string.crowdsourced_thumbnails};
        if (icon == R.drawable.settings_backup) return new int[]{R.string.app_backup, R.string.app_restore};
        if (icon == R.drawable.settings_about) return new int[]{R.string.app_name};
        return new int[0];
    }

    private void line(Context c, int title, String value) {
        LinearLayout row = new LinearLayout(c);
        TextView text = label(c, 15, 500);
        text.setText(title);
        row.addView(text, new LinearLayout.LayoutParams(0, -1, 1));
        TextView selected = label(c, 14, 400);
        selected.setTextColor(0xffa4c6ea);
        selected.setText(value);
        row.addView(selected, -2, -1);
        details.addView(row, -1, dp(c, 42));
        View rule = new View(c);
        rule.setBackgroundColor(0x20ffffff);
        details.addView(rule, -1, 1);
    }

    @Override public ViewHolder onCreateViewHolder(ViewGroup parent) {
        Context c = parent.getContext();
        LinearLayout row = new LinearLayout(c);
        row.setLayoutParams(new ViewGroup.LayoutParams(columnWidth - dp(c, 12), dp(c, 35)));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        ImageView icon = new ImageView(c);
        icon.setColorFilter(Color.WHITE);
        row.addView(icon, dp(c, 38), dp(c, 20));
        TextView name = label(c, 15, 500);
        row.addView(name, new LinearLayout.LayoutParams(0, -1, 1));
        TextView arrow = label(c, 18, 500);
        arrow.setText("›");
        row.addView(arrow, dp(c, 20), -1);
        row.setOnFocusChangeListener((view, focus) -> {
            int color = focus ? Color.BLACK : Color.WHITE;
            row.setBackground(focus ? background(c, Color.WHITE) : null);
            icon.setColorFilter(color);
            name.setTextColor(color);
            arrow.setTextColor(color);
        });
        row.setOnKeyListener((v, code, event) -> {
            int enter = v.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL
                    ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
            if (code != enter) return false;
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) v.performClick();
            return true;
        });
        return new ViewHolder(row);
    }

    @Override public void onBindViewHolder(ViewHolder holder, Object value) {
        SettingsItem item = (SettingsItem) value;
        LinearLayout row = (LinearLayout) holder.view;
        ((ImageView) row.getChildAt(0)).setImageResource(item.imageResId > 0 ? item.imageResId : 0);
        ((TextView) row.getChildAt(1)).setText(item.title);
    }

    @Override public void onUnbindViewHolder(ViewHolder holder) {}
}
