package com.liskovsoft.smartyoutubetv2.tv.ui.browse.settings;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Only the focused preference expands, including after a value change or holder reuse. */
public final class HybridSettingRow extends LinearLayout {
    public HybridSettingRow(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override protected void onFocusChanged(boolean focused, int direction, android.graphics.Rect old) {
        super.onFocusChanged(focused, direction, old);
        requestLayout();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        TextView value = findViewById(android.R.id.summary);
        if (value != null) {
            int limit = Math.round(getResources().getDisplayMetrics().widthPixels * .20f);
            int spacing = Math.round(8 * getResources().getDisplayMetrics().density);
            boolean full = isFocused() && value.getVisibility() == VISIBLE && limit > 0 &&
                    android.text.Layout.getDesiredWidth(value.getText(), value.getPaint())
                            + spacing > limit;
            if (full != (getOrientation() == VERTICAL)) {
                TextView title = findViewById(android.R.id.title);
                setOrientation(full ? VERTICAL : HORIZONTAL);
                setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
                LayoutParams lp = (LayoutParams) title.getLayoutParams();
                lp.width = full ? LayoutParams.MATCH_PARENT : 0;
                lp.weight = full ? 0 : 1;
                value.setMaxLines(full ? 2 : 1);
                value.setPaddingRelative(full ? 0 : spacing, 0, 0, 0);
            }
            int max = full ? MeasureSpec.getSize(widthSpec) : limit;
            if (value.getMaxWidth() != max) value.setMaxWidth(max);
        }
        super.onMeasure(widthSpec, heightSpec);
    }
}
