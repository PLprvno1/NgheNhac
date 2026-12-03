package com.example.nghenhac.ui.library;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.database.Cursor;
import android.os.SystemClock;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;
import com.example.nghenhac.playback.soundcloud.SoundCloudStream;
import com.example.nghenhac.ui.personal.PersonalizationModel;
import com.example.nghenhac.ui.personal.RecommendationEngine;

import org.junit.Assume;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.MethodSorters;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * TASK15 FINAL focused checks. Live stream case needs {@code -e liveSoundCloud true}. Every row created here is
 * removed through the app's own history API ({@code removeHistory}) so orphan SoundCloud metadata is cleaned too.
 */
@RunWith(AndroidJUnit4.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class Task15FinalTest {
    static final String SENTINEL = "https://soundcloud.com/scottbuckley/sentinel-cc-by";
    static final String FIXTURE = "https://soundcloud.com/task15final/fixture-track";
    private static final String TAG = "Task15Final";
    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app = MusicApplication.from(inst.getTargetContext());

    private List<String[]> events(String key, long since) {
        var out = new ArrayList<String[]>();
        try (Cursor c = app.database.getOpenHelper().getReadableDatabase().query(
                "SELECT id, listenedMs, qualified, endReason, queueId FROM listening_events WHERE trackKey=? AND startedAt>=?",
                new Object[]{key, since})) {
            while (c.moveToNext()) out.add(new String[]{c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4)});
        }
        return out;
    }

    private long count(String sql, Object... args) {
        try (Cursor c = app.database.getOpenHelper().getReadableDatabase().query(sql, args)) { c.moveToFirst(); return c.getLong(0); }
    }

    private void removeEvents(String key, long since) {
        for (String[] e : events(key, since)) app.database.library().removeHistory(e[0], key);
    }

    private boolean playing() {
        var s = new AtomicReference<Boolean>();
        inst.runOnMainSync(() -> s.set(app.playback.state().getValue() != null && app.playback.state().getValue().playing));
        return s.get();
    }

    @Test public void a_liveSoundCloudHistoryCountsOnlyRealPlayingTime() throws Exception {
        Assume.assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("liveSoundCloud")));
        Assume.assumeTrue(SoundCloudStream.available());
        String key = "SOUNDCLOUD:" + SENTINEL;
        long since = System.currentTimeMillis();
        inst.runOnMainSync(app.playback::connect);
        try {
            var item = QueueMedia.soundCloud(SENTINEL, null, null, null, null); // fallback metadata until resolved
            inst.runOnMainSync(() -> app.playback.playNativeItems(List.of(item), 0));
            long end = SystemClock.elapsedRealtime() + 60_000;
            while (!playing() && SystemClock.elapsedRealtime() < end) SystemClock.sleep(200);
            assertTrue("stream playing", playing());
            SystemClock.sleep(10_000);
            inst.runOnMainSync(() -> app.playback.seek(120_000)); // seek must not add listened time
            SystemClock.sleep(8_000);
            inst.runOnMainSync(app.playback::toggle); // pause 12 s
            SystemClock.sleep(12_000);
            inst.runOnMainSync(app.playback::toggle);
            end = SystemClock.elapsedRealtime() + 30_000;
            while (!playing() && SystemClock.elapsedRealtime() < end) SystemClock.sleep(200);
            SystemClock.sleep(14_000);
            inst.runOnMainSync(app.playback::pauseNativePlayback);
            SystemClock.sleep(2_000);
            var rows = events(key, since);
            Log.i(TAG, "events=" + rows.size() + (rows.isEmpty() ? "" : " listenedMs=" + rows.get(0)[1]
                    + " qualified=" + rows.get(0)[2] + " queueId=" + rows.get(0)[4]));
            assertEquals("one listening session, no duplicate from metadata enrichment or pause", 1, rows.size());
            long listened = Long.parseLong(rows.get(0)[1]);
            assertTrue("about 32 s of real playing (pause/seek excluded): " + listened, listened >= 27_000 && listened <= 37_000);
            assertEquals("1", rows.get(0)[2]);
            assertEquals(1, count("SELECT count(*) FROM listening_history WHERE trackKey=?", key));
            var title = new AtomicReference<String>();
            try (Cursor c = app.database.getOpenHelper().getReadableDatabase().query(
                    "SELECT title, artist FROM local_tracks WHERE trackKey=?", new Object[]{key})) {
                assertTrue(c.moveToFirst());
                title.set(c.getString(0) + " / " + c.getString(1));
            }
            Log.i(TAG, "history metadata " + title.get());
            assertEquals("Sentinel (CC-BY) / Scott Buckley", title.get());
            assertEquals("SoundCloud stays out of the device library query", 0,
                    app.database.library().storedTracks().stream().filter(t -> t.trackKey.startsWith("SOUNDCLOUD:")).count());

            // History list (UI query), Recommendation and Wrapped data receive the SoundCloud listen.
            var history = new AtomicReference<List<com.example.nghenhac.data.database.LibraryRows.History>>();
            var latch = new CountDownLatch(1);
            inst.runOnMainSync(() -> app.personal.history().observeForever(value -> { if (value != null) { history.set(value); latch.countDown(); } }));
            assertTrue(latch.await(10, TimeUnit.SECONDS));
            assertTrue(history.get().stream().anyMatch(h -> key.equals(h.track.trackKey)));
            var model = new AtomicReference<PersonalizationModel>();
            var data = new AtomicReference<PersonalizationModel.Data>();
            var ready = new CountDownLatch(1);
            inst.runOnMainSync(() -> {
                model.set(new PersonalizationModel(app));
                model.get().data.observeForever(value -> { if (value != null) { data.set(value); ready.countDown(); } });
                model.get().refresh();
            });
            assertTrue(ready.await(20, TimeUnit.SECONDS));
            assertTrue("candidate", data.get().candidates().stream().anyMatch(t -> t.key.storageKey().equals(key)));
            assertFalse("library stays device-only", data.get().library().stream().anyMatch(t -> t.key.source == MusicSource.SOUNDCLOUD));
            var popular = data.get().mixes().get(RecommendationEngine.Mix.POPULAR);
            Log.i(TAG, "popular=" + popular.stream().map(i -> i.track().key.storageKey()).toList());
            assertTrue("Popular mix", popular.stream().anyMatch(i -> i.track().key.storageKey().equals(key)));
            assertTrue("Wrapped/stats rows", data.get().history().stream().anyMatch(r -> key.equals(r.trackKey)));
        } finally {
            inst.runOnMainSync(app.playback::disconnect);
            if (!"true".equals(InstrumentationRegistry.getArguments().getString("keepHistory"))) {
                removeEvents(key, since);
                Log.i(TAG, "cleanup events=" + events(key, since).size());
            }
        }
    }

    @Test public void b_mixedQueueRespectsProfileAndLocalFirst() {
        var sc = SoundCloudIdentity.track(SENTINEL, "Sentinel (CC-BY)", "Scott Buckley", null, 203_281L);
        var result = MixedQueue.prepare(app, List.of(sc), -1, false, true);
        Log.i(TAG, "mixed demo=" + SoundCloudStream.available() + " items=" + result.items().size() + " widgetOnly=" + result.widgetOnly());
        if (SoundCloudStream.available()) {
            assertEquals(1, result.items().size());
            assertEquals(SoundCloudIdentity.key(SENTINEL), QueueMedia.identity(result.items().get(0)));
        } else {
            assertTrue("Standard: online SoundCloud never enters the native queue", result.items().isEmpty());
            assertTrue(result.widgetOnly());
        }
        var offline = MixedQueue.prepare(app, List.of(sc), -1, false, false);
        assertTrue(offline.items().isEmpty() && offline.offline());
    }

    @Test public void c_removingHistoryCleansOnlyUnreferencedSoundCloudMetadata() {
        String key = "SOUNDCLOUD:" + FIXTURE;
        var track = SoundCloudIdentity.track(FIXTURE, "TASK15 FINAL fixture", "Fixture", null, 60_000L);
        var event = new com.example.nghenhac.data.database.ListeningEventEntity();
        event.id = "task15final-" + System.nanoTime();
        event.trackKey = key;
        event.queueId = "task15final";
        event.startedAt = event.checkpointAt = System.currentTimeMillis();
        event.listenedMs = 45_000;
        event.qualified = true;
        app.repository.beginListening(track, event);
        assertEquals(1, count("SELECT count(*) FROM local_tracks WHERE trackKey=?", key));
        assertEquals(1, count("SELECT count(*) FROM listening_history WHERE trackKey=?", key));
        app.database.library().removeHistory(event.id, key);
        assertEquals(0, count("SELECT count(*) FROM listening_events WHERE trackKey=?", key));
        assertEquals(0, count("SELECT count(*) FROM listening_history WHERE trackKey=?", key));
        assertEquals("orphan SoundCloud metadata removed", 0, count("SELECT count(*) FROM local_tracks WHERE trackKey=?", key));
        assertNull(SoundCloudIdentity.key("https://soundcloud.com/task15final/sets/x"));
        assertNotNull(SoundCloudIdentity.key(FIXTURE));
    }
}
