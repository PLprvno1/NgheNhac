package com.example.nghenhac.data.soundcloud;

import android.os.CancellationSignal;
import android.os.OperationCanceledException;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class Task14SoundCloudTest {
    @Test public void controlledPaginationDedupExpiryAndBoundedEnrichment() throws Exception {
        AtomicLong time = new AtomicLong();
        AtomicInteger indexRequests = new AtomicInteger();
        AtomicInteger embeds = new AtomicInteger();
        JSONArray rows = new JSONArray();
        for (int i = 0; i < 13; i++) {
            rows.put(raw(i));
        }
        rows.put(raw(0));
        var client = new SoundCloudSearchClient((query, signal) -> {
            indexRequests.incrementAndGet();
            return rows;
        }, (permalink, signal) -> {
            int attempt = embeds.incrementAndGet();
            if (attempt == 1) throw new IOException("controlled bad artwork");
            return new SoundCloudSearchClient.Metadata("Official title", "Author", null);
        }, time::get);

        var signal = new CancellationSignal();
        long start = android.os.SystemClock.elapsedRealtimeNanos();
        var first = client.page("  Tone  ", null, false, signal);
        long cold = android.os.SystemClock.elapsedRealtimeNanos() - start;
        assertEquals(8, first.rows().size());
        assertEquals("8", first.nextToken());
        assertEquals(2, client.enrich(first.rows(), signal).stream().limit(2).count());
        assertEquals(2, embeds.get());
        start = android.os.SystemClock.elapsedRealtimeNanos();
        var cached = client.page("tone", null, false, signal);
        long warm = android.os.SystemClock.elapsedRealtimeNanos() - start;
        client.enrich(cached.rows(), signal);
        assertEquals(2, embeds.get());
        var second = client.page("tone", first.nextToken(), false, signal);
        assertEquals(5, second.rows().size());
        assertNull(second.nextToken());
        var unique = new HashSet<String>();
        first.rows().forEach(row -> assertTrue(unique.add(row.permalink())));
        second.rows().forEach(row -> assertTrue(unique.add(row.permalink())));
        assertEquals(1, indexRequests.get());

        client.page("tone", null, true, signal);
        assertEquals(2, indexRequests.get());
        time.set(600_001);
        assertEquals("PAGE_EXPIRED", assertThrows(SoundCloudSearchClient.Failure.class,
                () -> client.page("tone", "8", false, signal)).code);
        assertEquals(2, indexRequests.get());
        client.page("tone", null, false, signal);
        assertEquals(3, indexRequests.get());
        signal.cancel();
        assertThrows(OperationCanceledException.class, () -> client.page("other", null, false, signal));
        assertEquals(3, indexRequests.get());
        android.util.Log.i("Task14", "controlled SC coldNs=" + cold + " warmNs=" + warm
                + " first=8 next=5 index=3 oembed=2");
    }

    private static JSONObject raw(int i) throws JSONException {
        return new JSONObject().put("url", "https://soundcloud.com/creator/tone-" + i)
                .put("title", "Tone " + i).put("score", 1.0 / (i + 1));
    }
}
