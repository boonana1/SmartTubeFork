package com.liskovsoft.smartyoutubetv2.tv.ui.browse.settings;

import android.annotation.TargetApi;
import android.content.Context;
import com.liskovsoft.smartyoutubetv2.tv.R;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;

/** The browse preview and the editable preference window occupy the same screen coordinates. */
@TargetApi(21)
public final class HybridSettingsPanel {
    private HybridSettingsPanel() {}

    private static int dp(View view, int value) {
        return Math.round(view.getResources().getDisplayMetrics().density * value);
    }

    public static int columnWidth(View view) {
        return Math.round(view.getResources().getDisplayMetrics().widthPixels * .32f);
    }

    public static int start(View view) {
        return columnWidth(view) + dp(view, 100);
    }

    public static void layout(View panel, boolean inDialog) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) panel.getLayoutParams();
        lp.setMarginStart(inDialog ? 0 : start(panel));
        lp.setMarginEnd(dp(panel, 14));
        lp.topMargin = dp(panel, 60);
        lp.bottomMargin = dp(panel, 14);
        panel.setLayoutParams(lp);
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xff172332);
        background.setCornerRadius(dp(panel, 15));
        background.setStroke(1, 0x40ffffff);
        panel.setBackground(background);
        int gap = dp(panel, 6);
        panel.setPadding(gap, 0, gap, gap);
    }

    public static void heading(TextView title) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) title.getLayoutParams();
        lp.height = dp(title, 50);
        lp.setMarginStart(0);
        lp.setMarginEnd(0);
        lp.topMargin = lp.bottomMargin = 0;
        title.setLayoutParams(lp);
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        title.setPaddingRelative(dp(title, 10), 0, dp(title, 10), 0);
        title.setSingleLine();
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setTextSize(21);
        title.setTextColor(Color.WHITE);
        HybridType.apply(title, 700);
    }

    // Only trim the generated language/country suffix when a separate value is displayed.
    public static CharSequence title(Context context, CharSequence text, CharSequence value) {
        if (TextUtils.isEmpty(value) || TextUtils.equals(value, "›")) return text;
        for (int id : new int[]{R.string.dialog_select_language, R.string.dialog_select_country}) {
            String name = context.getString(id);
            if (TextUtils.equals(text, name + " (" + value + ")")) return name;
        }
        return text;
    }

    public static void styleRow(View row) {
        TextView title = row.findViewById(android.R.id.title);
        TextView value = row.findViewById(android.R.id.summary);
        HybridType.apply(title, 500);
        HybridType.apply(value, 400);
        value.setMaxWidth(Math.round(row.getResources().getDisplayMetrics().widthPixels * .20f));
    }
}
