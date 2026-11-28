package com.example.nghenhac.ui.home;

import android.app.Application;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.youtube.YouTubeFailure;
import com.example.nghenhac.domain.model.MusicTrack;

import org.json.JSONException;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class HomeViewModel extends AndroidViewModel {
    static final class State {
        final List<MusicTrack> videos;
        final boolean requested, loading;
        final YouTubeFailure failure;

        State(List<MusicTrack> videos, boolean requested, boolean loading, YouTubeFailure failure) {
            this.videos = videos;
            this.requested = requested;
            this.loading = loading;
            this.failure = failure;
        }
    }

    private final MusicApplication app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final MutableLiveData<State> state = new MutableLiveData<>(empty());
    private CancellationSignal active;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        app = (MusicApplication) application;
    }

    LiveData<State> state() { return state; }

    void load(boolean retry) {
        if (active != null || (!retry && state.getValue().requested)) return;
        CancellationSignal signal = new CancellationSignal();
        active = signal;
        state.setValue(new State(Collections.emptyList(), true, true, null));
        worker.execute(() -> {
            State result;
            try {
                YouTubeFailure.checkAccess(app);
                result = new State(app.youtube.featured(signal).tracks, true, false, null);
            } catch (IOException | JSONException | SecurityException error) {
                result = new State(Collections.emptyList(), true, false, YouTubeFailure.from(app, error));
            }
            State completed = result;
            main.post(() -> {
                if (active != signal) return;
                active = null;
                state.setValue(completed);
            });
        });
    }

    public void clear() {
        if (active != null) {
            CancellationSignal old = active;
            active = null;
            old.cancel();
        }
        if (state.getValue().requested) state.setValue(empty());
    }

    private static State empty() { return new State(Collections.emptyList(), false, false, null); }

    @Override protected void onCleared() {
        clear();
        worker.shutdownNow();
    }
}
