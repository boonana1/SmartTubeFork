package com.liskovsoft.smartyoutubetv2.tv.ui.playback;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.text.style.RelativeSizeSpan;
import androidx.core.content.ContextCompat;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** Preserve the live badge, existing metadata spans and the presenter's choice of counters. */
final class HybridStatistics {
    private HybridStatistics() {}

    static CharSequence append(Context context, CharSequence base, Video video) {
        SpannableStringBuilder text = new SpannableStringBuilder(base);
        if (video.subscriberCount != null) {
            text.append(" ").append(Video.TERTIARY_TEXT_DELIM).append(" ")
                    .append(video.subscriberCount.replace(' ', '\u00a0'));
        }
        int start = text.length();
        counter(context, text, start, R.drawable.hybrid_player_thumbs_up, video.likeCount, "👍");
        counter(context, text, start, R.drawable.hybrid_player_thumbs_down, video.dislikeCount, "👎");
        counter(context, text, start, R.drawable.hybrid_player_message_square_text, video.commentCount, "💬");
        if (text.length() > start) {
            text.setSpan(new RelativeSizeSpan(.94f), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return text;
    }

    private static void counter(Context context, SpannableStringBuilder text, int start,
                                int resource, CharSequence value, String description) {
        if (android.text.TextUtils.isEmpty(value)) return;
        text.append(text.length() == start ? "\n" : "     ");
        Drawable icon = ContextCompat.getDrawable(context, resource);
        int size = Math.round(13 * context.getResources().getDisplayMetrics().scaledDensity);
        int offset = text.length();
        text.append(description);
        if (icon != null) {
            icon.setBounds(0, 0, size, size);
            text.setSpan(new ImageSpan(icon, ImageSpan.ALIGN_BOTTOM), offset, text.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        text.append('\u00a0').append(value.toString().replace(' ', '\u00a0'));
    }
}
