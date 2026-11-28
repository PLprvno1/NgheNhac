package com.example.nghenhac.ui.discovery;

import android.app.Application;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.youtube.YouTubeApiError;
import com.example.nghenhac.data.youtube.YouTubeCollection;
import com.example.nghenhac.data.youtube.YouTubeFailure;
import com.example.nghenhac.data.youtube.YouTubeOptions;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.SearchPage;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class OnlineCollectionViewModel extends AndroidViewModel {
    static final class State {
        final YouTubeCollection details;
        final List<MusicTrack> videos;
        final String nextToken;
        final boolean loading;
        final YouTubeFailure failure;

        State(YouTubeCollection details, List<MusicTrack> videos, String nextToken, boolean loading,
              YouTubeFailure failure) {
            this.details = details;
            this.videos = videos;
            this.nextToken = nextToken;
            this.loading = loading;
            this.failure = failure;
        }
    }

    private final MusicApplication app;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private YouTubeCollection summary;
    private CancellationSignal active;
    private String failedToken;
    private boolean useChannelSearch;

    public OnlineCollectionViewModel(@NonNull Application application) {
        super(application);
        app = (MusicApplication) application;
    }

    LiveData<State> state() { return state; }

    void start(YouTubeCollection selection) {
        if (summary != null) return;
        summary = selection;
        request(null);
    }

    void loadMore() {
        State current = state.getValue();
        if (active == null && current.failure == null && current.nextToken != null) request(current.nextToken);
    }

    void retry() {
        if (active == null) request(failedToken);
    }

    private void request(String token) {
        State previous = state.getValue();
        YouTubeCollection known = previous == null ? null : previous.details;
        List<MusicTrack> videos = token == null ? Collections.emptyList() : previous.videos;
        boolean searchPreviously = useChannelSearch;
        failedToken = token;
        state.setValue(new State(known, videos, token, true, null));
        CancellationSignal signal = new CancellationSignal();
        active = signal;
        worker.execute(() -> {
            YouTubeCollection detail = known;
            State result;
            boolean searchChannel = searchPreviously;
            try {
                YouTubeFailure.checkAccess(app);
                if (detail == null) detail = app.youtube.collection(summary.id(), summary.kind(), signal);
                boolean channel = detail.kind() == YouTubeOptions.Kind.CHANNEL;
                String list = channel ? detail.uploadsId() : detail.id();
                if (channel && list == null) searchChannel = true;
                SearchPage page = null;
                if (!searchChannel) {
                    try {
                        page = app.youtube.playlistVideos(list, token, signal);
                    } catch (YouTubeApiError error) {
                        if (!channel || token != null || !uploadsUnavailable(error)) throw error;
                        // Some channels expose an uploads ID that is inaccessible with a public key.
                        searchChannel = true;
                    }
                }
                if (searchChannel) page = app.youtube.channelVideos(detail.id(), token, signal);
                List<MusicTrack> items = new ArrayList<>(videos);
                items.addAll(page.tracks);
                result = new State(detail, items, Objects.equals(token, page.nextToken) ? null : page.nextToken,
                        false, null);
            } catch (IOException | JSONException | SecurityException error) {
                result = new State(detail, videos, token, false, YouTubeFailure.from(app, error));
            }
            State completed = result;
            boolean completedViaSearch = searchChannel;
            main.post(() -> {
                if (active != signal) return;
                active = null;
                useChannelSearch = completedViaSearch;
                state.setValue(completed);
            });
        });
    }

    private static boolean uploadsUnavailable(YouTubeApiError error) {
        return "playlistNotFound".equals(error.reason) || "playlistItemsNotAccessible".equals(error.reason);
    }

    @Override protected void onCleared() {
        if (active != null) {
            CancellationSignal old = active;
            active = null;
            old.cancel();
        }
        worker.shutdownNow();
    }
}
