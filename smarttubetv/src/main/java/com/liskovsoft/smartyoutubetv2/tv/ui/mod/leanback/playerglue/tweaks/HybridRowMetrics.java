package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

/** Pixel budget for one non-empty row. Keep the focus targets usable on narrow layouts. */
final class HybridRowMetrics {
    final int pad;
    final int space;
    final int width;

    HybridRowMetrics(int available, float density, int count, int gaps) {
        int spare = Math.max(0, available - count * Math.round(40 * density));
        int gap = Math.min(Math.round(10 * density), spare / Math.max(1, gaps));
        pad = Math.min(Math.round(2 * density), (spare - gaps * gap) / (2 * (gaps + 1)));
        space = 2 * pad + gap;
        width = Math.min(Math.round(54 * density), (available - 2 * pad - gaps * space) / count);
    }

    // Merge adjacent runs only when one is a singleton. Keep the original action order.
    static void combineSingles(boolean[] breaks) {
        int start = 0;
        for (int i = 1; i < breaks.length; i++) {
            if (!breaks[i]) continue;
            int end = i + 1;
            while (end < breaks.length && !breaks[end]) end++;
            if ((i - start == 1 || end - i == 1) && end - start <= 3) {
                breaks[i] = false;
            } else {
                start = i;
            }
        }
    }
}
