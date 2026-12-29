package com.liskovsoft.smartyoutubetv2.tv.ui.channel;

import android.annotation.TargetApi;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.TextView;

import androidx.leanback.widget.SearchOrbView;
import androidx.leanback.widget.SpeechOrbView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.HybridType;

/** Keep SearchBar's voice, keyboard and query handlers, including the listening indicator. */
@TargetApi(21)
public final class HybridChannelSearch {
    private static final SearchOrbView.Colors IDLE =
            new SearchOrbView.Colors(0xff243448, 0xff34465d, Color.WHITE);
    private static final SearchOrbView.Colors ACTIVE =
            new SearchOrbView.Colors(Color.WHITE, 0xffedf4ff, 0xff101724);

    public static void style(View bar) {
        TextView editor = bar.findViewById(R.id.lb_search_text_editor);
        editor.setTextSize(15);
        HybridType.apply(editor, 500);
        View field = bar.findViewById(R.id.lb_search_bar_items);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(18 * bar.getResources().getDisplayMetrics().density);
        field.setBackground(shape);
        View.OnFocusChangeListener previous = editor.getOnFocusChangeListener();
        editor.setOnFocusChangeListener((v, focused) -> {
            if (previous != null) previous.onFocusChange(v, focused);
            styleField(shape, editor, focused);
        });
        styleField(shape, editor, editor.hasFocus());
        SpeechOrbView mic = bar.findViewById(R.id.lb_search_bar_speech_orb);
        styleButton(mic);
        View.OnFocusChangeListener speechFocus = mic.getOnFocusChangeListener();
        mic.setOnFocusChangeListener((v, focused) -> {
            // SearchBar.updateUi changes both editor colors when speech focus changes.
            speechFocus.onFocusChange(v, focused);
            styleField(shape, editor, editor.hasFocus());
        });
        styleButton(bar.findViewById(R.id.search_settings_orb));
        styleButton(bar.findViewById(R.id.lb_search_bar_search_orb));
    }

    private static void styleField(GradientDrawable shape, TextView editor, boolean focused) {
        shape.setColor(focused ? Color.WHITE : 0xe61c2a3c);
        editor.setTextColor(focused ? 0xff111722 : Color.WHITE);
        editor.setHintTextColor(focused ? 0xff303c4d : 0xffd5e0ee);
    }

    private static void styleButton(SearchOrbView button) {
        button.setOrbFocusAnimationEnabled(false);
        button.setScaleX(.83f);
        button.setScaleY(.83f);
        View.OnFocusChangeListener previous = button.getOnFocusChangeListener();
        button.setOnFocusChangeListener((v, focused) -> {
            if (previous != null) previous.onFocusChange(v, focused);
            colors(button, focused);
        });
        colors(button, button.hasFocus());
    }

    private static void colors(SearchOrbView button, boolean focused) {
        SearchOrbView.Colors colors = focused ? ACTIVE : IDLE;
        if (button instanceof SpeechOrbView) ((SpeechOrbView) button).setNotListeningOrbColors(colors);
        button.setOrbColors(colors);
    }
}
