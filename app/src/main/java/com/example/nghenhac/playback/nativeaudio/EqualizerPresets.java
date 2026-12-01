package com.example.nghenhac.playback.nativeaudio;

import java.util.LinkedHashMap;
import java.util.Map;

public final class EqualizerPresets {
    public static final String CUSTOM = "Custom";
    static final int[] ANCHORS = {60, 230, 910, 3600, 14000};
    private static final Map<String, int[]> PRESETS = new LinkedHashMap<>();
    static {
        PRESETS.put("Flat", new int[]{0, 0, 0, 0, 0});
        PRESETS.put("Bass Boost", new int[]{600, 400, 0, -100, 100});
        PRESETS.put("Pop", new int[]{-100, 200, 400, 200, -100});
        PRESETS.put("Rock", new int[]{500, 200, -200, 200, 500});
        PRESETS.put("EDM", new int[]{600, 300, -100, 300, 500});
        PRESETS.put("Acoustic", new int[]{300, 200, 0, 200, 300});
        PRESETS.put("Vocal", new int[]{-200, 100, 500, 300, 0});
        PRESETS.put("Classical", new int[]{300, 100, 0, 200, 400});
    }

    private EqualizerPresets() {}

    public static String[] names() { return PRESETS.keySet().toArray(new String[0]); }
    static int[] values(String name) { return PRESETS.get(name); }

    static int at(int frequency, int[] anchors, int[] values) {
        if (frequency <= anchors[0]) return values[0];
        for (int i = 1; i < anchors.length; i++) {
            if (frequency > anchors[i]) continue;
            double ratio = Math.log((double) frequency / anchors[i - 1])
                    / Math.log((double) anchors[i] / anchors[i - 1]);
            return (int) Math.round(values[i - 1] + (values[i] - values[i - 1]) * ratio);
        }
        return values[values.length - 1];
    }

    static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
}
