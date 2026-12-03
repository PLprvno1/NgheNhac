package com.example.nghenhac.playback.soundcloud;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

/** TASK 18B: concurrent resolves of one permalink share one resolver call; prewarm never resolves a track. */
@RunWith(AndroidJUnit4.class)
public final class Task18BStreamTest {
    private static final String PAGE = "https://soundcloud.com/test-artist/test-track";

    private static String body(String page) throws Exception {
        return new JSONObject().put("status", "CANDIDATE").put("page", page)
                .put("track", new JSONObject().put("permalink", page).put("policy", "ALLOW").put("id", "1")
                        .put("title", "T").put("creator", "A").put("duration_ms", 1000))
                .put("stream", new JSONObject().put("url",
                                "https://playback.media-streaming.soundcloud.cloud/x/aac_160k/y/playlist.m3u8?expires=1")
                        .put("format", "hls_aac_160k").put("expires_at_ms", System.currentTimeMillis() + 3_600_000L))
                .toString();
    }

    @Test public void concurrentResolvesOfOnePermalinkShareOneCall() throws Exception {
        var calls = new AtomicInteger();
        var requests = new ArrayList<String>();
        var stream = new SoundCloudStream(json -> {
            synchronized (requests) { requests.add(json); }
            calls.incrementAndGet();
            Thread.sleep(400);
            return body(new JSONObject(json).getString("page"));
        }, System::currentTimeMillis);
        var start = new CountDownLatch(1);
        var results = new ArrayList<SoundCloudStream.Resolved>();
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            var thread = new Thread(() -> {
                try {
                    start.await();
                    var value = stream.resolveBlocking(PAGE, false);
                    synchronized (results) { results.add(value); }
                } catch (Exception ignored) { }
            });
            thread.start();
            threads.add(thread);
        }
        start.countDown();
        for (Thread thread : threads) thread.join(5_000);
        assertEquals("one resolver call for four simultaneous callers", 1, calls.get());
        assertEquals(4, results.size());
        assertNotNull(stream.resolveBlocking(PAGE, false));
        assertEquals("a fresh cached locator needs no call", 1, calls.get());
        stream.resolveBlocking(PAGE, true);
        assertEquals("forceFresh still resolves again (403/expiry recovery unchanged)", 2, calls.get());
    }

    @Test public void prewarmSendsOnlyTheWarmRequestOnce() throws Exception {
        var requests = new ArrayList<String>();
        var done = new CountDownLatch(1);
        var stream = new SoundCloudStream(json -> {
            synchronized (requests) { requests.add(json); }
            done.countDown();
            return "{\"status\":\"WARM\"}";
        }, System::currentTimeMillis);
        stream.prewarm();
        stream.prewarm();
        if (SoundCloudStream.available()) {
            assertTrue(done.await(5, java.util.concurrent.TimeUnit.SECONDS));
            Thread.sleep(300);
            assertEquals(1, requests.size());
            assertTrue(new JSONObject(requests.get(0)).getBoolean("warm"));
            assertFalse("no track is resolved by a warm-up", requests.get(0).contains("page"));
        } else {
            Thread.sleep(300);
            assertTrue("Standard profile (no embedded resolver): nothing happens", requests.isEmpty());
        }
    }
}
