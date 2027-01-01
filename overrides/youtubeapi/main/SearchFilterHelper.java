package com.liskovsoft.youtubeapi.search;

import android.util.Base64;

import java.io.ByteArrayOutputStream;

import static com.liskovsoft.mediaserviceinterfaces.data.SearchOptions.*;

final class SearchFilterHelper {
    private SearchFilterHelper() {}

    // Each group is a radio selection. The position is the wire value, not the UI order.
    private static int value(int options, int... flags) {
        for (int i = 0; i < flags.length; i++) {
            if ((options & flags[i]) != 0) return i + 1;
        }
        return 0;
    }

    // Only the HDR field needs a two-byte tag. All values and lengths fit in one byte.
    private static void field(ByteArrayOutputStream out, int number, int value) {
        if (value == 0) return;
        int tag = number << 3;
        if (tag >= 128) {
            out.write((tag & 127) | 128);
            tag >>>= 7;
        }
        out.write(tag);
        out.write(value);
    }

    static String toParams(int options) {
        if (options == -1 || options == 0) return null;

        int sort = value(options, SORT_BY_RATING, SORT_BY_UPLOAD_DATE, SORT_BY_VIEW_COUNT);
        int date = value(options, UPLOAD_DATE_LAST_HOUR, UPLOAD_DATE_TODAY, UPLOAD_DATE_THIS_WEEK,
                UPLOAD_DATE_THIS_MONTH, UPLOAD_DATE_THIS_YEAR);
        int duration = value(options, DURATION_UNDER_4, DURATION_OVER_20, DURATION_BETWEEN_4_20);
        int type = value(options, TYPE_VIDEO, TYPE_CHANNEL, TYPE_PLAYLIST, TYPE_MOVIE);
        if (type == 0 && (date != 0 || duration != 0 || sort == 1 || sort == 3)) {
            type = 1; // Preserve the implicit video type used by the original requests.
        }

        ByteArrayOutputStream filters = new ByteArrayOutputStream();
        field(filters, 1, date);
        field(filters, 2, type);
        field(filters, 3, duration);
        field(filters, 8, value(options, FEATURE_LIVE));
        field(filters, 14, value(options, FEATURE_4K));
        field(filters, 25, value(options, FEATURE_HDR));

        ByteArrayOutputStream params = new ByteArrayOutputStream();
        field(params, 1, sort);
        if (filters.size() > 0) {
            params.write(0x12); // Length-delimited filters message.
            params.write(filters.size());
            params.write(filters.toByteArray(), 0, filters.size());
        }
        if (params.size() == 0) return null;
        return Base64.encodeToString(params.toByteArray(), Base64.URL_SAFE | Base64.NO_WRAP)
                .replace("=", "%3D");
    }
}
