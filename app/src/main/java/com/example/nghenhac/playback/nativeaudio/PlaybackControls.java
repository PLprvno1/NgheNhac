package com.example.nghenhac.playback.nativeaudio;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class PlaybackControls {
    public static final int SKIP_MS = 10_000;
    public static final List<Float> SPEEDS = Collections.unmodifiableList(
            Arrays.asList(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f));

    private PlaybackControls() {}

    static long skipPosition(long current, long duration, int delta) {
        if (delta == -SKIP_MS) return Math.max(0, current - SKIP_MS);
        long target = current > Long.MAX_VALUE - SKIP_MS ? Long.MAX_VALUE : current + SKIP_MS;
        return duration >= 0 ? Math.min(duration, target) : target;
    }
}
