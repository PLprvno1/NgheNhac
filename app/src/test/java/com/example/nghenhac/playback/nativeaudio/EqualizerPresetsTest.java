package com.example.nghenhac.playback.nativeaudio;

import org.junit.Test;
import static org.junit.Assert.*;

public final class EqualizerPresetsTest {
    @Test public void mapsRealFrequenciesAndClampsInMillibels() {
        int[] values = EqualizerPresets.values("EDM");
        assertEquals(600, EqualizerPresets.at(60, EqualizerPresets.ANCHORS, values));
        assertEquals(-100, EqualizerPresets.at(910, EqualizerPresets.ANCHORS, values));
        assertEquals(500, EqualizerPresets.at(20_000, EqualizerPresets.ANCHORS, values));
        int midpoint = EqualizerPresets.at((int) Math.sqrt(60 * 230), EqualizerPresets.ANCHORS, values);
        assertTrue(Math.abs(midpoint - 450) <= 2);
        assertEquals(200, EqualizerPresets.clamp(midpoint, -400, 200));
    }
}
