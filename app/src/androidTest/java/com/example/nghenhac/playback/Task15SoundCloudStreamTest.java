package com.example.nghenhac.playback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.content.Context;
import android.util.Log;

import androidx.media3.common.MediaItem;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.playback.soundcloud.SoundCloudStream;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/**
 * TASK15 live/controlled SoundCloud native stream tests. Live network tests run only with
 * {@code -e liveSoundCloud true}; they use public CC-BY tracks (Scott Buckley) plus one SNIP (preview) control.
 */
@RunWith(AndroidJUnit4.class)
public class Task15SoundCloudStreamTest {
    static final String HIRAETH = "https://soundcloud.com/scottbuckley/hiraeth-cc-by";
    static final String APHELION = "https://soundcloud.com/scottbuckley/aphelion-cc-by";
    static final String CONVERGENCE = "https://soundcloud.com/scottbuckley/convergence-cc-by";
    static final String PHOENIX = "https://soundcloud.com/scottbuckley/phoenix-cc-by-1";
    static final String STARFIRE = "https://soundcloud.com/scottbuckley/starfire-cc-by";
    static final String UNRAVELING = "https://soundcloud.com/scottbuckley/unraveling-cc-by";
    static final String PREVIEW_ONLY = "https://soundcloud.com/edsheeran/shape-of-you";
    private static final String TAG = "Task15Test";

    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app = MusicApplication.from(inst.getTargetContext());
    private boolean connected;

    @Before public void requireLive() {
        Assume.assumeTrue("Pass -e liveSoundCloud true", "true".equals(
                InstrumentationRegistry.getArguments().getString("liveSoundCloud")));
        Assume.assumeTrue("Demo build with native SoundCloud stream", SoundCloudStream.available());
        inst.runOnMainSync(app.playback::connect);
        connected = true;
    }

    @After public void release() {
        if (!connected) return;
        if (!"true".equals(InstrumentationRegistry.getArguments().getString("keepPlaying"))) {
            inst.runOnMainSync(app.playback::pauseNativePlayback);
        }
        inst.runOnMainSync(app.playback::disconnect);
    }

    private List<MediaItem> items(String... links) {
        List<MediaItem> items = new ArrayList<>();
        for (String link : links) {
            MediaItem item = QueueMedia.soundCloud(link, null, null, null, null);
            assertNotNull(link, item);
            items.add(item);
        }
        return items;
    }

    private void play(List<MediaItem> items, int start) {
        var ok = new AtomicBoolean();
        inst.runOnMainSync(() -> ok.set(app.playback.playNativeItems(items, start)));
        assertTrue("queue accepted", ok.get());
    }

    private PlaybackState state() {
        var value = new AtomicReference<PlaybackState>();
        inst.runOnMainSync(() -> value.set(app.playback.state().getValue()));
        return value.get();
    }

    private PlaybackState await(String what, long timeoutMs, Predicate<PlaybackState> condition) throws Exception {
        long end = System.currentTimeMillis() + timeoutMs;
        PlaybackState last = null;
        while (System.currentTimeMillis() < end) {
            last = state();
            if (last != null && condition.test(last)) return last;
            Thread.sleep(250);
        }
        throw new AssertionError("Timed out: " + what + " last=" + describe(last));
    }

    static String describe(PlaybackState s) {
        if (s == null) return "null";
        return "{uri=" + QueueMedia.uri(s.item) + " pos=" + s.positionMs + " dur=" + s.durationMs + " playing=" + s.playing
                + " buffering=" + s.buffering + " error=" + s.errorMessage + " next=" + s.hasNext + "}";
    }

    private static boolean current(PlaybackState s, String link) {
        return s.item != null && link.equals(QueueMedia.uri(s.item));
    }

    @Test public void fullTrackPlaysNativelyWithDurationAndSeek() throws Exception {
        play(items(HIRAETH, APHELION), 0);
        var playing = await("playing hiraeth", 60_000, s -> current(s, HIRAETH) && s.playing && s.positionMs > 1_000);
        assertTrue("full track duration (>5 min), got " + playing.durationMs, playing.durationMs > 340_000);
        assertTrue(playing.canSeek);
        assertTrue(playing.hasNext);
        long before = playing.positionMs;
        Thread.sleep(5_000);
        long advanced = state().positionMs - before;
        Log.i(TAG, "advance5s=" + advanced + " duration=" + playing.durationMs);
        assertTrue("position advances, got " + advanced, advanced > 3_500);
        inst.runOnMainSync(() -> app.playback.seek(300_000));
        var sought = await("seek to 5:00 and resume", 30_000, s -> s.playing && s.positionMs >= 300_000);
        Log.i(TAG, "seek ok " + describe(sought));
        inst.runOnMainSync(app.playback::next);
        var next = await("next item native", 60_000, s -> current(s, APHELION) && s.playing && s.positionMs > 500);
        Log.i(TAG, "next ok " + describe(next));
    }

    @Test public void previewOnlyTrackIsSkippedNotPlayed() throws Exception {
        play(items(PREVIEW_ONLY, HIRAETH), 0);
        var s = await("preview skipped to full track", 90_000, v -> current(v, HIRAETH) && v.playing);
        Log.i(TAG, "preview skipped " + describe(s));
    }

    @Test public void expiredOrDeniedLocatorIsReResolved() throws Exception {
        SoundCloudStream streams = SoundCloudStream.get(app);
        streams.resolveBlocking(HIRAETH, true);
        assertTrue("controlled 403 prepared", streams.corruptCachedSignatureForTest(HIRAETH));
        play(items(HIRAETH), 0);
        var s = await("recovered after CDN 403", 90_000, v -> current(v, HIRAETH) && v.playing && v.positionMs > 1_000);
        Log.i(TAG, "403 recovered " + describe(s));
    }

    @Test public void cancelledPreflightNeverCallsBack() throws Exception {
        SoundCloudStream streams = SoundCloudStream.get(app);
        streams.invalidate(STARFIRE);
        var called = new AtomicBoolean();
        var cancel = new AtomicReference<Runnable>();
        inst.runOnMainSync(() -> cancel.set(streams.preflight(STARFIRE, r -> called.set(true), c -> called.set(true))));
        cancel.get().run();
        long end = System.currentTimeMillis() + 45_000;
        while (!streams.cachedForTest(STARFIRE) && System.currentTimeMillis() < end) Thread.sleep(250);
        Thread.sleep(1_000);
        inst.runOnMainSync(() -> { });
        assertTrue("resolve finished in background", streams.cachedForTest(STARFIRE));
        assertFalse("stale callback suppressed", called.get());
    }

    @Test public void rapidQueueReplacementKeepsNewestSelection() throws Exception {
        SoundCloudStream.get(app).invalidate(CONVERGENCE);
        play(items(CONVERGENCE), 0);
        Thread.sleep(300);
        play(items(PHOENIX), 0);
        var s = await("newest selection wins", 90_000, v -> current(v, PHOENIX) && v.playing);
        Thread.sleep(3_000);
        assertTrue("older resolve did not override", current(state(), PHOENIX));
        Log.i(TAG, "stale guarded " + describe(s));
    }

    @Test public void snapshotStoresPermalinksButNoSignedUrl() throws Exception {
        play(items(HIRAETH, UNRAVELING), 0);
        await("playing", 60_000, s -> current(s, HIRAETH) && s.playing);
        Thread.sleep(6_500); // snapshot sampling interval is 5 s
        String snapshot = app.getSharedPreferences("native_playback", Context.MODE_PRIVATE).getString("snapshot", "");
        assertTrue(snapshot.contains("hiraeth-cc-by"));
        assertFalse("no signed stream URL persisted", snapshot.contains("media-streaming") || snapshot.contains("Signature")
                || snapshot.contains("Policy=") || snapshot.contains("client_id"));
    }

    @Test public void sleepTimerEndOfItemStopsStreamWithoutAutoNext() throws Exception {
        play(items(HIRAETH, APHELION), 0);
        await("playing", 60_000, s -> current(s, HIRAETH) && s.playing);
        var available = new AtomicBoolean();
        inst.runOnMainSync(() -> {
            var sleep = app.playbackTools.sleep().getValue();
            available.set(sleep != null && sleep.available);
            app.playback.seek(338_000);
        });
        assertTrue("sleep timer offered for native stream", available.get());
        await("near end", 30_000, s -> s.playing && s.positionMs >= 338_000);
        inst.runOnMainSync(app.playbackTools::stopAtEndOfItem);
        var stopped = await("stopped at end of item", 40_000, s -> !s.willPlay);
        Thread.sleep(2_000);
        Log.i(TAG, "sleep end-of-item " + describe(state()));
        assertFalse("did not continue into next stream", state().playing);
        assertNotNull(stopped.item);
    }

    @Test public void embeddedOwnerPausesNativeStream() throws Exception {
        play(items(HIRAETH), 0);
        await("playing", 60_000, s -> current(s, HIRAETH) && s.playing);
        Object owner = new Object();
        var stopped = new AtomicBoolean();
        inst.runOnMainSync(() -> app.playback.enterEmbeddedPlayback(owner, () -> stopped.set(true)));
        try {
            Thread.sleep(1_500);
            var s = state();
            Log.i(TAG, "embedded owner " + describe(s) + " nativeActive=" + app.playback.nativeActive());
            assertFalse("native stream not reported playing under embedded owner", s.playing);
            assertFalse(app.playback.nativeActive());
        } finally {
            inst.runOnMainSync(() -> app.playback.leaveEmbeddedPlayback(owner));
        }
    }

    /** Starts the ≥15-minute background queue; the shell harness turns the screen off and samples it. */
    @Test public void startLongBackgroundQueue() throws Exception {
        Assume.assumeTrue("long run only on request",
                "true".equals(InstrumentationRegistry.getArguments().getString("longRun")));
        play(items(HIRAETH, APHELION, CONVERGENCE, PHOENIX, STARFIRE, UNRAVELING), 0);
        await("long queue playing", 60_000, s -> current(s, HIRAETH) && s.playing);
        var latch = new CountDownLatch(1);
        latch.await(2, TimeUnit.SECONDS);
    }
}
