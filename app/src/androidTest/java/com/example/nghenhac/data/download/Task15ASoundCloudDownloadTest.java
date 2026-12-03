package com.example.nghenhac.data.download;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.security.MessageDigest;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/**
 * TASK15A. Catalog checks always run; network cases need {@code -e liveScDownload true}. Downloads created here are
 * removed by {@link #zzCleanupTask15ADownloads} unless {@code -e keepScDownloads true}.
 */
@RunWith(AndroidJUnit4.class)
@org.junit.FixMethodOrder(org.junit.runners.MethodSorters.NAME_ASCENDING)
public class Task15ASoundCloudDownloadTest {
    static final String SC = "https://soundcloud.com/scottbuckley/";
    static final String HIRAETH = SC + "hiraeth-cc-by", SENTINEL = SC + "sentinel-cc-by", INCREDULITY = SC + "incredulity-cc-by",
            CONVERGENCE = SC + "convergence-cc-by", STARFIRE = SC + "starfire-cc-by", UNRAVELING = SC + "unraveling-cc-by";
    private static final String TAG = "Task15A";
    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app = MusicApplication.from(inst.getTargetContext());

    private static void live() {
        Assume.assumeTrue("Pass -e liveScDownload true",
                "true".equals(InstrumentationRegistry.getArguments().getString("liveScDownload")));
    }

    private void shell(String command) throws Exception {
        try (var in = new ParcelFileDescriptor.AutoCloseInputStream(inst.getUiAutomation().executeShellCommand(command))) {
            byte[] block = new byte[1024];
            while (in.read(block) != -1) { /* drain */ }
        }
    }

    private DownloadTask row(String key) { return app.database.downloads().bySource(key); }

    private DownloadTask await(String what, String key, long ms, Predicate<DownloadTask> done) {
        long end = SystemClock.elapsedRealtime() + ms;
        DownloadTask last = null;
        while (SystemClock.elapsedRealtime() < end) {
            last = row(key);
            if (last != null && done.test(last)) return last;
            SystemClock.sleep(100);
        }
        throw new AssertionError("Timed out: " + what + " state=" + (last == null ? null : last.state + "/" + last.failure));
    }

    private void start(DownloadSourceResolver.Source source) {
        inst.runOnMainSync(() -> app.downloads.start(app, source));
    }

    private static String hex(byte[] bytes) {
        var out = new StringBuilder();
        for (byte b : bytes) out.append(String.format("%02x", b));
        return out.toString();
    }

    private String sha1(Uri uri) throws Exception {
        var digest = MessageDigest.getInstance("SHA-1");
        try (var in = app.getContentResolver().openInputStream(uri)) {
            byte[] block = new byte[65536];
            for (int n; (n = in.read(block)) != -1;) digest.update(block, 0, n);
        }
        return hex(digest.digest());
    }

    private File stage(DownloadTask task) { return new File(app.getCacheDir(), "downloads/" + task.id + ".part"); }

    // ---------- always-on catalog / capability checks ----------

    @Test public void verifiedMappingsOnlyForPairedLicensedTracks() {
        var resolver = app.downloads.resolver;
        for (String link : List.of(HIRAETH, SENTINEL, INCREDULITY, CONVERGENCE, STARFIRE, UNRAVELING)) {
            var source = resolver.soundCloudVerified(link);
            assertNotNull(link, source);
            assertEquals("CC BY 4.0", source.rights());
            assertTrue(source.url().startsWith("https://www.scottbuckley.com.au/library/wp-content/uploads/"));
            assertTrue(source.sha1().matches("[a-f0-9]{40}"));
            assertEquals("ARTIST_OFFICIAL", resolver.provider(source.key()));
            assertTrue(resolver.licenseSource(source.key()).startsWith("https://www.scottbuckley.com.au/library/"));
            assertNotNull("verified cover", resolver.artwork(source.key()));
        }
        // Rejected during pairing: different mix (Phoenix) or SoundCloud licence field not CC (Aphelion, In This Moment).
        assertNull(resolver.soundCloudVerified(SC + "phoenix-cc-by-1"));
        assertNull(resolver.soundCloudVerified(SC + "aphelion-cc-by"));
        assertNull(resolver.soundCloudVerified(SC + "in-this-moment-cc-by"));
        // Streaming access is not a download right.
        assertNull(resolver.soundCloudVerified("https://soundcloud.com/the80m/the-following"));
        assertNull(resolver.soundCloudVerified(null));
        // Pre-existing licensed archive mapping remains available (not artist-official).
        assertNotNull(resolver.soundCloudVerified("https://soundcloud.com/open-goldberg/kimiko-ishizaka-goldberg-12"));
        assertEquals("", resolver.provider("SOUNDCLOUD:https://soundcloud.com/open-goldberg/kimiko-ishizaka-goldberg-12"));
    }

    // ---------- live downloads ----------

    @Test public void a1_downloadVerifiedOfficialFileIntoOfflineLibrary() throws Exception {
        live();
        var source = app.downloads.resolver.soundCloudVerified(HIRAETH);
        assertNull("fresh run required", row(source.key()));
        long begin = SystemClock.elapsedRealtime();
        start(source);
        var done = await("Hiraeth completed", source.key(), 180_000, t -> DownloadTask.terminal(t.state));
        Log.i(TAG, "hiraeth state=" + done.state + " failure=" + done.failure + " ms=" + (SystemClock.elapsedRealtime() - begin)
                + " bytes=" + done.bytes + " durationMs=" + done.durationMs);
        assertEquals(DownloadTask.COMPLETED, done.state);
        var uri = Uri.parse(done.localUri);
        // Byte-identical to the artist's file (pinned SHA-1), full length, valid MPEG audio with tags.
        assertEquals(source.sha1(), sha1(uri));
        assertTrue("full track, not preview: " + done.durationMs, Math.abs(done.durationMs - 346_244) < 1_500);
        var extractor = new MediaExtractor();
        try {
            extractor.setDataSource(app, uri, null);
            MediaFormat format = extractor.getTrackFormat(0);
            Log.i(TAG, "format mime=" + format.getString(MediaFormat.KEY_MIME) + " rate=" + format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    + " channels=" + format.getInteger(MediaFormat.KEY_CHANNEL_COUNT));
            assertEquals("audio/mpeg", format.getString(MediaFormat.KEY_MIME));
        } finally { extractor.release(); }
        try (var tags = new MediaMetadataRetriever()) {
            tags.setDataSource(app, uri);
            Log.i(TAG, "tags title=" + tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    + " artist=" + tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    + " durationMs=" + tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
        }
        assertEquals("Scott Buckley", done.artist);
        // Offline library entry carries the saved cover; identity stays the SoundCloud permalink.
        var local = app.downloads.asLocal(done);
        assertNotNull(local);
        assertTrue("cover saved: " + local.artwork, local.artwork != null && local.artwork.startsWith("file:"));
        assertTrue(app.downloads.localTracks().stream().anyMatch(t -> t.sourceUri.equals(done.localUri)));
        assertEquals("SOUNDCLOUD:" + HIRAETH, done.sourceKey);
        assertTrue("no signed URL / credentials persisted", done.url.isEmpty());
        var attribution = new String(java.nio.file.Files.readAllBytes(
                new File(app.getFilesDir(), "download-attribution/" + done.id + ".json").toPath()));
        Log.i(TAG, "attribution " + attribution);
        assertTrue(attribution.contains("\"provider\":\"ARTIST_OFFICIAL\"") && attribution.contains("hiraeth-cc-by"));
        assertFalse(attribution.contains("sndcdn.com/") && attribution.contains("Signature"));
        assertFalse(stage(done).exists());
    }

    @Test public void a2_secondStartIsDeduplicated() throws Exception {
        live();
        var source = app.downloads.resolver.soundCloudVerified(HIRAETH);
        var before = row(source.key());
        Assume.assumeTrue("needs a1", before != null && DownloadTask.COMPLETED.equals(before.state));
        int count = app.database.downloads().completed().size();
        start(source);
        SystemClock.sleep(3_000);
        var after = row(source.key());
        assertEquals(before.id, after.id);
        assertEquals(before.localUri, after.localUri);
        assertEquals(DownloadTask.COMPLETED, after.state);
        assertEquals(count, app.database.downloads().completed().size());
    }

    @Test public void a3_cancelCleansStageThenRetryCompletes() throws Exception {
        live();
        var source = app.downloads.resolver.soundCloudVerified(UNRAVELING);
        assertNull("fresh run required", row(source.key()));
        start(source);
        var running = await("Unraveling downloading", source.key(), 60_000,
                t -> DownloadTask.DOWNLOADING.equals(t.state) || DownloadTask.terminal(t.state));
        inst.runOnMainSync(() -> app.downloads.cancel(running.id));
        var cancelled = await("cancelled", source.key(), 30_000, t -> DownloadTask.terminal(t.state));
        Log.i(TAG, "cancel state=" + cancelled.state + " failure=" + cancelled.failure);
        assertEquals(DownloadTask.CANCELLED, cancelled.state);
        assertFalse("stage removed after cancel", stage(cancelled).exists());
        assertNull(cancelled.localUri);
        inst.runOnMainSync(() -> app.downloads.retry(app, cancelled));
        var done = await("retry completes", source.key(), 180_000,
                t -> DownloadTask.COMPLETED.equals(t.state) || DownloadTask.FAILED.equals(t.state));
        assertEquals(DownloadTask.COMPLETED, done.state);
        assertEquals(source.sha1(), sha1(Uri.parse(done.localUri)));
    }

    @Test public void a4_networkLossFailsCleanlyThenRetryRecovers() throws Exception {
        live();
        var source = app.downloads.resolver.soundCloudVerified(INCREDULITY);
        assertNull("fresh run required", row(source.key()));
        start(source);
        try {
            await("Incredulity downloading", source.key(), 60_000,
                    t -> DownloadTask.DOWNLOADING.equals(t.state) && t.bytes > 0 || DownloadTask.terminal(t.state));
            shell("svc wifi disable");
            shell("svc data disable");
            var failed = await("fails offline", source.key(), 120_000, t -> DownloadTask.terminal(t.state));
            Log.i(TAG, "offline state=" + failed.state + " failure=" + failed.failure + " bytes=" + failed.bytes);
            assertEquals(DownloadTask.FAILED, failed.state);
            assertFalse("partial stage removed", stage(failed).exists());
            assertNull(failed.localUri);
        } finally {
            shell("svc wifi enable");
            shell("svc data enable");
        }
        SystemClock.sleep(8_000);
        var failed = row(source.key());
        inst.runOnMainSync(() -> app.downloads.retry(app, failed));
        var done = await("retry after reconnect", source.key(), 180_000,
                t -> DownloadTask.COMPLETED.equals(t.state) || DownloadTask.FAILED.equals(t.state) && t.attempts > 1);
        Log.i(TAG, "reconnect state=" + done.state + " attempts=" + done.attempts);
        assertEquals(DownloadTask.COMPLETED, done.state);
    }

    @Test public void a5_wrongChecksumNeverCompletes() throws Exception {
        live();
        var real = app.downloads.resolver.soundCloudVerified(CONVERGENCE);
        // Controlled: same official file, deliberately wrong pinned checksum, separate key → must not publish.
        var bad = new DownloadSourceResolver.Source("LICENSED:task15a-wrong-sha1", "TASK15A wrong checksum", real.url(),
                "MP3", "Scott Buckley", "CC BY 4.0", "", "0000000000000000000000000000000000000000");
        var finished = new CountDownLatch(1);
        app.downloads.submit(bad, id -> { }, finished::countDown);
        assertTrue(finished.await(180, TimeUnit.SECONDS));
        var result = row(bad.key());
        Log.i(TAG, "wrong sha1 state=" + result.state + " failure=" + result.failure);
        assertEquals(DownloadTask.FAILED, result.state);
        assertNull(result.localUri);
        assertFalse(stage(result).exists());
        app.database.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM download_tasks WHERE id=?", new Object[]{result.id});
    }

    @Test public void a6_downloadWhileStreamingKeepsPlayback() throws Exception {
        live();
        Assume.assumeTrue(com.example.nghenhac.playback.soundcloud.SoundCloudStream.available());
        var source = app.downloads.resolver.soundCloudVerified(STARFIRE);
        assertNull("fresh run required", row(source.key()));
        inst.runOnMainSync(app.playback::connect);
        try {
            var item = QueueMedia.soundCloud(SC + "sentinel-cc-by", null, null, null, null);
            var ok = new AtomicBoolean();
            inst.runOnMainSync(() -> ok.set(app.playback.playNativeItems(List.of(item), 0)));
            assertTrue(ok.get());
            long end = SystemClock.elapsedRealtime() + 60_000;
            var playing = new AtomicBoolean();
            while (!playing.get() && SystemClock.elapsedRealtime() < end) {
                inst.runOnMainSync(() -> playing.set(app.playback.state().getValue() != null && app.playback.state().getValue().playing));
                SystemClock.sleep(200);
            }
            assertTrue("stream playing", playing.get());
            start(source);
            var position = new AtomicReference<Long>();
            inst.runOnMainSync(() -> position.set(app.playback.state().getValue().positionMs));
            var done = await("Starfire completes during playback", source.key(), 180_000, t -> DownloadTask.terminal(t.state));
            var after = new AtomicReference<com.example.nghenhac.playback.nativeaudio.PlaybackState>();
            inst.runOnMainSync(() -> after.set(app.playback.state().getValue()));
            Log.i(TAG, "while streaming download=" + done.state + " playing=" + after.get().playing
                    + " position " + position.get() + "->" + after.get().positionMs);
            assertEquals(DownloadTask.COMPLETED, done.state);
            assertTrue("stream kept playing", after.get().playing && after.get().positionMs > position.get());
        } finally {
            inst.runOnMainSync(() -> { app.playback.pauseNativePlayback(); app.playback.disconnect(); });
        }
    }

    @Test public void a7_deletedFileIsDetectedAndLocalFirstFallsBack() throws Exception {
        live();
        var source = app.downloads.resolver.soundCloudVerified(STARFIRE);
        var done = row(source.key());
        Assume.assumeTrue("needs a6", done != null && DownloadTask.COMPLETED.equals(done.state));
        // Controlled: the user deletes the file outside the app.
        assertEquals(1, app.getContentResolver().delete(Uri.parse(done.localUri), null, null));
        var resolved = new AtomicReference<DownloadTask>();
        var latch = new CountDownLatch(1);
        inst.runOnMainSync(() -> app.downloads.resolve(source.key(), t -> { resolved.set(t); latch.countDown(); }));
        assertTrue(latch.await(20, TimeUnit.SECONDS));
        assertNull("missing file is not offered as offline", resolved.get());
        var marked = row(source.key());
        Log.i(TAG, "missing state=" + marked.state + " failure=" + marked.failure);
        assertEquals(DownloadTask.FAILED, marked.state);
        assertEquals("missing", marked.failure);
        assertTrue(app.downloads.canRetry(marked));
    }

    /** Cleanup of every row/file this class created (runs last by name). */
    @Test public void zzCleanupTask15ADownloads() throws Exception {
        live();
        Assume.assumeFalse("true".equals(InstrumentationRegistry.getArguments().getString("keepScDownloads")));
        for (String link : List.of(HIRAETH, SENTINEL, INCREDULITY, CONVERGENCE, STARFIRE, UNRAVELING)) {
            var task = row("SOUNDCLOUD:" + link);
            if (task == null) continue;
            if (DownloadTask.COMPLETED.equals(task.state)) {
                var latch = new CountDownLatch(1);
                var ok = new AtomicBoolean();
                inst.runOnMainSync(() -> app.downloads.delete(task, r -> { ok.set(r); latch.countDown(); }));
                assertTrue(latch.await(20, TimeUnit.SECONDS));
                assertTrue(ok.get());
            } else {
                app.database.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM download_tasks WHERE id=?", new Object[]{task.id});
                DownloadArtwork.delete(app, task.id);
            }
            new File(app.getFilesDir(), "download-attribution/" + task.id + ".json").delete();
            Log.i(TAG, "cleanup " + link.substring(SC.length()));
        }
    }
}
