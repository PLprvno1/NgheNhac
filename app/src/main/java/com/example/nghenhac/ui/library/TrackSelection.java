package com.example.nghenhac.ui.library;

import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicTrack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * TASK16: multi-select over the visible device tracks. Selection is by TrackKey (never by title), keeps the visible
 * order for playback/queue/playlist, and is dropped for tracks that disappear from the list (deleted files).
 * Batch writes reuse the existing transactional repository/DAO paths.
 */
public final class TrackSelection {
    public interface Listener { void changed(); }

    private final AppCompatActivity host;
    private final View bar;
    private final TextView count;
    private final Supplier<List<MusicTrack>> visible;
    private final Set<String> keys = new LinkedHashSet<>();
    private final Listener listener;
    private boolean active;

    public TrackSelection(AppCompatActivity host, View bar, Supplier<List<MusicTrack>> visible, Listener listener) {
        this.host = host;
        this.bar = bar;
        this.visible = visible;
        this.listener = listener;
        count = bar.findViewById(R.id.selection_count);
        bar.findViewById(R.id.selection_all).setOnClickListener(v -> selectAll());
        bar.findViewById(R.id.selection_clear).setOnClickListener(v -> finish());
        bar.findViewById(R.id.selection_play).setOnClickListener(v -> play());
        bar.findViewById(R.id.selection_queue).setOnClickListener(v -> enqueue());
        bar.findViewById(R.id.selection_favorite).setOnClickListener(v -> favorite());
        bar.findViewById(R.id.selection_playlist).setOnClickListener(v -> {
            var tracks = selected();
            if (!tracks.isEmpty()) PlaylistDialogs.add(host, tracks);
        });
    }

    public boolean active() { return active; }
    public boolean contains(MusicTrack track) { return keys.contains(track.key.storageKey()); }
    public int size() { return keys.size(); }

    public void start(MusicTrack first) {
        active = true;
        if (first != null) keys.add(first.key.storageKey());
        publish();
    }

    public void toggle(MusicTrack track) {
        String key = track.key.storageKey();
        if (!keys.remove(key)) keys.add(key);
        if (keys.isEmpty()) { finish(); return; }
        publish();
    }

    public void selectAll() {
        for (MusicTrack track : visible.get()) keys.add(track.key.storageKey());
        active = true;
        publish();
    }

    public void finish() {
        active = false;
        keys.clear();
        publish();
    }

    /** Called when the visible list changes: drop keys of tracks no longer shown (deleted/filtered out). */
    public void retainVisible() {
        if (!active) return;
        var shown = new LinkedHashSet<String>();
        for (MusicTrack track : visible.get()) shown.add(track.key.storageKey());
        if (keys.retainAll(shown)) publish();
    }

    /** Selected tracks in the visible order. */
    public List<MusicTrack> selected() {
        var out = new ArrayList<MusicTrack>();
        for (MusicTrack track : visible.get()) if (keys.contains(track.key.storageKey())) out.add(track);
        return out;
    }

    private void publish() {
        bar.setVisibility(active ? View.VISIBLE : View.GONE);
        count.setText(host.getResources().getQuantityString(R.plurals.library_selected_count, keys.size(), keys.size()));
        boolean any = !keys.isEmpty();
        for (int id : new int[]{R.id.selection_play, R.id.selection_queue, R.id.selection_favorite, R.id.selection_playlist})
            bar.findViewById(id).setEnabled(any);
        listener.changed();
    }

    private void play() {
        var tracks = selected();
        if (tracks.isEmpty()) return;
        new ViewModelProvider(host).get(PersonalViewModel.class).playMixed(host, tracks, -1, false);
        finish();
    }

    /** Appends in visible order; each command waits for the previous one so the order is kept. */
    private void enqueue() {
        var tracks = selected();
        if (tracks.isEmpty()) return;
        var playback = MusicApplication.from(host).playback;
        int[] added = {0};
        Runnable[] next = new Runnable[1];
        int[] index = {0};
        next[0] = () -> {
            if (index[0] >= tracks.size()) {
                if (host.isFinishing() || host.isDestroyed()) return;
                Toast.makeText(host, added[0] > 0 ? host.getResources().getQuantityString(R.plurals.library_queue_added, added[0], added[0])
                        : host.getString(R.string.library_queue_failed), Toast.LENGTH_SHORT).show();
                return;
            }
            playback.enqueue(tracks.get(index[0]++), false, ok -> {
                if (Boolean.TRUE.equals(ok)) added[0]++;
                next[0].run();
            });
        };
        next[0].run();
        finish();
    }

    private void favorite() {
        var tracks = selected();
        if (tracks.isEmpty()) return;
        var app = MusicApplication.from(host);
        new ViewModelProvider(host).get(PersonalViewModel.class).run(() -> {
            app.repository.setFavorites(tracks, true);
            return tracks.size();
        }, done -> {
            if (host.isFinishing() || host.isDestroyed()) return;
            if (done == null) PlaylistDialogs.notice(host, R.string.personal_error);
            else Toast.makeText(host, host.getResources().getQuantityString(R.plurals.library_favorites_added, done, done), Toast.LENGTH_SHORT).show();
        });
        finish();
    }
}
