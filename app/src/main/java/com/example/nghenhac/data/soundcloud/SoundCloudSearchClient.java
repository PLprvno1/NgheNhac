package com.example.nghenhac.data.soundcloud;

import android.os.CancellationSignal;

import com.example.nghenhac.playback.soundcloud.SoundCloudEmbedClient;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

import android.os.SystemClock;
import android.util.Log;

public final class SoundCloudSearchClient {
    public record Result(String permalink, String title, String uploader, boolean playlist,
                         String version, String artwork) {
        Result withEmbed(SoundCloudEmbedClient.Embed embed) {
            String name = embed.title().trim();
            String author = embed.artist().trim();
            String byline = " by " + author;
            if (!author.isEmpty() && name.endsWith(byline)) name = name.substring(0, name.length() - byline.length());
            return new Result(permalink, name.isEmpty() ? title : name, author.isEmpty() ? uploader : author,
                    playlist, version, embed.thumbnail());
        }
    }

    public static final class Failure extends IOException {
        public final String code;
        Failure(String code) { super(code); this.code = code; }
    }

    private static final long CACHE_TTL_MS = 600_000;
    private static final int CACHE_LIMIT = 48;
    private record Cached(long expiresAt, List<Result> rows) {}

    private final SoundCloudEmbedClient embeds = new SoundCloudEmbedClient();
    private final TavilySearchClient tavily = new TavilySearchClient();
    private final LinkedHashMap<String, Cached> cache = new LinkedHashMap<>(16, 0.75f, true);

    public synchronized List<Result> search(String query, CancellationSignal signal) throws Failure {
        if (signal.isCanceled()) return Collections.emptyList();
        if (query.length() > 160 || query.contains("://") || query.chars().anyMatch(c -> c < 32)
                || SoundCloudResultNormalizer.normalize(query).isEmpty()) throw new Failure("INVALID_QUERY");
        String text = query.trim().replaceAll("\\s+", " ");
        String key = cacheKey(text);
        Cached cached = cache.get(key);
        if (cached != null && cached.expiresAt() > SystemClock.elapsedRealtime()) {
            Log.i("TavilySearch", "memory cache hit");
            return cached.rows();
        }
        var raw = tavily.search(text, signal);
        var rows = SoundCloudResultNormalizer.rows(text, raw);
        if (signal.isCanceled()) return Collections.emptyList();
        if (rows.isEmpty() && raw.length() != 0) throw new Failure("INVALID_RESULT");
        var result = Collections.unmodifiableList(rows);
        cache.put(key, new Cached(SystemClock.elapsedRealtime() + CACHE_TTL_MS, result));
        if (cache.size() > CACHE_LIMIT) cache.remove(cache.keySet().iterator().next());
        return result;
    }

    private static String cacheKey(String query) {
        return query.toLowerCase(Locale.ROOT);
    }

    public List<Result> enrich(String query, List<Result> results, CancellationSignal signal) {
        var rows = new ArrayList<>(results);
        for (int i = 0; i < Math.min(3, rows.size()) && !signal.isCanceled(); i++) {
            var row = rows.get(i);
            if (row.artwork() != null) continue;
            try {
                rows.set(i, row.withEmbed(embeds.load(row.permalink())));
            } catch (IOException | JSONException ignored) {
                // Retain the indexed metadata and placeholder on enrichment failure.
            }
        }
        synchronized (this) {
            String key = cacheKey(query.trim().replaceAll("\\s+", " "));
            var existing = cache.get(key);
            if (!signal.isCanceled() && existing != null && existing.rows() == results) {
                cache.put(key, new Cached(existing.expiresAt(), Collections.unmodifiableList(rows)));
            }
        }
        return rows;
    }
}
