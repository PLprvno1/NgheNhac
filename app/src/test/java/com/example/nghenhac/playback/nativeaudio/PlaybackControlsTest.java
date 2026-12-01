package com.example.nghenhac.playback.nativeaudio;

import org.junit.Test;
import static org.junit.Assert.*;

public final class PlaybackControlsTest {
    @Test public void skipsRelativeToLivePositionAndClampsAtBoundaries() {
        assertEquals(32_500, PlaybackControls.skipPosition(22_500, 80_000, 10_000));
        assertEquals(12_500, PlaybackControls.skipPosition(22_500, 80_000, -10_000));
        assertEquals(0, PlaybackControls.skipPosition(4_000, 80_000, -10_000));
        assertEquals(80_000, PlaybackControls.skipPosition(79_800, 80_000, 10_000));
    }

    @Test public void allowsSeekWithUnknownDurationAndGuardsArithmetic() {
        assertEquals(12_000, PlaybackControls.skipPosition(2_000, -1, 10_000));
        assertEquals(Long.MAX_VALUE, PlaybackControls.skipPosition(Long.MAX_VALUE - 1, -1, 10_000));
    }
}
