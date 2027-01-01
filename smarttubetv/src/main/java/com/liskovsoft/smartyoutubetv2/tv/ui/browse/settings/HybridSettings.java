package com.liskovsoft.smartyoutubetv2.tv.ui.browse.settings;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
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
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;

/** Category focus only previews. OK and Right both use the original, password-checked click. */
@TargetApi(21)
final class HybridSettings extends Presenter {
    private LinearLayout details;
    private int columnWidth;
    private Runnable pending;
    private SettingsItem displayed;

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
        columnWidth = HybridSettingsPanel.columnWidth(root);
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
        dock.addView(details, right);
        HybridSettingsPanel.layout(details, false);
    }

    void detach() {
        cancelPreview();
        displayed = null;
        details = null;
    }

    private void cancelPreview() {
        if (details != null && pending != null) details.removeCallbacks(pending);
        pending = null;
    }

    void preview(SettingsItem item) {
        cancelPreview();
        if (details == null) return;
        // Returning from the editor must refresh values before the next frame.
        boolean returning = displayed == item;
        displayed = item;
        Context c = details.getContext();
        details.removeAllViews();
        TextView name = label(c, 21, 700);
        if (item.imageResId == R.drawable.settings_main_ui) name.setText(R.string.dialog_main_ui);
        else if (item.imageResId == R.drawable.settings_search) name.setText(R.string.dialog_search);
        else name.setText(item.title);
        details.addView(name, -1, -2);
        HybridSettingsPanel.heading(name);
        if (GeneralData.instance(c).getSettingsPassword() != null) {
            line(c, c.getString(R.string.enter_settings_password), "", null);
            return;
        }
        if (item.preview == null) return;
        // Skip intermediate categories during key repeat. Only OK / Right opens the live dialog.
        pending = () -> {
            pending = null;
            if (GeneralData.instance(c).getSettingsPassword() != null) return;
            java.util.List<OptionCategory> categories;
            try {
                categories = AppDialogPresenter.preview(c, item.preview);
            } catch (RuntimeException unavailable) {
                // Optional device capabilities (e.g. display modes) may be unavailable on some TVs.
                android.util.Log.w("HybridSettings", "Cannot preview this category", unavailable);
                return;
            }
            for (OptionCategory category : categories) {
                if (category == null || category.options == null) continue;
                CharSequence title = category.title;
                CharSequence value = "›";
                Boolean checked = null;
                if (!category.options.isEmpty()) {
                    OptionItem first = category.options.get(0);
                    if (first == null) continue;
                    if (TextUtils.isEmpty(title)) title = first.getTitle();
                    if (category.type == OptionCategory.TYPE_SINGLE_SWITCH) {
                        checked = first.isSelected();
                    } else if (category.type == OptionCategory.TYPE_RADIO_LIST) {
                        for (OptionItem option : category.options) {
                            if (option != null && option.isSelected()) value = option.getTitle();
                        }
                    }
                }
                if (!TextUtils.isEmpty(title)) line(c, title, value, checked);
            }
        };
        if (returning) pending.run();
        else details.postDelayed(pending, 100);
    }

    private void line(Context c, CharSequence title, CharSequence value, Boolean checked) {
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(c);
        View row = inflater.inflate(R.layout.hybrid_setting, details, false);
        HybridSettingsPanel.styleRow(row);
        TextView text = row.findViewById(android.R.id.title);
        TextView selected = row.findViewById(android.R.id.summary);
        text.setText(HybridSettingsPanel.title(c, title, value));
        if (checked != null) {
            selected.setVisibility(View.GONE);
            ViewGroup frame = row.findViewById(android.R.id.widget_frame);
            inflater.inflate(R.layout.hybrid_setting_check, frame, true);
            android.widget.CheckBox box = frame.findViewById(android.R.id.checkbox);
            box.setChecked(checked);
            box.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        } else {
            selected.setText(value);
        }
        details.addView(row);
    }

    @Override public ViewHolder onCreateViewHolder(ViewGroup parent) {
        Context c = parent.getContext();
        LinearLayout row = new LinearLayout(c);
        row.setLayoutParams(new ViewGroup.LayoutParams(columnWidth - dp(c, 12), dp(c, 35)));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        ImageView icon = new ImageView(c);
        // Preserve the artwork, including internal contrast on multi-colour logos.
        icon.setBackground(background(c, 0xff253448));
        int pad = dp(c, 3);
        icon.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams badge = new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24));
        badge.setMarginStart(dp(c, 6));
        badge.setMarginEnd(dp(c, 8));
        row.addView(icon, badge);
        TextView name = label(c, 15, 500);
        name.setDuplicateParentStateEnabled(true);
        row.addView(name, new LinearLayout.LayoutParams(0, -1, 1));
        TextView arrow = label(c, 18, 500);
        arrow.setDuplicateParentStateEnabled(true);
        arrow.setText("›");
        row.addView(arrow, dp(c, 20), -1);
        // The right column is a separate window. The category retains view focus behind it.
        int[] active = {android.R.attr.state_focused, android.R.attr.state_window_focused};
        StateListDrawable highlight = new StateListDrawable();
        highlight.addState(active, background(c, Color.WHITE));
        highlight.addState(new int[]{android.R.attr.state_focused}, background(c, 0x44ffffff));
        row.setBackground(highlight);
        ColorStateList colors = new ColorStateList(new int[][]{active, new int[0]},
                new int[]{Color.BLACK, Color.WHITE});
        name.setTextColor(colors);
        arrow.setTextColor(colors);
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
