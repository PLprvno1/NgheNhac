package com.example.nghenhac.ui.search;

import android.app.Application;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.nghenhac.R;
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
    private final SoundCloudSearchClient soundCloud = new SoundCloudSearchClient();
    private CancellationSignal active;
    private String lastQuery = "";
    private String retryToken;
    private Source source = com.example.nghenhac.BuildConfig.DEBUG?Source.SOUNDCLOUD:Source.YOUTUBE;
    private YouTubeOptions options = YouTubeOptions.DEFAULT;
    private LibraryViewModel.Sort localSort = LibraryViewModel.Sort.TITLE;
    private State retainedSoundCloud = initial();
    private String retainedSoundCloudQuery = "";

    public SearchViewModel(@NonNull Application application) {
        super(application);
        app = (MusicApplication) application;
        history.setValue(app.searchHistory.terms());
    }

    Source source() { return source; }
    YouTubeOptions options() { return options; }
    LibraryViewModel.Sort localSort() { return localSort; }
    String lastQuery() { return lastQuery; }
    LiveData<State> state() { return state; }
    LiveData<List<String>> history() { return history; }

    void source(Source selection) {
        if (source == selection) return;
        if (source == Source.SOUNDCLOUD && !state.getValue().loading()) {
            retainedSoundCloud = state.getValue();
            retainedSoundCloudQuery = lastQuery;
        }
        source = selection;
        if (source == Source.SOUNDCLOUD) {
            cancel();
            lastQuery = retainedSoundCloudQuery;
            retryToken = null;
            state.setValue(retainedSoundCloud);
        } else {
            clear();
        }
    }

    void editSoundCloudQuery(String text) {
        if (!lastQuery.isEmpty() && !text.trim().equals(lastQuery)) clear();
    }

    void options(YouTubeOptions selection) {
        if (options.equals(selection)) return;
        options = selection;
        clear();
    }

    void localSort(LibraryViewModel.Sort selection) {
        localSort = selection;
        State old = state.getValue();
        if (source == Source.LOCAL && old.searched() && !old.loading()) {
            state.setValue(new State(sorted(old.tracks(), selection), old.collections(), false,
                    true, false, old.retry(), old.error(), null));
        }
    }

    public void clearYouTube() {
        if (source == Source.YOUTUBE) clear();
    }

    void clear() {
        cancel();
        lastQuery = "";
        retryToken = null;
        state.setValue(initial());
    }

    private void cancel() {
        if (active == null) return;
        CancellationSignal old = active;
        active = null;
        old.cancel();
    }

    void search(String query, boolean remember) {
        String text = query.trim();
        if (remember && !text.isEmpty()) {
            app.searchHistory.remember(text);
            history.setValue(app.searchHistory.terms());
        }
        State previous = state.getValue();
        if (text.equals(lastQuery) && previous.loading()) return;
        request(text, null);
    }

    void removeHistory(String term) {
        app.searchHistory.remove(term);
        history.setValue(app.searchHistory.terms());
    }

    void clearHistory() {
        app.searchHistory.clear();
        history.setValue(app.searchHistory.terms());
    }

    void retry() { request(lastQuery, retryToken); }

    void loadMore() {
        State current = state.getValue();
        if (!current.loading() && current.error() == null && current.nextToken() != null) {
            request(lastQuery, current.nextToken());
        }
    }

    private void request(String query, String token) {
        cancel();
        lastQuery = query;
        retryToken = token;
        State previous = token == null ? initial() : state.getValue();
        Source selected = source;
        YouTubeOptions filters = options;
        if (query.isEmpty() && selected != Source.LOCAL) {
            fail(previous, getApplication().getString(R.string.empty_query), false);
            return;
        }

        state.setValue(new State(previous.tracks(), previous.collections(), true, previous.searched(),
                previous.partial(), false, null, previous.nextToken()));
        CancellationSignal signal = new CancellationSignal();
        active = signal;
        if (selected == Source.SOUNDCLOUD) {
            worker.execute(() -> searchSoundCloud(query, signal));
            return;
        }
        worker.execute(() -> {
            try {
                if (selected == Source.YOUTUBE) YouTubeFailure.checkAccess(app);
                State result = fetch(selected, filters, query, token, signal, previous);
                main.post(() -> {
                    if (active != signal) return;
                    active = null;
                    if (selected == Source.LOCAL) {
                        state.setValue(new State(sorted(result.tracks(), localSort), result.collections(), false,
                                true, false, false, null, null));
                    } else {
                        state.setValue(result);
                    }
                });
            } catch (IOException | JSONException | SecurityException error) {
                main.post(() -> {
                    if (active != signal) return;
                    active = null;
                    if (selected == Source.LOCAL || selected == Source.FIXTURE) {
                        fail(previous, app.getString(selected == Source.LOCAL
                                ? R.string.library_unavailable : R.string.invalid_data), true);
                    } else {
                        YouTubeFailure failure = YouTubeFailure.from(app, error);
                        fail(previous, failure.message(), failure.retry());
                    }
                });
            }
        });
    }

    private void searchSoundCloud(String query, CancellationSignal signal) {
        try {
            var result = soundCloud.search(query, signal);
            main.post(() -> {
                if (active == signal) state.setValue(soundCloudResults(result));
            });
            var enriched = soundCloud.enrich(query, result, signal);
            main.post(() -> {
                if (active != signal) return;
                active = null;
                if (!result.equals(enriched)) state.setValue(soundCloudResults(enriched));
            });
        } catch (SoundCloudSearchClient.Failure error) {
            main.post(() -> {
                if (active != signal) return;
                active = null;
                int message = switch (error.code) {
                    case "API_KEY_MISSING" -> R.string.sc_search_missing_key;
                    case "API_KEY_INVALID" -> R.string.sc_search_invalid_key;
                    case "QUOTA_EXCEEDED" -> R.string.sc_search_quota;
                    case "RATE_LIMITED" -> R.string.sc_search_rate_limit;
                    case "FREE_PLAN_REQUIRED" -> R.string.sc_search_free_plan;
                    case "TIMEOUT" -> R.string.sc_search_timeout;
                    case "NETWORK_ERROR" -> R.string.sc_search_network;
                    case "INVALID_RESULT" -> R.string.sc_search_invalid_result;
                    case "INVALID_QUERY" -> R.string.sc_search_invalid_query;
                    default -> R.string.sc_search_network;
                };
                boolean retry = message != R.string.sc_search_quota && message != R.string.sc_search_invalid_query
                        && message != R.string.sc_search_free_plan;
                fail(initial(), app.getString(message), retry);
            });
        }
    }

    private static State soundCloudResults(List<SoundCloudSearchClient.Result> rows) {
        return new State(List.of(), List.of(), false, true, false, false, null, null, rows);
    }

    private State fetch(Source selected, YouTubeOptions filters, String query, String token,
                        CancellationSignal signal, State previous) throws IOException, JSONException {
        if (selected == Source.YOUTUBE && filters.kind() != YouTubeOptions.Kind.VIDEO) {
            var page = app.youtube.collections(query, token, filters, signal);
            var rows = new LinkedHashMap<String, YouTubeCollection>();
            for (var row : previous.collections()) rows.put(row.id(), row);
            for (var row : page.items()) rows.putIfAbsent(row.id(), row);
            return new State(java.util.Collections.emptyList(), new ArrayList<>(rows.values()), false, true, false, false, null,
                    Objects.equals(token, page.nextToken()) ? null : page.nextToken());
        }
        var page = app.repository.search(new SearchRequest(selected == Source.LOCAL ? MusicSource.LOCAL
                : MusicSource.YOUTUBE, query, token, selected == Source.FIXTURE, filters), signal);
        var rows = new LinkedHashMap<TrackKey, MusicTrack>();
        for (var row : previous.tracks()) rows.put(row.key, row);
        for (var row : page.tracks) rows.putIfAbsent(row.key, row);
        return new State(new ArrayList<>(rows.values()), java.util.Collections.emptyList(), false, true,
                previous.partial() || page.partialMetadata, false, null,
                Objects.equals(token, page.nextToken) ? null : page.nextToken);
    }

    private static List<MusicTrack> sorted(List<MusicTrack> rows, LibraryViewModel.Sort by) {
        Comparator<MusicTrack> title = Comparator.comparing(row -> Objects.toString(row.title, ""),
                String.CASE_INSENSITIVE_ORDER);
        Comparator<MusicTrack> order = title;
        if (by == LibraryViewModel.Sort.ARTIST) {
            order = Comparator.comparing(row -> Objects.toString(row.artistOrChannel, ""),
                    String.CASE_INSENSITIVE_ORDER);
        } else if (by == LibraryViewModel.Sort.DURATION) {
            order = Comparator.comparing(row -> row.durationMs, Comparator.nullsLast(Long::compareTo));
        }
        List<MusicTrack> sorted = new ArrayList<>(rows);
        sorted.sort(order.thenComparing(title));
        return sorted;
    }

    private void fail(State previous, String message, boolean retry) {
        state.setValue(new State(previous.tracks(), previous.collections(), false, previous.searched(),
                previous.partial(), retry, message, previous.nextToken()));
    }

    private static State initial() {
        return new State(java.util.Collections.emptyList(), java.util.Collections.emptyList(), false, false, false, false, null, null);
    }

    @Override protected void onCleared() {
        cancel();
        worker.shutdownNow();
    }
}
