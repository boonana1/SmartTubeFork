package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import org.junit.Test;
import static org.junit.Assert.*;

public class HybridRowMetricsTest {
    @Test public void groupBoundariesFollowVisibleActions() {
        check("001", "000"); // quality, channel, captions
        check("001010011", "001010010"); // info and statistics share a group
        check("0001010101010000", "0001010101010000");
        check("01111", "00010");
    }

    private static void check(String original, String expected) {
        boolean[] split = new boolean[original.length()];
        for (int i = 0; i < split.length; i++) split[i] = original.charAt(i) == '1';
        HybridRowMetrics.combineSingles(split);
        for (int i = 0; i < split.length; i++) assertEquals(expected.charAt(i) == '1', split[i]);
    }

    @Test public void layoutsFitAndPreserveSpaceBetweenGroups() {
        for (float density : new float[]{1, 1.5f, 2, 2.25f, 3, 4}) {
            for (int screen : new int[]{640, 800, 960, 1280}) {
                int available = Math.round(density * (screen - 115));
                for (int count = 1; count <= 16; count++) {
                    for (int gaps = 0; gaps < count; gaps++) {
                        HybridRowMetrics row = new HybridRowMetrics(available, density, count, gaps);
                        assertTrue(row.width > 0 && row.pad >= 0);
                        assertTrue(row.space >= 2 * row.pad);
                        assertTrue(row.width * count + row.space * gaps + 2 * row.pad <= available);
                        if (screen >= 960 && gaps <= 5) {
                            assertEquals(Math.round(10 * density), row.space - 2 * row.pad);
                            assertTrue(row.width >= Math.round(40 * density));
                        }
                    }
                }
            }
        }
    }
}
