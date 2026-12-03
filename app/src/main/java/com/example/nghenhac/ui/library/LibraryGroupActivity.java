package com.example.nghenhac.ui.library;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivityPlaylistDetailBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.player.NativeTrackMenu;

import java.util.ArrayList;
import java.util.List;

/**
 * TASK16: Artist / Album / Folder detail for device music. Reuses the playlist detail layout, the shared track row
 * and menu, the library sort, MixedQueue playback (Play all / Shuffle) and multi-select. Group membership is
 * recomputed from the live device library on every refresh, so deleted files simply drop out.
 */
public final class LibraryGroupActivity extends AppCompatActivity {
    private static final String KIND = "kind", KEY = "key", NAME = "name";
    private ActivityPlaylistDetailBinding binding;
    private LibraryViewModel library;
    private PersonalViewModel personal;
    private TrackAdapter adapter;
    private TrackSelection selection;
    private LibraryGroups.Kind kind;
    private String key;
    private List<MusicTrack> shown = List.of();

    public static void open(AppCompatActivity host, LibraryGroups.Kind kind, String key, String name) {
        host.startActivity(new Intent(host, LibraryGroupActivity.class).putExtra(KIND, kind.name())
                .putExtra(KEY, key).putExtra(NAME, name));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityPlaylistDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        kind = LibraryGroups.Kind.valueOf(getIntent().getStringExtra(KIND));
        key = getIntent().getStringExtra(KEY);
        String name = getIntent().getStringExtra(NAME);
        var app = MusicApplication.from(this);
        library = new ViewModelProvider(this).get(LibraryViewModel.class);
        personal = new ViewModelProvider(this).get(PersonalViewModel.class);
        binding.toolbar.setTitle(kind == LibraryGroups.Kind.ARTIST ? R.string.library_scope_artists
                : kind == LibraryGroups.Kind.ALBUM ? R.string.library_scope_albums : R.string.library_scope_folders);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        binding.name.setText(name);
        binding.description.setVisibility(View.GONE);
        binding.edit.setVisibility(View.GONE);
        binding.add.setText(R.string.library_select_mode);
        binding.add.setOnClickListener(v -> selection.start(null));
        binding.playAll.setOnClickListener(v -> play(false));
        binding.shufflePlay.setOnClickListener(v -> play(true));

        var menu = new NativeTrackMenu(this, binding.entries, track -> personal.playMixed(this, shown, shown.indexOf(track), false));
        adapter = new TrackAdapter(track -> personal.playMixed(this, shown, shown.indexOf(track), false), menu);
        menu.follow(adapter);
        adapter.followPlayback(this, app.playback);
        binding.entries.setLayoutManager(new LinearLayoutManager(this));
        binding.entries.setAdapter(adapter);

        var bar = getLayoutInflater().inflate(R.layout.bar_track_selection, (ViewGroup) binding.getRoot(), false);
        ((ViewGroup) binding.getRoot()).addView(bar);
        var exit = new androidx.activity.OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { selection.finish(); }
        };
        getOnBackPressedDispatcher().addCallback(this, exit);
        selection = new TrackSelection(this, bar, () -> shown, () -> { adapter.selectionChanged(); exit.setEnabled(selection.active()); });
        adapter.setSelection(selection);

        library.tracks().observe(this, rows -> render());
    }

    @Override protected void onStart() { super.onStart(); MusicApplication.from(this).playback.connect(); }
    @Override protected void onResume() { super.onResume(); library.refreshIfStale(); }
    @Override protected void onStop() { MusicApplication.from(this).playback.disconnect(); super.onStop(); }

    private void render() {
        var rows = library.tracks().getValue();
        List<MusicTrack> members = new ArrayList<>();
        if (rows != null) {
            for (var group : LibraryGroups.groups(kind, rows, library::facts))
                if (group.key().equals(key)) { members = new ArrayList<>(group.tracks()); break; }
        }
        members.sort(LibraryGroups.comparator(library.sortKey(), library.sortDescending(), library::facts));
        shown = List.copyOf(members);
        adapter.submit(shown, false);
        selection.retainVisible();
        long total = 0;
        for (MusicTrack track : shown) total += track.durationMs == null ? 0 : track.durationMs;
        binding.summary.setText(getString(R.string.library_group_summary,
                getResources().getQuantityString(R.plurals.track_count, shown.size(), shown.size()), Ui.time(this, total)));
        MusicTrack cover = null;
        for (MusicTrack track : shown) if (track.artwork != null) { cover = track; break; }
        if (cover == null && !shown.isEmpty()) cover = shown.get(0);
        Ui.cover(binding.cover, cover == null ? null : cover.artwork, cover == null ? null : cover.sourceUri);
        boolean empty = shown.isEmpty() && library.loaded();
        binding.empty.setText(R.string.library_group_missing);
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.playAll.setEnabled(!shown.isEmpty());
        binding.shufflePlay.setEnabled(!shown.isEmpty());
        binding.add.setEnabled(!shown.isEmpty());
    }

    private void play(boolean shuffle) {
        if (!shown.isEmpty()) personal.playMixed(this, shown, -1, shuffle);
    }
}
