package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import org.junit.Test;
import static org.junit.Assert.*;

public class GlassTimingTest {
    @Test public void movingFocusExtendsHold() {
        GlassTiming timing = new GlassTiming();
        assertEquals(0, timing.delay(1000));
        timing.pause(1000);
        assertEquals(50, timing.delay(1400));
        timing.pause(1400);
        assertEquals(400, timing.delay(1450));
        assertEquals(0, timing.delay(1850));
    }

    @Test public void blendIsMonotonicAndClamped() {
        assertEquals(0, GlassTiming.alpha(-1));
        assertEquals(0, GlassTiming.alpha(0));
        assertEquals(128, GlassTiming.alpha(150));
        for (int i = 1; i <= 300; i++) {
            assertTrue(GlassTiming.alpha(i) >= GlassTiming.alpha(i - 1));
        }
        assertEquals(255, GlassTiming.alpha(300));
        assertEquals(255, GlassTiming.alpha(1000));
    }
}
