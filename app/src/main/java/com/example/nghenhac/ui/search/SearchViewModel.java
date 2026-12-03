package com.example.nghenhac.ui.search;

import android.app.Application;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.OperationCanceledException;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.nghenhac.R;
import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.data.repository.SearchText;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient;
import com.example.nghenhac.data.youtube.YouTubeCollection;
import com.example.nghenhac.data.youtube.YouTubeFailure;
import com.example.nghenhac.data.youtube.YouTubeOptions;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.SearchRequest;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.ui.library.LibraryViewModel;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SearchViewModel extends AndroidViewModel {
    public enum Source { YOUTUBE, SOUNDCLOUD, LOCAL, FIXTURE }

    public static final class State {
        private final List<MusicTrack> tracks;
        private final List<YouTubeCollection> collections;
        private final boolean loading;
        private final boolean searched;
        private final boolean partial;
        private final boolean retry;
        private final String error;
        private final String nextToken;
        private final List<SoundCloudSearchClient.Result> soundCloud;

        public State(List<MusicTrack> tracks, List<YouTubeCollection> collections, boolean loading, boolean searched, boolean partial, boolean retry, String error, String nextToken) {
            this(tracks, collections, loading, searched, partial, retry, error, nextToken, List.of());
        }

        private State(List<MusicTrack> tracks, List<YouTubeCollection> collections, boolean loading,
                      boolean searched, boolean partial, boolean retry, String error, String nextToken,
                      List<SoundCloudSearchClient.Result> soundCloud) {
            this.tracks = tracks;
            this.collections = collections;
            this.loading = loading;
            this.searched = searched;
            this.partial = partial;
            this.retry = retry;
            this.error = error;
            this.nextToken = nextToken;
            this.soundCloud = soundCloud;
        }

        public List<MusicTrack> tracks() { return tracks; }
        public List<YouTubeCollection> collections() { return collections; }
        public boolean loading() { return loading; }
        public boolean searched() { return searched; }
        public boolean partial() { return partial; }
        public boolean retry() { return retry; }
        public String error() { return error; }
        public String nextToken() { return nextToken; }
        public List<SoundCloudSearchClient.Result> soundCloud() { return soundCloud; }

        int count() { return tracks.size() + collections.size() + soundCloud.size(); }
    }

    private final MusicApplication app;
    private final ExecutorService worker = Executors.newFixedThreadPool(2);
    private final MutableLiveData<State> state = new MutableLiveData<>(initial());
    private final MutableLiveData<List<String>> history = new MutableLiveData<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> loadedTokens = new HashSet<>();
    private CancellationSignal active;
    private Runnable scheduled;
    private String lastQuery = "";
    private String retryToken;
    private boolean retryRefresh;
    private Source source = BuildConfig.DEBUG ? Source.SOUNDCLOUD : Source.YOUTUBE;
    private YouTubeOptions options = YouTubeOptions.DEFAULT;
    private LibraryViewModel.Sort localSort;

    public SearchViewModel(@NonNull Application application) {
        super(application);
        app = (MusicApplication) application;
        history.setValue(app.searchHistory.terms());
    }

    Source source() { return source; }
    YouTubeOptions options() { return options; }
    int localSortIndex() { return localSort == null ? 0 : localSort.ordinal() + 1; }
    String lastQuery() { return lastQuery; }
    LiveData<State> state() { return state; }
    LiveData<List<String>> history() { return history; }

    void source(Source selection) {
        if (source == selection) return;
        source = selection;
        clear();
    }

    void editQuery(String text) {
        State current = state.getValue();
        if ((active != null || current.searched() || current.error() != null)
                && !lastQuery.equals(SearchText.query(text))) clear();
    }

    void options(YouTubeOptions selection) {
        if (options.equals(selection)) return;
        options = selection;
        clear();
    }

    void localSort(int index) {
        localSort = index == 0 ? null : LibraryViewModel.Sort.values()[index - 1];
        State old = state.getValue();
        if (source == Source.LOCAL && (old.searched() || old.loading())) request(lastQuery, null, false, false);
    }

    public void clearYouTube() {
        if (source == Source.YOUTUBE) clear();
    }

    void clear() {
        cancel();
        lastQuery = "";
        retryToken = null;
        retryRefresh = false;
        loadedTokens.clear();
        state.setValue(initial());
    }

    private void cancel() {
        if (scheduled != null) {
            main.removeCallbacks(scheduled);
            scheduled = null;
        }
        if (active != null) {
            CancellationSignal old = active;
            active = null;
            old.cancel();
        }
    }

    void search(String query, boolean remember) {
        String text = SearchText.query(query);
        if (active != null && text.equals(lastQuery)) return;
        if (remember && !text.isEmpty()) {
            app.searchHistory.remember(text);
            history.setValue(app.searchHistory.terms());
        }
        request(text, null, false, true);
    }

    void removeHistory(String term) {
        app.searchHistory.remove(term);
        history.setValue(app.searchHistory.terms());
    }

    void clearHistory() {
        app.searchHistory.clear();
        history.setValue(app.searchHistory.terms());
    }

    void refresh() {
        if (!state.getValue().loading()) request(lastQuery, null, true, false);
    }

    void retry() {
        if (!state.getValue().loading()) request(lastQuery, retryToken, retryRefresh, false);
    }

    void loadMore() {
        State current = state.getValue();
        if (!current.loading() && current.error() == null && current.nextToken() != null
                && !loadedTokens.contains(current.nextToken())) {
            request(lastQuery, current.nextToken(), false, false);
        }
    }

    private void request(String query, String token, boolean refresh, boolean debounce) {
        cancel();
        State previous = token != null || query.equals(lastQuery) ? state.getValue() : initial();
        State base = token == null ? initial() : previous;
        if (token == null) loadedTokens.clear();
        lastQuery = query;
        retryToken = token;
        retryRefresh = refresh;
        Source selected = source;
        YouTubeOptions filters = options;
        LibraryViewModel.Sort sort = localSort;
        if (query.isEmpty() && selected != Source.LOCAL) {
            fail(initial(), app.getString(R.string.empty_query), false);
            return;
        }

        state.setValue(new State(previous.tracks(), previous.collections(), true, previous.searched(),
                previous.partial(), false, null, previous.nextToken(), previous.soundCloud()));
        CancellationSignal signal = new CancellationSignal();
        active = signal;
        scheduled = () -> {
            scheduled = null;
            worker.execute(() -> {
                long started = SystemClock.elapsedRealtime();
                try {
                    if (selected == Source.SOUNDCLOUD) {
                        searchSoundCloud(query, token, refresh, base, signal, started);
                    } else {
                        State result = fetch(selected, filters, query, token, refresh, sort, signal, base);
                        main.post(() -> complete(selected, token, signal, result, started));
                    }
                } catch (OperationCanceledException ignored) {
                    // A newer query or source handles the UI.
                } catch (IOException | JSONException | SecurityException error) {
                    main.post(() -> {
                        if (active != signal) return;
                        active = null;
                        if (error instanceof SoundCloudSearchClient.Failure failure) {
                            soundCloudFailure(previous, failure);
                        } else if (selected == Source.LOCAL || selected == Source.FIXTURE) {
                            fail(previous, app.getString(selected == Source.LOCAL
                                    ? R.string.library_unavailable : R.string.invalid_data), true);
                        } else {
                            YouTubeFailure failure = YouTubeFailure.from(app, error);
                            fail(previous, failure.message(), failure.retry());
                        }
                    });
                }
            });
        };
        boolean remote = selected == Source.YOUTUBE || selected == Source.SOUNDCLOUD;
        main.postDelayed(scheduled, debounce && remote ? 220 : 0);
    }

    private void complete(Source source, String token, CancellationSignal signal, State result, long started) {
        if (active != signal) return;
        active = null;
        publish(source, token, result, started);
    }

    private void publish(Source source, String token, State result, long started) {
        if (token != null) loadedTokens.add(token);
        if (loadedTokens.contains(result.nextToken()) || Objects.equals(token, result.nextToken())) {
            result = new State(result.tracks(), result.collections(), false, result.searched(),
                    result.partial(), false, null, null, result.soundCloud());
        }
        state.setValue(result);
        if (BuildConfig.DEBUG) Log.d("SearchPerf", source.name().toLowerCase(java.util.Locale.ROOT)
                + " result elapsedMs=" + (SystemClock.elapsedRealtime() - started) + " rows=" + result.count()
                + " phase=" + (token == null ? "first" : "more"));
    }

    private void soundCloudFailure(State previous, SoundCloudSearchClient.Failure error) {
        int message = switch (error.code) {
            case "API_KEY_MISSING" -> R.string.sc_search_missing_key;
            case "API_KEY_INVALID" -> R.string.sc_search_invalid_key;
            case "QUOTA_EXCEEDED" -> R.string.sc_search_quota;
            case "RATE_LIMITED" -> R.string.sc_search_rate_limit;
            case "FREE_PLAN_REQUIRED" -> R.string.sc_search_free_plan;
            case "TIMEOUT" -> R.string.sc_search_timeout;
            case "INVALID_RESULT" -> R.string.sc_search_invalid_result;
            case "INVALID_QUERY" -> R.string.sc_search_invalid_query;
            case "PAGE_EXPIRED" -> R.string.search_page_expired;
            default -> R.string.sc_search_network;
        };
        boolean retry = message == R.string.sc_search_timeout || message == R.string.sc_search_network
                || message == R.string.sc_search_invalid_result;
        fail(previous, app.getString(message), retry);
    }

    private void searchSoundCloud(String query, String token, boolean refresh, State base,
                                  CancellationSignal signal, long started) throws SoundCloudSearchClient.Failure {
        var client = app.soundCloudSearch;
        var page = client.page(query, token, refresh, signal);
        // TASK 18B: results are on screen, so a tap is likely; warm the stream resolver meanwhile (no playback).
        if (!page.rows().isEmpty()) com.example.nghenhac.playback.soundcloud.SoundCloudStream.get(app).prewarm();
        State result = soundCloudResults(base, page.rows(), page.nextToken());
        main.post(() -> {
            if (active == signal) publish(Source.SOUNDCLOUD, token, result, started);
        });
        var enriched = client.enrich(page.rows(), signal);
        main.post(() -> {
            if (active != signal) return;
            active = null;
            if (!page.rows().equals(enriched)) {
                state.setValue(soundCloudResults(base, enriched, state.getValue().nextToken()));
            }
        });
    }

    private static State soundCloudResults(State base, List<SoundCloudSearchClient.Result> rows, String nextToken) {
        var unique = new LinkedHashMap<String, SoundCloudSearchClient.Result>();
        for (var row : base.soundCloud()) unique.put(row.permalink(), row);
        for (var row : rows) unique.putIfAbsent(row.permalink(), row);
        return new State(List.of(), List.of(), false, true, false, false, null, nextToken,
                List.copyOf(unique.values()));
    }

    private State fetch(Source selected, YouTubeOptions filters, String query, String token, boolean refresh,
                        LibraryViewModel.Sort sort, CancellationSignal signal, State previous)
            throws IOException, JSONException {
        if (selected == Source.YOUTUBE && filters.kind() != YouTubeOptions.Kind.VIDEO) {
            var page = app.youtube.collections(query, token, filters, signal, refresh);
            var rows = new LinkedHashMap<String, YouTubeCollection>();
            for (var row : previous.collections()) rows.put(row.id(), row);
            for (var row : page.items()) rows.putIfAbsent(row.id(), row);
            return new State(List.of(), List.copyOf(rows.values()), false, true, false, false, null, page.nextToken());
        }
        var page = app.repository.search(new SearchRequest(selected == Source.LOCAL ? MusicSource.LOCAL
                : MusicSource.YOUTUBE, query, token, selected == Source.FIXTURE, filters, refresh), signal);
        var rows = new LinkedHashMap<TrackKey, MusicTrack>();
        for (var row : previous.tracks()) rows.put(row.key, row);
        for (var row : page.tracks) rows.putIfAbsent(row.key, row);
        List<MusicTrack> result = new ArrayList<>(rows.values());
        if (selected == Source.LOCAL && (sort != null || query.isEmpty())) {
            sort(result, sort == null ? LibraryViewModel.Sort.TITLE : sort);
        }
        return new State(result, List.of(), false, true,
                previous.partial() || page.partialMetadata, false, null, page.nextToken);
    }

    private static void sort(List<MusicTrack> rows, LibraryViewModel.Sort by) {
        Comparator<MusicTrack> title = Comparator.comparing(row -> SearchText.local(row.title));
        Comparator<MusicTrack> order = switch (by) {
            case TITLE -> title;
            case ARTIST -> Comparator.comparing(row -> SearchText.local(row.artistOrChannel));
            case DURATION -> Comparator.comparing(row -> row.durationMs, Comparator.nullsLast(Long::compareTo));
        };
        rows.sort(order.thenComparing(title));
    }

    private void fail(State previous, String message, boolean retry) {
        state.setValue(new State(previous.tracks(), previous.collections(), false, previous.searched(),
                previous.partial(), retry, message, previous.nextToken(), previous.soundCloud()));
    }

    private static State initial() {
        return new State(List.of(), List.of(), false, false, false, false, null, null);
    }

    @Override protected void onCleared() {
        cancel();
        worker.shutdownNow();
    }
}
