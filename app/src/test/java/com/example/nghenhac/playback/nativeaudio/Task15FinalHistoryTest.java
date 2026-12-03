package com.example.nghenhac.playback.nativeaudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.nghenhac.data.database.LibraryRows.StatsRow;
import com.example.nghenhac.data.database.ListeningEventEntity;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;
import com.example.nghenhac.ui.personal.RecommendationEngine;
import com.example.nghenhac.ui.stats.ListeningStatistics;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/** TASK15 FINAL: SoundCloud listening history, statistics and recommendations (pure logic). */
public final class Task15FinalHistoryTest {
    private static final String HIRAETH = "https://soundcloud.com/scottbuckley/hiraeth-cc-by";
    private final List<ListeningEventEntity> began = new ArrayList<>(), saved = new ArrayList<>();
    private long elapsed;
    private final ListeningTracker tracker = new ListeningTracker(new ListeningTracker.Store() {
        @Override public void begin(MusicTrack track, ListeningEventEntity event) { began.add(event); }
        @Override public void update(ListeningEventEntity event) { saved.add(event); }
    }, () -> elapsed, () -> 1_800_000_000_000L + elapsed);

    private static MusicTrack soundCloud() {
        return SoundCloudIdentity.track(HIRAETH, "Hiraeth (CC-BY)", "Scott Buckley", null, 346_244L);
    }

    @Test public void streamWithFallbackMetadataStartsOneEventOnlyAfterRealMetadata() {
        // Playing while the item still shows the permalink fallback: the service passes no track.
        tracker.observe(null, "uuid", true, false, false, false, 1f);
        elapsed = 1_000;
        tracker.observe(null, "uuid", true, false, false, false, 1f);
        assertTrue(began.isEmpty());
        // Metadata arrives (same mediaId): exactly one event, keyed by the SoundCloud identity.
        tracker.observe(soundCloud(), "uuid", true, false, false, false, 1f);
        for (int i = 1; i <= 10; i++) { elapsed = 1_000 + i * 500; tracker.observe(soundCloud(), "uuid", true, false, false, false, 1f); }
        assertEquals(1, began.size());
        assertEquals("SOUNDCLOUD:" + HIRAETH, began.get(0).trackKey);
        // Pause/buffering (isPlaying=false) for 60 s, then 31 s more playing: only playing time counts.
        elapsed = 6_000;
        tracker.observe(soundCloud(), "uuid", false, false, false, false, 1f);
        elapsed = 66_000;
        tracker.observe(soundCloud(), "uuid", false, false, false, false, 1f);
        tracker.observe(soundCloud(), "uuid", true, false, false, false, 1f);
        elapsed = 97_000;
        tracker.checkpoint();
        var last = saved.get(saved.size() - 1);
        assertEquals(36_000, last.listenedMs); // 5 s + 31 s
        assertTrue(last.qualified);
        assertEquals(1, began.size());
    }

    private static StatsRow row(String key, String artist, long listened, long plays, long when) {
        var row = new StatsRow();
        row.trackKey = key; row.title = key; row.artist = artist; row.listenedMs = listened; row.plays = plays; row.startedAt = when;
        return row;
    }

    @Test public void statisticsAndWrappedCountSoundCloudButNotYouTube() {
        long now = 1_800_000_000_000L;
        var range = new ListeningStatistics.Range(ListeningStatistics.Period.ALL, now, TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        var rows = List.of(row("SOUNDCLOUD:" + HIRAETH, "Scott Buckley", 40_000, 1, now - 1000),
                row("LOCAL:content://media/1", "Đen", 50_000, 1, now - 2000),
                row("YOUTUBE:abc", "Other", 90_000, 1, now - 3000));
        var stats = new ListeningStatistics(range, rows, ListeningStatistics.RankBy.TIME);
        assertEquals(2, stats.overall.plays);
        assertEquals(90_000, stats.overall.time);
        assertEquals(2, stats.trackCount);
        assertTrue(stats.tracks.stream().anyMatch(rank -> rank.id.equals("SOUNDCLOUD:" + HIRAETH)));
    }

    @Test public void recommendationsMixLocalAndSoundCloudByIdentity() {
        long now = 1_800_000_000_000L;
        var sc = soundCloud();
        var local = new MusicTrack(new TrackKey(MusicSource.LOCAL, "content://media/1"), "Local", "Đen", null, null,
                200_000L, "content://media/1", MusicTrack.Availability.AVAILABLE);
        var youtube = new MusicTrack(new TrackKey(MusicSource.YOUTUBE, "abc"), "YT", "x", null, null, null, null,
                MusicTrack.Availability.AVAILABLE);
        var rows = List.of(row(sc.key.storageKey(), "Scott Buckley", 120_000, 3, now - 1000),
                row(local.key.storageKey(), "Đen", 30_000, 1, now - 2000));
        var popular = RecommendationEngine.generate(RecommendationEngine.Mix.POPULAR, List.of(sc, local, youtube),
                rows, rows, Set.of(), Set.of(), Map.of(), now);
        assertEquals(sc.key, popular.get(0).track().key);
        assertEquals(local.key, popular.get(1).track().key);
        assertFalse(popular.stream().anyMatch(item -> item.track().key.source == MusicSource.YOUTUBE));
        var favorites = RecommendationEngine.generate(RecommendationEngine.Mix.FAVORITES, List.of(sc, local),
                List.of(), List.of(), Set.of(sc.key.storageKey()), Set.of(), Map.of(), now);
        assertEquals(1, favorites.size());
        assertEquals(sc.key, favorites.get(0).track().key);
        // A re-upload with the same title is a different identity and gets no credit for Hiraeth's plays.
        var reupload = SoundCloudIdentity.track("https://soundcloud.com/someone/hiraeth", "Hiraeth (CC-BY)", "Scott Buckley", null, null);
        var onlyReupload = RecommendationEngine.generate(RecommendationEngine.Mix.POPULAR, List.of(reupload),
                rows, rows, Set.of(), Set.of(), Map.of(), now);
        assertTrue(onlyReupload.isEmpty());
        assertFalse(RecommendationEngine.supported("YOUTUBE:abc"));
        assertFalse(RecommendationEngine.supported(null));
    }
}
