package com.example.nghenhac.data.youtube;

import android.os.CancellationSignal;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.net.SocketTimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class Task14YouTubeCacheTest {
    @Test public void keysRefreshExpiryAndFailureIsolation() throws Exception {
        AtomicLong time = new AtomicLong();
        AtomicInteger calls = new AtomicInteger();
        var session = new YouTubeSession(time::get);
        var signal = new CancellationSignal();
        YouTubeSession.Request fetch = () -> new JSONObject().put("result", calls.incrementAndGet());
        assertEquals(1, session.get("video:page1", "search", signal, false, fetch).getInt("result"));
        assertEquals(1, session.get("video:page1", "search", signal, false, fetch).getInt("result"));
        assertEquals(2, session.get("video:page2", "search", signal, false, fetch).getInt("result"));
        assertEquals(3, session.get("playlist:page1", "search", signal, false, fetch).getInt("result"));
        assertThrows(SocketTimeoutException.class, () -> session.get("video:page1", "search", signal, true,
                () -> { throw new SocketTimeoutException(); }));
        assertEquals(1, session.get("video:page1", "search", signal, false, fetch).getInt("result"));
        assertEquals(4, session.get("video:page1", "search", signal, true, fetch).getInt("result"));
        time.set(900_000);
        assertEquals(5, session.get("video:page1", "search", signal, false, fetch).getInt("result"));
        session.clear();
        assertEquals(6, session.get("video:page1", "search", signal, false, fetch).getInt("result"));
    }
}
