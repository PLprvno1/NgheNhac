package com.example.nghenhac.playback.nativeaudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.content.Context;
import android.os.SystemClock;
import android.util.Log;

import androidx.media3.common.MediaItem;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;
import com.example.nghenhac.playback.soundcloud.SoundCloudStream;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/** TASK15B.1 identity + metadata. Live cases need {@code -e liveSoundCloud true}. */
@RunWith(AndroidJUnit4.class)
public class Task15B1IdentityTest {
    static final String HIRAETH = "https://soundcloud.com/scottbuckley/hiraeth-cc-by";
    static final String SENTINEL = "https://soundcloud.com/scottbuckley/sentinel-cc-by";
    private static final String TAG = "Task15B1";
    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app = MusicApplication.from(inst.getTargetContext());

    private static void requireStream() {
        Assume.assumeTrue("Demo build with native SoundCloud stream", SoundCloudStream.available());
    }

    @Test public void identityIsSourceAgnosticAndStable() {
        var local = QueueMedia.create("a", "content://media/external/audio/media/101", "T", "A", null, null, 1000L);
        assertEquals(new TrackKey(MusicSource.LOCAL, "content://media/external/audio/media/101"), QueueMedia.identity(local));
        assertEquals("LOCAL:content://media/external/audio/media/101", QueueMedia.trackKey(local));
        requireStream();
        var upper = QueueMedia.soundCloud("https://soundcloud.com/ScottBuckley/Hiraeth-CC-BY?si=x1", "Hiraeth", "Scott", null, null);
        var lower = QueueMedia.soundCloud(HIRAETH, "Hiraeth", "Scott", null, null);
        assertEquals(SoundCloudIdentity.key(HIRAETH), QueueMedia.identity(upper));
        assertEquals(QueueMedia.identity(upper), QueueMedia.identity(lower));
        assertEquals("stream URI is the normalised permalink", HIRAETH, QueueMedia.uri(upper));
        assertNull("LOCAL-only features keep ignoring SoundCloud items", QueueMedia.trackKey(lower));
        assertTrue(!QueueMedia.identity(lower).equals(QueueMedia.identity(QueueMedia.soundCloud(SENTINEL, "x", "y", null, null))));
    }

    @Test public void downloadedTrackRetainsLocalKeyAndSoundCloudOrigin() {
        var uri = "content://media/external/audio/media/102";
        var localKey = new TrackKey(MusicSource.LOCAL, uri);
        var origin = SoundCloudIdentity.key(HIRAETH);
        var local = new com.example.nghenhac.domain.model.MusicTrack(localKey, "Edited title", "Edited artist",
                null, null, 1000L, uri, com.example.nghenhac.domain.model.MusicTrack.Availability.AVAILABLE, origin);
        var downloaded = QueueMedia.fromTrack(local);
        assertEquals(localKey, QueueMedia.identity(downloaded));
        assertEquals(origin, QueueMedia.downloadOrigin(downloaded));
        assertEquals("Edited title", downloaded.mediaMetadata.title);
        assertNull(QueueMedia.downloadOrigin(QueueMedia.create("local", uri, "Edited title", "Edited artist",
                null, null, 1000L)));
    }

    @Test public void enrichmentPreservesEachExistingFieldIndependently() {
        requireStream();
        var missingTitle = QueueMedia.soundCloud(HIRAETH, null, "Edited artist", null, null);
        var title = QueueMedia.enriched(missingTitle, "Resolved title", "Other artist", null, 500L, "10");
        assertEquals("Resolved title", title.mediaMetadata.title);
        assertEquals("Edited artist", title.mediaMetadata.artist);
        assertNull(QueueMedia.enriched(title, "Other title", "Other artist", null, 500L, "20"));

        var missingArtist = QueueMedia.soundCloud(HIRAETH, "Edited title", null, null, null);
        var artist = QueueMedia.enriched(missingArtist, "Other title", "Resolved artist", null, null, null);
        assertEquals("Edited title", artist.mediaMetadata.title);
        assertEquals("Resolved artist", artist.mediaMetadata.artist);
    }

    @Test public void untitledItemGetsFallbackThenResolverMetadataWithoutOverwritingSearchText() {
        requireStream();
        var untitled = QueueMedia.soundCloud(HIRAETH, null, null, null, null);
        assertEquals("Hiraeth Cc By", String.valueOf(untitled.mediaMetadata.title));
        assertEquals("Scottbuckley", String.valueOf(untitled.mediaMetadata.artist));
        assertEquals(QueueMedia.ORIGIN_FALLBACK, QueueMedia.metadataOrigin(untitled));
        var enriched = QueueMedia.enriched(untitled, "Hiraeth (CC-BY)", "Scott Buckley",
                "https://i1.sndcdn.com/artworks-tGMzyGSzRbPNr8kd-SzyXmQ-t500x500.jpg", 346_244L, "838919956");
        assertNotNull(enriched);
        assertEquals("Hiraeth (CC-BY)", String.valueOf(enriched.mediaMetadata.title));
        assertEquals("Scott Buckley", String.valueOf(enriched.mediaMetadata.artist));
        assertEquals(Long.valueOf(346_244L), enriched.mediaMetadata.durationMs);
        assertNotNull(enriched.mediaMetadata.artworkUri);
        assertEquals("838919956", QueueMedia.soundCloudTrackId(enriched));
        assertEquals(QueueMedia.ORIGIN_RESOLVER, QueueMedia.metadataOrigin(enriched));
        assertEquals("same local configuration (no re-prepare)", untitled.localConfiguration, enriched.localConfiguration);
        assertEquals(untitled.mediaId, enriched.mediaId);
        // Search-provided text is kept; only missing fields are filled. Idempotent.
        var search = QueueMedia.soundCloud(HIRAETH, "Hiraeth (CC-BY)", "Scott Buckley", null, null);
        var filled = QueueMedia.enriched(search, "Other Title", "Other Artist", null, 346_244L, null);
        assertEquals("Hiraeth (CC-BY)", String.valueOf(filled.mediaMetadata.title));
        assertEquals("Scott Buckley", String.valueOf(filled.mediaMetadata.artist));
        assertEquals(Long.valueOf(346_244L), filled.mediaMetadata.durationMs);
        assertNull(QueueMedia.enriched(filled, "Other Title", "Other Artist", null, 346_244L, null));
    }

    @Test public void snapshotRoundTripKeepsIdentityProvenanceAndArtwork() {
        requireStream();
        Context context = app;
        var store = new PlaybackSnapshot(context, "task15b1_snapshot_test");
        try {
            var sc = QueueMedia.soundCloud(SENTINEL, "Sentinel (CC-BY)", "Scott Buckley",
                    "https://i3.sndcdn.com/artworks-abcdef-t500x500.jpg", 203_281L, QueueMedia.ORIGIN_RESOLVER, "1824096060");
            var fallback = QueueMedia.soundCloud(HIRAETH, null, null, null, null);
            store.write(new PlaybackSnapshot.Data(List.of(sc, fallback), List.of(), sc.mediaId, 12_000, false, 0, 0));
            var restored = store.read();
            assertEquals(2, restored.items.size());
            MediaItem first = restored.items.get(0), second = restored.items.get(1);
            assertEquals(QueueMedia.identity(sc), QueueMedia.identity(first));
            assertEquals("Sentinel (CC-BY)", String.valueOf(first.mediaMetadata.title));
            assertEquals("https://i3.sndcdn.com/artworks-abcdef-t500x500.jpg", String.valueOf(first.mediaMetadata.artworkUri));
            assertEquals(Long.valueOf(203_281L), first.mediaMetadata.durationMs);
            assertEquals("1824096060", QueueMedia.soundCloudTrackId(first));
            assertEquals(QueueMedia.ORIGIN_RESOLVER, QueueMedia.metadataOrigin(first));
            assertEquals("fallback stays marked so a later resolve can replace it",
                    QueueMedia.ORIGIN_FALLBACK, QueueMedia.metadataOrigin(second));
            assertEquals(12_000, restored.position);
            String raw = context.getSharedPreferences("task15b1_snapshot_test", Context.MODE_PRIVATE).getString("snapshot", "");
            assertTrue(!raw.contains("media-streaming") && !raw.contains("Signature"));
        } finally {
            context.getSharedPreferences("task15b1_snapshot_test", Context.MODE_PRIVATE).edit().clear().commit();
            context.deleteSharedPreferences("task15b1_snapshot_test");
        }
    }

    // ---------- live ----------

    private PlaybackState state() {
        var value = new AtomicReference<PlaybackState>();
        inst.runOnMainSync(() -> value.set(app.playback.state().getValue()));
        return value.get();
    }

    private PlaybackState await(String what, long ms, Predicate<PlaybackState> done) {
        long end = SystemClock.elapsedRealtime() + ms;
        PlaybackState last = null;
        while (SystemClock.elapsedRealtime() < end) {
            last = state();
            if (last != null && done.test(last)) return last;
            SystemClock.sleep(200);
        }
        throw new AssertionError("Timed out: " + what);
    }

    @Test public void liveUntitledStreamIsEnrichedWhilePlayingAndQuickSwitchKeepsNewestMetadata() throws Exception {
        requireStream();
        Assume.assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("liveSoundCloud")));
        SoundCloudStream.get(app).invalidate(HIRAETH);
        SoundCloudStream.get(app).invalidate(SENTINEL);
        inst.runOnMainSync(app.playback::connect);
        try {
            var untitled = QueueMedia.soundCloud(HIRAETH, null, null, null, null);
            var ok = new AtomicBoolean();
            inst.runOnMainSync(() -> ok.set(app.playback.playNativeItems(List.of(untitled), 0)));
            assertTrue(ok.get());
            var playing = await("hiraeth playing", 60_000, s -> s.playing && s.positionMs > 500);
            var enriched = await("metadata enriched", 20_000,
                    s -> s.item != null && "Hiraeth (CC-BY)".equals(String.valueOf(s.item.mediaMetadata.title)));
            Log.i(TAG, "enriched title=" + enriched.item.mediaMetadata.title + " artist=" + enriched.item.mediaMetadata.artist
                    + " durationMeta=" + enriched.item.mediaMetadata.durationMs + " art=" + (enriched.item.mediaMetadata.artworkUri != null)
                    + " id=" + QueueMedia.identity(enriched.item) + " trackId=" + QueueMedia.soundCloudTrackId(enriched.item)
                    + " origin=" + QueueMedia.metadataOrigin(enriched.item) + " mediaIdSame=" + enriched.item.mediaId.equals(untitled.mediaId));
            assertEquals("Scott Buckley", String.valueOf(enriched.item.mediaMetadata.artist));
            assertEquals(untitled.mediaId, enriched.item.mediaId);
            assertEquals(QueueMedia.ORIGIN_RESOLVER, QueueMedia.metadataOrigin(enriched.item));
            long before = state().positionMs;
            SystemClock.sleep(3_000);
            var after = state();
            Log.i(TAG, "continuity position " + playing.positionMs + "->" + before + "->" + after.positionMs);
            assertTrue("kept playing through enrichment", after.playing && after.positionMs > before + 2_000);

            // Quick source switch: the older item's late metadata must not land on the new item.
            var sentinel = QueueMedia.soundCloud(SENTINEL, null, null, null, null);
            var hiraethAgain = QueueMedia.soundCloud(HIRAETH, null, null, null, null);
            inst.runOnMainSync(() -> app.playback.playNativeItems(List.of(hiraethAgain), 0));
            inst.runOnMainSync(() -> app.playback.playNativeItems(List.of(sentinel), 0));
            var switched = await("sentinel enriched", 60_000, s -> s.playing && s.item != null
                    && sentinel.mediaId.equals(s.item.mediaId) && "Sentinel (CC-BY)".equals(String.valueOf(s.item.mediaMetadata.title)));
            SoundCloudStream.get(app).invalidate(HIRAETH);
            SystemClock.sleep(3_000);
            var settled = state();
            Log.i(TAG, "quick switch current=" + settled.item.mediaMetadata.title + " id=" + QueueMedia.identity(settled.item));
            assertEquals(SoundCloudIdentity.key(SENTINEL), QueueMedia.identity(settled.item));
            assertEquals("Sentinel (CC-BY)", String.valueOf(settled.item.mediaMetadata.title));
        } finally {
            if (!"true".equals(InstrumentationRegistry.getArguments().getString("keepPlaying")))
                inst.runOnMainSync(app.playback::pauseNativePlayback);
            inst.runOnMainSync(app.playback::disconnect);
        }
    }
}
