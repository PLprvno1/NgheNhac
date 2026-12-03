package com.example.nghenhac.playback.soundcloud;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.nghenhac.BuildConfig;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * TASK15 – public SoundCloud track permalink -> short-lived AAC HLS playlist for the single native ExoPlayer.
 *
 * <p>The permalink is the stable identity stored in MediaItems/snapshots. The signed playlist URL exists only in
 * this RAM cache and is re-resolved when close to expiry, after an access error or on explicit invalidation.
 * Nothing here downloads media, uses cookies, accounts or OAuth tokens, or logs the signed URL.</p>
 */
public final class SoundCloudStream {
    private static final String TAG = "SoundCloudStream";
    /** Re-resolve when less than this remains before the signed URL expires. */
    static final long EXPIRY_MARGIN_MS = 15 * 60_000L;
    /** Upper bound if the locator carries no explicit expiry. */
    static final long DEFAULT_LIFETIME_MS = 30 * 60_000L;
    static final long RESOLVE_TIMEOUT_MS = 40_000L;
    private static final int CACHE_SIZE = 48;
    private static final Set<String> PERMANENT = Set.of("BLOCKED", "PREVIEW_ONLY", "NOT_FOUND",
            "PRIVATE_TRACK_REJECTED", "NOT_STREAMABLE", "NO_FULL_AAC_HLS", "INVALID_TRACK_PERMALINK",
            "IDENTITY_MISMATCH", "MEDIA_ORIGIN_UNSUPPORTED", "DISABLED", "PYTHON_INITIALIZATION_FAILED");

    public record Track(String permalink, String id, String title, String artist, String artwork, Long durationMs,
                        String policy) {}

    public record Resolved(Track track, String url, String format, long expiresAtMs, long resolvedAtMs) {
        @Override public String toString() { // Never print the signed URL.
            return "Resolved{" + track.permalink + ", " + format + ", expiresAt=" + expiresAtMs + "}";
        }
    }

    /** IOException so Media3 surfaces it as a load error on the item being prepared. */
    public static final class StreamException extends IOException {
        public final String code;
        public StreamException(String code) { super("SoundCloud stream " + code); this.code = code; }
        public boolean permanent() { return isPermanent(code); }
    }

    interface Transport { String call(String requestJson) throws Exception; }
    interface Clock { long now(); }

    private static volatile SoundCloudStream instance;
    private final Transport transport;
    private final Clock clock;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "soundcloud-stream");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<String, Resolved> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Resolved> eldest) { return size() > CACHE_SIZE; }
    };
    private final AtomicLong generation = new AtomicLong();
    /** TASK 18B: one resolve per permalink at a time; later callers wait for it instead of queueing a duplicate. */
    private final Map<String, Future<String>> inflight = new java.util.HashMap<>();
    private final AtomicBoolean warming = new AtomicBoolean();
    private Handler main;

    SoundCloudStream(Transport transport, Clock clock) {
        this.transport = transport;
        this.clock = clock;
    }

    public static boolean available() {
        return BuildConfig.DEBUG && BuildConfig.PYTHON_RESOLVER_ENABLED && BuildConfig.SOUNDCLOUD_NATIVE_STREAM_ENABLED;
    }

    public static SoundCloudStream get(Context context) {
        SoundCloudStream value = instance;
        if (value != null) return value;
        synchronized (SoundCloudStream.class) {
            if (instance == null) {
                Context app = context.getApplicationContext();
                instance = new SoundCloudStream(json -> bridge(app, json), System::currentTimeMillis);
            }
            return instance;
        }
    }

    private static String bridge(Context context, String json) throws Exception {
        if (!available()) throw new StreamException("DISABLED");
        try {
            var type = Class.forName("com.example.nghenhac.python.EmbeddedPythonBridge");
            return (String) type.getMethod("soundcloudStream", Context.class, String.class).invoke(null, context, json);
        } catch (java.lang.reflect.InvocationTargetException error) {
            throw new StreamException("PYTHON_RUNTIME_FAILED");
        } catch (ReflectiveOperationException | LinkageError error) {
            throw new StreamException("PYTHON_INITIALIZATION_FAILED");
        }
    }

    /** Canonical public single-track permalink, or null. Sets/profiles are not single tracks. */
    public static String trackPermalink(String value) {
        String link = SoundCloudLink.canonical(value);
        if (link == null || !link.equals(value)) return null;
        String[] parts = link.substring("https://soundcloud.com/".length()).split("/");
        return parts.length == 2 ? link : null;
    }

    static boolean isPermanent(String code) { return code != null && PERMANENT.contains(code); }

    static boolean fresh(Resolved value, long now) {
        return value != null && value.expiresAtMs - now > EXPIRY_MARGIN_MS;
    }

    static boolean acceptedMedia(String url) {
        try {
            URI uri = new URI(url);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            return "https".equals(uri.getScheme()) && uri.getRawUserInfo() == null && uri.getRawFragment() == null
                    && (uri.getPort() == -1 || uri.getPort() == 443) && url.length() <= 16384
                    && (host.equals("playback.media-streaming.soundcloud.cloud") || host.endsWith(".sndcdn.com"));
        } catch (Exception invalid) {
            return false;
        }
    }

    /** Blocking; call off the main thread (Media3 loader thread or {@link #preflight}). */
    public Resolved resolveBlocking(String permalink, boolean forceFresh) throws StreamException {
        String page = trackPermalink(permalink);
        if (page == null) throw new StreamException("INVALID_TRACK_PERMALINK");
        Future<String> call;
        synchronized (cache) {
            Resolved cached = cache.get(page);
            if (!forceFresh && fresh(cached, clock.now())) return cached;
            cache.remove(page);
            call = forceFresh ? null : inflight.get(page);
            if (call == null) {
                long token = generation.incrementAndGet();
                call = worker.submit(() -> transport.call(new JSONObject().put("page", page)
                        .put("generation", token).toString()));
                inflight.put(page, call);
            }
        }
        String body;
        try {
            body = call.get(RESOLVE_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException timeout) {
            call.cancel(true);
            throw new StreamException("NETWORK_TIMEOUT");
        } catch (java.util.concurrent.CancellationException cancelled) {
            throw new StreamException("NETWORK_TIMEOUT"); // another waiter of the same resolve timed out
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new StreamException("CANCELLED");
        } catch (ExecutionException failure) {
            Throwable cause = failure.getCause();
            throw cause instanceof StreamException ? (StreamException) cause : new StreamException("PYTHON_RUNTIME_FAILED");
        } finally {
            synchronized (cache) { inflight.remove(page, call); }
        }
        Resolved resolved = parse(page, body, clock.now());
        synchronized (cache) { cache.put(page, resolved); }
        Log.i(TAG, "resolved " + resolved);
        return resolved;
    }

    static Resolved parse(String page, String body, long now) throws StreamException {
        try {
            JSONObject value = new JSONObject(body);
            if (!"CANDIDATE".equals(value.optString("status"))) {
                String code = value.optString("code", "EXTRACTOR_FAILED");
                Log.i(TAG, "resolver refused " + page + " code=" + code);
                throw new StreamException(code.isEmpty() ? "EXTRACTOR_FAILED" : code);
            }
            if (!page.equals(value.optString("page"))) throw new StreamException("IDENTITY_MISMATCH");
            JSONObject t = value.getJSONObject("track");
            JSONObject s = value.getJSONObject("stream");
            if (!page.equals(t.optString("permalink")) || !"ALLOW".equals(t.optString("policy"))
                    && !"MONETIZE".equals(t.optString("policy"))) {
                throw new StreamException("IDENTITY_MISMATCH");
            }
            String url = s.getString("url");
            if (!acceptedMedia(url)) throw new StreamException("MEDIA_ORIGIN_UNSUPPORTED");
            long expires = s.isNull("expires_at_ms") ? 0 : s.optLong("expires_at_ms");
            long ceiling = now + DEFAULT_LIFETIME_MS + EXPIRY_MARGIN_MS;
            if (expires <= 0) expires = ceiling;
            Long duration = t.isNull("duration_ms") ? null : t.optLong("duration_ms");
            var track = new Track(page, t.optString("id"), text(t, "title"), text(t, "creator"),
                    text(t, "artwork"), duration != null && duration > 0 ? duration : null, t.optString("policy"));
            return new Resolved(track, url, s.optString("format"), expires, now);
        } catch (JSONException invalid) {
            throw new StreamException("INVALID_RESOLVER_RESPONSE");
        }
    }

    private static String text(JSONObject value, String key) {
        String text = value.isNull(key) ? null : value.optString(key, null);
        return text == null || text.isEmpty() ? null : text;
    }

    /** Debug-only controlled test: corrupt the cached locator signature to reproduce a CDN 403 / expiry. */
    public boolean corruptCachedSignatureForTest(String permalink) {
        if (!BuildConfig.DEBUG) return false;
        synchronized (cache) {
            Resolved value = cache.get(permalink);
            if (value == null || !value.url.contains("Signature=")) return false;
            cache.put(permalink, new Resolved(value.track, value.url.replace("Signature=", "Signature=TASK15x"),
                    value.format, value.expiresAtMs, value.resolvedAtMs));
            return true;
        }
    }

    public boolean cachedForTest(String permalink) {
        synchronized (cache) { return cache.containsKey(permalink); }
    }

    public void invalidate(String permalink) {
        synchronized (cache) { cache.remove(permalink); }
    }

    /**
     * TASK 18B: start the embedded runtime and learn the public client id once per process, on the resolver worker,
     * after the user has SoundCloud results on screen. No track is resolved and nothing is played; a failure (e.g.
     * offline) only allows a later retry. Never called from Login, startup or a paused queue restore.
     */
    public void prewarm() {
        if (!available() || !warming.compareAndSet(false, true)) return;
        worker.execute(() -> {
            try {
                String body = transport.call("{\"warm\":true}");
                if (!"WARM".equals(new JSONObject(body).optString("status"))) warming.set(false);
            } catch (Exception failed) {
                warming.set(false);
            }
        });
    }

    /** Cancellable async resolve for UI. Callbacks run on main only if not cancelled (stale guard). */
    public Runnable preflight(String permalink, Consumer<Resolved> success, Consumer<String> failure) {
        var cancelled = new AtomicBoolean();
        Handler handler = handler();
        Thread thread = new Thread(() -> {
            try {
                Resolved value = resolveBlocking(permalink, false);
                handler.post(() -> { if (!cancelled.get()) success.accept(value); });
            } catch (StreamException error) {
                handler.post(() -> { if (!cancelled.get()) failure.accept(error.code); });
            }
        }, "soundcloud-preflight");
        thread.setDaemon(true);
        thread.start();
        return () -> cancelled.set(true);
    }

    private synchronized Handler handler() {
        if (main == null) main = new Handler(Looper.getMainLooper());
        return main;
    }
}
