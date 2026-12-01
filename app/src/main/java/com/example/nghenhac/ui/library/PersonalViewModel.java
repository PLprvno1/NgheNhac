package com.example.nghenhac.ui.library;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.AndroidViewModel;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicTrack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

public final class PersonalViewModel extends AndroidViewModel {
    private final MusicApplication app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean cleared;

    public PersonalViewModel(Application application) {
        super(application);
        app = (MusicApplication) application;
    }

    public <T> void run(Callable<T> work, Consumer<T> done) {
        app.libraryWorker.execute(() -> {
            T value;
            try { value = work.call(); }
            catch (Exception ignored) { value = null; }
            T result = value;
            main.post(() -> { if (!cleared) done.accept(result); });
        });
    }

    public void play(List<MusicTrack> source, int selected, boolean shuffle, Consumer<Integer> skipped) {
        run(() -> {
            var playable = new ArrayList<MusicTrack>();
            int start = -1;
            for (int i = 0; i < source.size(); i++) {
                MusicTrack track = source.get(i);
                if (!app.repository.isReadable(track)) continue;
                if (i == selected) start = playable.size();
                playable.add(track);
            }
            int index = selected < 0 ? 0 : start;
            if (shuffle && !playable.isEmpty()) index = ThreadLocalRandom.current().nextInt(playable.size());
            return new PlayRequest(playable, index);
        }, request -> {
            if (request == null || request.index < 0 || request.items.isEmpty()) {
                skipped.accept(-1);
                return;
            }
            app.playback.playCollection(request.items, request.index, shuffle);
            skipped.accept(source.size() - request.items.size());
        });
    }

    private static final class PlayRequest {
        final List<MusicTrack> items;
        final int index;
        PlayRequest(List<MusicTrack> items, int index) { this.items = items; this.index = index; }
    }

    @Override protected void onCleared() { cleared = true; }
}
