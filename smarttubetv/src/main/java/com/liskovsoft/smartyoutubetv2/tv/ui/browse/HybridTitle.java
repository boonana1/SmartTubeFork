package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.leanback.widget.SearchOrbView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse.NavigateTitleView;

import static com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridHeaders.dp;

/** Reuse the live account, search, clock and optional PiP controls and their listeners. */
final class HybridTitle extends NavigateTitleView {
    private final SearchOrbView account;
    private final SearchOrbView search;
    private final TextView brand;
    private final TextView accountLabel;
    private final TextView searchLabel;
    private boolean expanded;

    HybridTitle(Context c) {
        super(c);
        setId(R.id.browse_title_group);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, dp(c, 96)));
        setPadding(0, 0, 0, 0);
        account = findViewById(R.id.account_orb);
        search = findViewById(R.id.title_orb);
        TextView clock = findViewById(R.id.global_time);
        ViewGroup extras = (ViewGroup) search.getParent();
        extras.removeView(account);
        extras.removeView(search);
        LayoutParams options = new LayoutParams(LayoutParams.WRAP_CONTENT, dp(c, 48), Gravity.TOP | Gravity.START);
        options.setMarginStart(dp(c, 220));
        extras.setLayoutParams(options);

        // The stock badge and date stay attached for NavigateTitleView's settings callbacks.
        ViewGroup stockBrand = (ViewGroup) clock.getParent().getParent();
        stockBrand.setVisibility(GONE);
        ((ViewGroup) clock.getParent()).removeView(clock);
        LinearLayout branding = new LinearLayout(c);
        branding.setGravity(Gravity.CENTER_VERTICAL);
        TextView play = new TextView(c);
        play.setText("\u25b6");
        play.setTextColor(Color.WHITE);
        play.setTextSize(11);
        play.setGravity(Gravity.CENTER);
        play.setBackground(HybridHeaders.rounded(c, 0xffef2228));
        branding.addView(play, dp(c, 27), dp(c, 18));
        brand = new TextView(c);
        brand.setText("SmartTube");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(17);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setPaddingRelative(dp(c, 7), 0, dp(c, 18), 0);
        branding.addView(brand);
        clock.setTextSize(16);
        branding.addView(clock);
        LayoutParams logo = new LayoutParams(LayoutParams.WRAP_CONTENT, dp(c, 50), Gravity.TOP | Gravity.END);
        logo.setMarginEnd(dp(c, 22));
        addView(branding, logo);

        accountLabel = addAction(account, R.string.settings_accounts, 18);
        searchLabel = addAction(search, R.string.title_search, 56);
        search.setOrbColors(new SearchOrbView.Colors(0x00151e29, 0xff37567a, Color.WHITE));
        search.setNextFocusRightId(R.id.language_orb);
        account.setNextFocusLeftId(NO_ID);
        account.setNextFocusRightId(R.id.language_orb);
        search.setNextFocusUpId(R.id.account_orb);
        account.setNextFocusDownId(R.id.title_orb);
    }

    private TextView addAction(SearchOrbView orb, int string, int top) {
        Context c = getContext();
        TextView label = new TextView(c);
        label.setText(string);
        label.setTextSize(15);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setSingleLine();
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setPaddingRelative(dp(c, 38), 0, dp(c, 4), 0);
        label.setTextColor(Color.WHITE);
        LayoutParams line = new LayoutParams(dp(c, 182), dp(c, 36), Gravity.START | Gravity.TOP);
        line.setMarginStart(dp(c, 16));
        line.topMargin = dp(c, top);
        addView(label, line);
        // Keep the search orb's start margin free for Leanback's entrance transition.
        LayoutParams button = new LayoutParams(dp(c, 52), dp(c, 52), Gravity.START | Gravity.TOP);
        button.topMargin = dp(c, top - 8);
        orb.setTranslationX(dp(c, 9));
        orb.setScaleX(0.58f);
        orb.setScaleY(0.58f);
        addView(orb, button);
        orb.setOnFocusChangeListener((v, focused) -> {
            label.setBackground(focused ? HybridHeaders.rounded(c, Color.WHITE) : null);
            label.setTextColor(focused ? Color.BLACK : Color.WHITE);
            if (orb == search) {
                search.setOrbColors(new SearchOrbView.Colors(focused ? 0xff335b80 : Color.TRANSPARENT,
                        0xff37567a, Color.WHITE));
            }
        });
        return label;
    }

    void expand(boolean open) {
        expanded = open;
        updateLabels();
        ((View) brand.getParent()).setAlpha(open ? 0.6f : 1f);
    }

    private void updateLabels() {
        accountLabel.setVisibility(expanded && account.getVisibility() == VISIBLE ? VISIBLE : GONE);
        searchLabel.setVisibility(expanded && search.getVisibility() == VISIBLE ? VISIBLE : GONE);
    }

    @Override
    public void updateComponentsVisibility(int flags) {
        super.updateComponentsVisibility(flags);
        updateLabels();
    }

    @Override
    public View focusSearch(View focused, int direction) {
        if (focused == search && direction == FOCUS_UP && account.isShown()) return account;
        if (focused == account && direction == FOCUS_DOWN && search.isShown()) return search;
        return super.focusSearch(focused, direction);
    }
}
