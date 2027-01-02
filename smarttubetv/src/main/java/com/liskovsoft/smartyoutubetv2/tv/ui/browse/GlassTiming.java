package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

final class GlassTiming {
    private long resumeAt;

    void pause(long now) { resumeAt = now + 450; }
    long delay(long now) { return Math.max(0L, resumeAt - now); }

    static int alpha(long elapsedMs) {
        float t = Math.max(0f, Math.min(1f, elapsedMs / 300f));
        return Math.round(255f * t * t * (3f - 2f * t));
    }
}
