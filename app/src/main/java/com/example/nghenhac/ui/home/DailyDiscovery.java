package com.example.nghenhac.ui.home;

import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient.Result;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;
import com.example.nghenhac.ui.discovery.Topics;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * TASK 21A: pure (JVM-testable) rules for the Home "Khám phá hôm nay" list.
 * Topics rotate per local day; results are interleaved across topics, single public tracks only,
 * de-duplicated by TrackKey. These are Tavily search results, not a chart or a "trending" list.
 */
public final class DailyDiscovery {
    public static final int SIZE = 12;
    /** Below this many tracks, up to {@link #EXTRA_TOPICS} more topics are searched. */
    public static final int MIN_SIZE = 8;
    public static final int EXTRA_TOPICS = 2;
    public static final int TOPICS_PER_DAY = 3;
    public static final long TTL_MS = 24L * 60 * 60 * 1000;
    public static final long MANUAL_GAP_MS = 10L * 60 * 1000;
    public static final int MANUAL_PER_DAY = 4;
    public static final long RETRY_BACKOFF_MS = 30L * 60 * 1000;

    private DailyDiscovery() {}

    /** Three topics spread across the catalogue (base, base+4, base+8); a manual refresh moves to the next round. */
    public static List<Topics> topicsFor(long epochDay, int round) {
        Topics[] all = Topics.values();
        int n = all.length;
        int base = (int) Math.floorMod(epochDay * 5 + round, (long) n);
        var picked = new ArrayList<Topics>(TOPICS_PER_DAY);
        int step = Math.max(1, n / TOPICS_PER_DAY);
        for (int i = 0; i < TOPICS_PER_DAY; i++) picked.add(all[(base + i * step) % n]);
        return picked;
    }

    /** Fallback topics for a thin day (base+2, base+6): never one of {@link #topicsFor}. */
    public static List<Topics> extraTopicsFor(long epochDay, int round) {
        Topics[] all = Topics.values();
        int n = all.length;
        int base = (int) Math.floorMod(epochDay * 5 + round, (long) n);
        var picked = new ArrayList<Topics>(EXTRA_TOPICS);
        for (int i = 0; i < EXTRA_TOPICS; i++) picked.add(all[(base + 2 + i * 4) % n]);
        return picked;
    }

    /** Round-robin over the topic pages; skips sets/playlists, invalid links and duplicates. */
    public static List<Result> merge(List<List<Result>> pages, int size) {
        var out = new ArrayList<Result>(size);
        Set<String> seen = new HashSet<>();
        int longest = 0;
        for (var page : pages) longest = Math.max(longest, page == null ? 0 : page.size());
        for (int i = 0; i < longest && out.size() < size; i++) {
            for (var page : pages) {
                if (page == null || i >= page.size() || out.size() >= size) continue;
                Result row = page.get(i);
                MusicTrack track = toTrack(row);
                if (track != null && seen.add(track.key.storageKey())) out.add(row);
            }
        }
        return out;
    }

    public static MusicTrack toTrack(Result row) {
        if (row == null || row.playlist()) return null;
        return SoundCloudIdentity.track(row.permalink(), row.title(), row.uploader(), row.artwork(), null);
    }

    public static List<MusicTrack> tracks(List<Result> rows) {
        var out = new ArrayList<MusicTrack>(rows.size());
        for (Result row : rows) {
            MusicTrack track = toTrack(row);
            if (track != null) out.add(track);
        }
        return out;
    }

    /** The cache is used without a network call only for the same local day and while younger than 24 h. */
    public static boolean fresh(long savedAt, long savedDay, long now, long today) {
        return savedAt > 0 && savedDay == today && now >= savedAt && now - savedAt < TTL_MS;
    }

    /** Manual refresh: at least 10 minutes apart and at most 4 per local day. */
    public static boolean manualAllowed(long lastManualAt, int manualToday, long now) {
        return manualToday < MANUAL_PER_DAY && (lastManualAt <= 0 || now < lastManualAt
                || now - lastManualAt >= MANUAL_GAP_MS);
    }

    /** After a failed automatic load, wait 30 minutes before the next automatic attempt. */
    public static boolean autoRetryAllowed(long lastFailureAt, long now) {
        return lastFailureAt <= 0 || now < lastFailureAt || now - lastFailureAt >= RETRY_BACKOFF_MS;
    }
}
