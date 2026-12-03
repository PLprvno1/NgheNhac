package com.example.nghenhac.ui.library;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.AndroidViewModel;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;

import com.example.nghenhac.R;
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
    private int queueRequest;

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

    public void playMixed(AppCompatActivity host, List<MusicTrack> source, int selected, boolean shuffle) {
        com.example.nghenhac.ui.Ui.cancelTrackOpening(host);
        int request = ++queueRequest;
        List<MusicTrack> tracks = List.copyOf(source);
        run(() -> {
            var network = app.getSystemService(android.net.ConnectivityManager.class);
            return MixedQueue.prepare(app, tracks, selected, shuffle, network == null || network.getActiveNetwork() != null);
        }, result -> {
            if (request != queueRequest || host.isFinishing()
                    || !host.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) return;
            if (result == null) {
                PlaylistDialogs.notice(host, R.string.personal_error);
            } else if (result.widget() != null) {
                com.example.nghenhac.playback.soundcloud.SoundCloudDiscoveryActivity.openPublicLink(
                        host, result.widget().key.id, false);
            } else if (result.items().isEmpty() || result.start() < 0) {
                PlaylistDialogs.notice(host, result.offline() ? R.string.soundcloud_stream_network
                        : result.widgetOnly() ? R.string.personal_widget_only : R.string.personal_unavailable);
            } else if (app.playback.playNativeItems(result.items(), result.start(), shuffle)) {
                PlaylistDialogs.skipped(host, tracks.size() - result.items().size());
            } else {
                PlaylistDialogs.notice(host, R.string.personal_error);
            }
        });
    }

    private static final class PlayRequest {
        final List<MusicTrack> items;
        final int index;
        PlayRequest(List<MusicTrack> items, int index) { this.items = items; this.index = index; }
    }

    @Override protected void onCleared() { cleared = true; }
}
