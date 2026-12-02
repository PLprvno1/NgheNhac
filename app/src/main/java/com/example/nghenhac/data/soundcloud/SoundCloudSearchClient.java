package com.example.nghenhac.data.soundcloud;

import android.os.CancellationSignal;
import android.os.SystemClock;
import android.util.Log;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.data.repository.ExpiringLru;
import com.example.nghenhac.data.repository.SearchText;
import com.example.nghenhac.playback.soundcloud.SoundCloudEmbedClient;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.LongSupplier;

public final class SoundCloudSearchClient {
    public record Result(String permalink, String title, String uploader, boolean playlist,
                         String version, String artwork) {
        Result withMetadata(Metadata metadata) {
            String name = SearchText.query(metadata.title());
            String author = SearchText.query(metadata.author());
            String byline = " by " + author;
            if (!author.isEmpty() && name.endsWith(byline)) name = name.substring(0, name.length() - byline.length());
            return new Result(permalink, name.isEmpty() ? title : name, author.isEmpty() ? uploader : author,
                    playlist, version, metadata.artwork() == null ? artwork : metadata.artwork());
        }
    }

    public record Page(List<Result> rows, String nextToken) {}
    record Metadata(String title, String author, String artwork) {}
    interface IndexLookup { JSONArray fetch(String query, CancellationSignal signal) throws Failure; }
    interface MetadataLookup { Metadata fetch(String permalink, CancellationSignal signal) throws IOException, JSONException; }

    public static final class Failure extends IOException {
        public final String code;
        Failure(String code) { super(code); this.code = code; }
    }

    private static final int PAGE_SIZE = 8;
    private static final int ENRICH_LIMIT = 2;
    private static final long SEARCH_TTL = 600_000;
    private static final long METADATA_TTL = 300_000;
    private static final long FAILED_METADATA_TTL = 45_000;

    private final IndexLookup indexLookup;
    private final MetadataLookup metadataLookup;
    private final ExpiringLru<String, List<Result>> searchCache;
    private final ExpiringLru<String, Optional<Metadata>> metadataCache;
    private final Object metadataFetchLock = new Object();

    public SoundCloudSearchClient() {
        this(new TavilySearchClient()::search, new SoundCloudEmbedClient(), SystemClock::elapsedRealtime);
    }

    private SoundCloudSearchClient(IndexLookup indexLookup, SoundCloudEmbedClient embeds, LongSupplier clock) {
        this(indexLookup, (url, signal) -> {
            var embed = embeds.load(url, signal);
            return new Metadata(embed.title(), embed.artist(), embed.thumbnail());
        }, clock);
    }

    SoundCloudSearchClient(IndexLookup indexLookup, MetadataLookup metadataLookup, LongSupplier clock) {
        this.indexLookup = indexLookup;
        this.metadataLookup = metadataLookup;
        searchCache = new ExpiringLru<>(32, clock);
        metadataCache = new ExpiringLru<>(96, clock);
    }

    public synchronized Page page(String query, String token, boolean refresh, CancellationSignal signal) throws Failure {
        signal.throwIfCanceled();
        String text = SearchText.query(query);
        if (text.length() > 160 || text.contains("://") || text.chars().anyMatch(c -> c < 32)
                || SoundCloudResultNormalizer.normalize(text).isEmpty()) throw new Failure("INVALID_QUERY");

        int offset;
        try {
            offset = token == null ? 0 : Integer.parseInt(token);
            if (offset < 0 || offset % PAGE_SIZE != 0 || offset >= TavilySearchClient.LIMIT) throw new NumberFormatException();
        } catch (NumberFormatException badToken) {
            throw new Failure("PAGE_EXPIRED");
        }
        String key = text.toLowerCase(Locale.ROOT);
        List<Result> index = refresh ? null : searchCache.get(key);
        metric("soundcloud cache " + (index != null ? "hit" : "miss"));
        if (index == null) {
            if (token != null) throw new Failure("PAGE_EXPIRED");
            var raw = indexLookup.fetch(text, signal);
            signal.throwIfCanceled();
            index = List.copyOf(SoundCloudResultNormalizer.rows(text, raw));
            if (index.isEmpty() && raw.length() != 0) throw new Failure("INVALID_RESULT");
            searchCache.put(key, index, SEARCH_TTL);
        }

        int end = Math.min(index.size(), offset + PAGE_SIZE);
        if (offset > end) throw new Failure("PAGE_EXPIRED");
        var result = new ArrayList<Result>(end - offset);
        for (Result row : index.subList(offset, end)) {
            Optional<Metadata> cached = metadataCache.get(row.permalink());
            result.add(cached == null ? row : cached.map(row::withMetadata).orElse(row));
        }
        return new Page(List.copyOf(result), end < index.size() ? Integer.toString(end) : null);
    }

    public List<Result> enrich(List<Result> page, CancellationSignal signal) {
        var rows = new ArrayList<>(page);
        for (int i = 0; i < Math.min(ENRICH_LIMIT, rows.size()) && !signal.isCanceled(); i++) {
            Result row = rows.get(i);
            Optional<Metadata> cached = metadataCache.get(row.permalink());
            if (cached == null) {
                cached = loadMetadata(row.permalink(), signal);
            }
            if (cached != null && cached.isPresent()) rows.set(i, row.withMetadata(cached.get()));
        }
        return List.copyOf(rows);
    }

    private Optional<Metadata> loadMetadata(String permalink, CancellationSignal signal) {
        synchronized (metadataFetchLock) {
            Optional<Metadata> cached = metadataCache.get(permalink);
            if (cached != null || signal.isCanceled()) return cached;
            try {
                metric("oembed request");
                cached = Optional.of(metadataLookup.fetch(permalink, signal));
            } catch (IOException | JSONException error) {
                cached = Optional.empty();
            }
            if (!signal.isCanceled()) {
                metadataCache.put(permalink, cached, cached.isPresent() ? METADATA_TTL : FAILED_METADATA_TTL);
            }
            return cached;
        }
    }

    private static void metric(String message) {
        if (BuildConfig.DEBUG) Log.d("SearchPerf", message);
    }
}
