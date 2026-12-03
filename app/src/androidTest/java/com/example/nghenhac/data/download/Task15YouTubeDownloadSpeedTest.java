package com.example.nghenhac.data.download;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.os.SystemClock;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.resolver.PythonMediaResolver;
import com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor;
import com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest;

import org.json.JSONObject;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Live: real resolver → ranged YouTube download → MP3 conversion, timing each stage. Opt-in with
 * {@code -e youtubeSpeed true [-e videoId ID]}. The created download is deleted afterwards.
 */
@RunWith(AndroidJUnit4.class)
public class Task15YouTubeDownloadSpeedTest {
    private static final String TAG = "Task15Speed";
    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app = MusicApplication.from(inst.getTargetContext());

    /** On-device comparison: what one un-ranged GET achieves in a fixed window (no file written). */
    private static long[] singleGet(YouTubeDirectDescriptor d, long windowMs) throws Exception {
        var connection = (javax.net.ssl.HttpsURLConnection) new java.net.URL(d.url()).openConnection();
        connection.setRequestProperty("Accept-Encoding", "identity");
        connection.setRequestProperty("User-Agent", d.headers().getOrDefault("User-Agent", "NgheNhac/1.0"));
        long start = SystemClock.elapsedRealtime(), bytes = 0;
        try (var in = connection.getInputStream()) {
            byte[] buffer = new byte[64 * 1024];
            for (int read; (read = in.read(buffer)) != -1;) {
                bytes += read;
                if (SystemClock.elapsedRealtime() - start > windowMs) break;
            }
        } finally { connection.disconnect(); }
        return new long[]{bytes, SystemClock.elapsedRealtime() - start};
    }

    @Test public void rangedYouTubeDownloadAndConversionTiming() throws Exception {
        Assume.assumeTrue("Pass -e youtubeSpeed true", "true".equals(InstrumentationRegistry.getArguments().getString("youtubeSpeed")));
        assertTrue(BuildConfig.YOUTUBE_DIRECT_RESOLVER_ENABLED);
        String id = InstrumentationRegistry.getArguments().getString("videoId", "kJQP7kiw5Fk");
        String key = YouTubeDirectDescriptor.PREFIX + id;
        assertNull("Needs a video not already downloaded", app.database.downloads().bySource(key));
        var request = new YouTubeDownloadRequest(id, "https://www.youtube.com/watch?v=" + id, 1);

        long resolveStart = SystemClock.elapsedRealtime();
        var result = new AtomicReference<JSONObject>();
        var resolved = new CountDownLatch(1);
        inst.runOnMainSync(() -> new PythonMediaResolver(app).youtubeDirect(request, () -> true, json -> {
            result.set(json);
            resolved.countDown();
        }));
        assertTrue("resolver answered", resolved.await(90, TimeUnit.SECONDS));
        long resolveMs = SystemClock.elapsedRealtime() - resolveStart;
        assertEquals("CANDIDATE", result.get().optString("status"));
        var descriptor = YouTubeDirectDescriptor.parse(request, result.get());

        long[] single = singleGet(descriptor, 10_000);
        Log.i(TAG, "single_get bytes=" + single[0] + " ms=" + single[1] + " KiBps=" + (single[0] * 1000 / Math.max(1, single[1]) / 1024));

        var source = new AtomicReference<DownloadSourceResolver.Source>();
        inst.runOnMainSync(() -> {
            source.set(app.downloads.resolver.registerYouTubeDirect(descriptor));
            app.downloads.start(app, source.get());
        });
        Map<String, Long> firstSeen = new LinkedHashMap<>();
        long begin = SystemClock.elapsedRealtime();
        DownloadTask row = null;
        while (SystemClock.elapsedRealtime() - begin < 600_000) {
            row = app.database.downloads().bySource(key);
            if (row != null) {
                firstSeen.putIfAbsent(row.state, SystemClock.elapsedRealtime() - begin);
                if (DownloadTask.terminal(row.state)) break;
            }
            SystemClock.sleep(100);
        }
        assertNotNull(row);
        Log.i(TAG, "resolve_ms=" + resolveMs + " states=" + firstSeen + " bytes=" + row.total + " final=" + row.state
                + " failure=" + row.failure);
        long downloading = firstSeen.getOrDefault(DownloadTask.DOWNLOADING, -1L);
        long afterDownload = firstSeen.entrySet().stream()
                .filter(e -> !e.getKey().equals(DownloadTask.DOWNLOADING) && e.getValue() > downloading && downloading >= 0)
                .mapToLong(Map.Entry::getValue).min().orElse(-1);
        if (downloading >= 0 && afterDownload > 0) {
            long ms = afterDownload - downloading;
            Log.i(TAG, "download_stage_ms=" + ms + " KiBps=" + (row.total * 1000 / Math.max(1, ms) / 1024));
        }
        assertEquals(DownloadTask.COMPLETED, row.state);
        var uri = android.net.Uri.parse(row.localUri);
        var digest = java.security.MessageDigest.getInstance("SHA-256");
        long size = 0;
        try (var in = app.getContentResolver().openInputStream(uri)) {
            byte[] buffer = new byte[64 * 1024];
            for (int read; (read = in.read(buffer)) != -1;) { digest.update(buffer, 0, read); size += read; }
        }
        String duration;
        try (var retriever = new android.media.MediaMetadataRetriever()) {
            retriever.setDataSource(app, uri);
            duration = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
        }
        var hex = new StringBuilder();
        for (byte b : digest.digest()) hex.append(String.format("%02x", b));
        Log.i(TAG, "mp3 size=" + size + " durationMs=" + duration + " sha256=" + hex);

        var deleted = new CountDownLatch(1);
        var ok = new AtomicBoolean();
        DownloadTask finalRow = row;
        inst.runOnMainSync(() -> app.downloads.delete(finalRow, done -> { ok.set(done); deleted.countDown(); }));
        assertTrue(deleted.await(20, TimeUnit.SECONDS));
        Log.i(TAG, "cleanup deleted=" + ok.get());
        assertTrue("test download removed", ok.get());
    }
}
