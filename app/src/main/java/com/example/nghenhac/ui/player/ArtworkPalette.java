package com.example.nghenhac.ui.player;

import java.util.LinkedHashMap;
import java.util.Map;

final class ArtworkPalette {
    final int dominant, darkVibrant, muted;

    private ArtworkPalette(int dominant, int darkVibrant, int muted) {
        this.dominant = dominant;
        this.darkVibrant = darkVibrant;
        this.muted = muted;
    }

    static ArtworkPalette extract(int[] pixels) {
        int[] counts = new int[512], reds = new int[512], greens = new int[512], blues = new int[512];
        for (int pixel : pixels) {
            if ((pixel >>> 24) < 128) continue;
            int red = (pixel >>> 16) & 255, green = (pixel >>> 8) & 255, blue = pixel & 255;
            int hi = Math.max(red, Math.max(green, blue)), lo = Math.min(red, Math.min(green, blue));
            if (hi < 30 || hi - lo < 18) continue;
            int bin = ((red >>> 5) << 6) | ((green >>> 5) << 3) | (blue >>> 5);
            counts[bin]++;
            reds[bin] += red;
            greens[bin] += green;
            blues[bin] += blue;
        }
        int dominant = 0, vibrant = 0, muted = 0;
        float dominantScore = 0, vibrantScore = 0, mutedScore = 0;
        for (int i = 0; i < counts.length; i++) {
            int n = counts[i];
            if (n == 0) continue;
            int r = reds[i] / n, g = greens[i] / n, b = blues[i] / n;
            int color = 0xff000000 | (r << 16) | (g << 8) | b;
            int hi = Math.max(r, Math.max(g, b)), lo = Math.min(r, Math.min(g, b));
            float saturation = (hi - lo) / (float) hi;
            float vibrantRank = n * saturation * (hi < 190 ? 1f : .65f);
            float mutedRank = n * (1f - saturation);
            if (n > dominantScore) { dominantScore = n; dominant = color; }
            if (vibrantRank > vibrantScore) { vibrantScore = vibrantRank; vibrant = color; }
            if (mutedRank > mutedScore) { mutedScore = mutedRank; muted = color; }
        }
        if (dominantScore == 0) return null;
        return new ArtworkPalette(dominant, vibrant, muted == 0 ? dominant : muted);
    }

    static final class Cache {
        private final Map<String, ArtworkPalette> entries = new LinkedHashMap<>(16, .75f, true);
        private final int capacity;

        Cache(int capacity) { this.capacity = capacity; }

        synchronized ArtworkPalette get(String key) { return entries.get(key); }

        synchronized void put(String key, ArtworkPalette value) {
            if (value == null) return;
            entries.put(key, value);
            if (entries.size() > capacity) entries.remove(entries.keySet().iterator().next());
        }
    }
}
