package com.example.nghenhac.data.youtube;

import android.os.CancellationSignal;
import android.os.SystemClock;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.LongSupplier;

final class YouTubeSession {
    private static final long TTL_MS = TimeUnit.MINUTES.toMillis(15);
    private static final int MAX_PAGES = 40;
    private final Map<String, Cached> cache = new LinkedHashMap<>(16, 0.75f, true);
    private final Map<String, CompletableFuture<JSONObject>> active = new LinkedHashMap<>();
    private final LongSupplier clock;

    YouTubeSession() { this(SystemClock::elapsedRealtime); }
    YouTubeSession(LongSupplier clock) { this.clock = clock; }

    private static final class Cached {
        private final JSONObject data;
        private final long expiresAt;

        Cached(JSONObject data, long expiresAt) {
            this.data = data;
            this.expiresAt = expiresAt;
        }

        public JSONObject data() { return data; }
        public long expiresAt() { return expiresAt; }
    }

    interface Request {
        JSONObject fetch() throws IOException, JSONException;
    }

    JSONObject get(String key, String endpoint, CancellationSignal signal, boolean refresh, Request request)
            throws IOException, JSONException {
        while (!signal.isCanceled()) {
            CompletableFuture<JSONObject> flight;
            boolean owner;
            synchronized (this) {
                long now = clock.getAsLong();
                cache.values().removeIf(entry -> entry.expiresAt() <= now);
                Cached cached = cache.get(key);
                if (cached != null && !refresh) {
                    metric(endpoint, "hit");
                    return cached.data();
                }
                flight = active.get(key);
                owner = flight == null;
                if (owner) {
                    flight = new CompletableFuture<>();
                    active.put(key, flight);
                }
            }
            if (owner) {
                metric(endpoint, "miss");
                return fetch(key, flight, signal, request);
            }
            metric(endpoint, "join");

            try {
                while (!signal.isCanceled()) {
                    try {
                        return flight.get(150, TimeUnit.MILLISECONDS);
                    } catch (TimeoutException ignored) {
                        // Check cancellation without interrupting the shared HTTP request.
                    }
                }
            } catch (ExecutionException error) {
                Throwable cause = error.getCause();
                if (cause instanceof InterruptedIOException && !(cause instanceof java.net.SocketTimeoutException)) {
                    continue;
                }
                if (cause instanceof JSONException) throw (JSONException) cause;
                if (cause instanceof IOException) throw (IOException) cause;
                throw new IOException(cause);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new InterruptedIOException();
            }
        }
        throw new InterruptedIOException();
    }

    private static void metric(String endpoint, String status) {
        if (com.example.nghenhac.BuildConfig.DEBUG) {
            android.util.Log.d("SearchPerf", "youtube " + endpoint + " cache " + status);
        }
    }

    private JSONObject fetch(String key, CompletableFuture<JSONObject> flight, CancellationSignal signal,
                             Request request) throws IOException, JSONException {
        try {
            JSONObject data = request.fetch();
            synchronized (this) {
                if (active.remove(key, flight) && !signal.isCanceled()) {
                    cache.put(key, new Cached(data, clock.getAsLong() + TTL_MS));
                    if (cache.size() > MAX_PAGES) cache.remove(cache.keySet().iterator().next());
                }
            }
            flight.complete(data);
            return data;
        } catch (IOException | JSONException | RuntimeException error) {
            synchronized (this) {
                active.remove(key, flight);
            }
            if (signal.isCanceled()) {
                InterruptedIOException canceled = new InterruptedIOException();
                flight.completeExceptionally(canceled);
                throw canceled;
            }
            flight.completeExceptionally(error);
            throw error;
        }
    }

    synchronized void clear() {
        cache.clear();
        active.clear();
    }
}
