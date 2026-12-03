package com.example.nghenhac.ui.library;

import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.LibraryRows;
import com.example.nghenhac.data.repository.TrackRows;
import com.example.nghenhac.databinding.ActivityPlaylistDetailBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class PlaylistDetailActivity extends AppCompatActivity {
    static final String ID = "playlistId";
    private long id;
    private ActivityPlaylistDetailBinding binding;
    private MusicApplication app;
    private PersonalViewModel model;
    private LibraryRows.PlaylistDetail detail;
    private List<LibraryRows.PlaylistEntry> entries = List.of();
    private PersonalRows rows;
    private List<String> dragStart;
    private boolean savingOrder;
    private int sort;
    private String playingKey;
    private Set<String> unavailable = Set.of();
    private Set<String> favorites = Set.of();

    private final androidx.activity.result.ActivityResultLauncher<String[]> artwork = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::importCover);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getLongExtra(ID, -1);
        if (id < 0) { finish(); return; }
        EdgeToEdge.enable(this);
        binding = ActivityPlaylistDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        if (getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            var params = binding.cover.getLayoutParams();
            params.height = params.width = Math.round(64 * getResources().getDisplayMetrics().density);
            binding.cover.setLayoutParams(params);
            binding.name.setMaxLines(1);
            binding.description.setMaxLines(1);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        app = MusicApplication.from(this);
        model = new ViewModelProvider(this).get(PersonalViewModel.class);
        sort = getPreferences(MODE_PRIVATE).getInt("order", R.string.personal_sort_manual);
        rows = new PersonalRows(row -> play(row.id, false), this::entryMenu);
        binding.entries.setLayoutManager(new LinearLayoutManager(this));
        binding.entries.setAdapter(rows);
        binding.entries.setItemAnimator(null);
        attachDrag();
        binding.playAll.setOnClickListener(v -> play(null, false));
        binding.shufflePlay.setOnClickListener(v -> play(null, true));
        binding.add.setOnClickListener(v -> chooseTracks());
        binding.edit.setOnClickListener(v -> edit());
        binding.cover.setOnClickListener(v -> artwork.launch(new String[]{"image/*"}));
        app.personal.playlist(id).observe(this, item -> {
            if (item == null) { finish(); return; }
            detail = item;
            entries = new ArrayList<>(item.entries);
            entries.sort(Comparator.comparingInt(e -> e.entry.position));
            refreshAvailability();
            render();
        });
        app.playback.state().observe(this, value -> {
            var key = value.playing ? QueueMedia.identity(value.item) : null;
            String next = key == null ? null : key.storageKey();
            if (!java.util.Objects.equals(playingKey, next)) {
                playingKey = next;
                render();
            }
        });
        app.playback.notices().observe(this, message -> {
            if (message == null) return;
            PlaylistDialogs.notice(this, message);
            app.playback.notice(null);
        });
        app.repository.favorites().observe(this, saved -> {
            favorites = saved.stream().map(track -> track.key.storageKey()).collect(Collectors.toSet());
            render();
        });
        menu();
        render();
    }

    private void menu() {
        Menu menu = binding.toolbar.getMenu();
        menu.clear();
        menu.add(R.string.personal_edit).setOnMenuItemClickListener(item -> { edit(); return true; });
        menu.add(R.string.personal_choose_cover).setOnMenuItemClickListener(item -> {
            artwork.launch(new String[]{"image/*"}); return true;
        });
        if (detail != null && detail.playlist.coverRevision != null)
            menu.add(R.string.personal_remove_cover).setOnMenuItemClickListener(item -> {
                model.run(() -> app.personal.setCover(id, null), this::check); return true;
            });
        var order = menu.addSubMenu(R.string.personal_sort);
        addSort(order, R.string.personal_sort_manual);
        addSort(order, R.string.personal_sort_title);
        addSort(order, R.string.personal_sort_artist);
        if (entries.stream().anyMatch(entry -> entry.entry.addedAt != null)) {
            addSort(order, R.string.personal_sort_new);
            addSort(order, R.string.personal_sort_old);
        }
        menu.add(R.string.personal_delete).setOnMenuItemClickListener(item -> {
            new MaterialAlertDialogBuilder(this).setMessage(R.string.personal_delete_confirm)
                    .setNegativeButton(R.string.cancel_action, null)
                    .setPositiveButton(R.string.personal_delete, (d, which) ->
                            model.run(() -> app.personal.delete(id), saved -> { if (Boolean.TRUE.equals(saved)) finish(); else check(saved); }))
                    .show();
            return true;
        });
    }

    private void addSort(Menu order, int option) {
        order.add(1, option, Menu.NONE, option).setCheckable(true).setChecked(sort == option)
                .setOnMenuItemClickListener(item -> {
                    sort = option;
                    getPreferences(MODE_PRIVATE).edit().putInt("order", sort).apply();
                    render(); return true;
                });
        order.setGroupCheckable(1, true, true);
    }

    private List<LibraryRows.PlaylistEntry> displayed() {
        var list = new ArrayList<>(entries);
        if (sort == R.string.personal_sort_title || sort == R.string.personal_sort_artist) {
            list.sort(Comparator.comparing(e -> LibraryText.normalize(
                    sort == R.string.personal_sort_title ? e.track.title : e.track.artist)));
        } else if (sort == R.string.personal_sort_new || sort == R.string.personal_sort_old) {
            Comparator<Long> date = Comparator.naturalOrder();
            if (sort == R.string.personal_sort_new) date = date.reversed();
            Comparator<Long> knownFirst = Comparator.nullsLast(date);
            list.sort(Comparator.comparing(e -> e.entry.addedAt, knownFirst));
        }
        return list;
    }

    private void render() {
        if (detail == null || dragStart != null || savingOrder) return;
        var playlist = detail.playlist;
        binding.name.setText(playlist.name);
        binding.description.setText(playlist.description);
        binding.description.setVisibility(playlist.description == null ? View.GONE : View.VISIBLE);
        PlaylistArtwork.bind(binding.cover, playlist);
        String count = getResources().getQuantityString(R.plurals.track_count, entries.size(), entries.size());
        if (!entries.isEmpty() && entries.stream().allMatch(e -> e.track.durationMs != null && e.track.durationMs > 0)) {
            long duration = entries.stream().mapToLong(e -> e.track.durationMs).sum();
            count = getString(R.string.personal_duration, count, Ui.time(this, duration));
        }
        binding.summary.setText(count);
        binding.empty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        binding.playAll.setEnabled(!entries.isEmpty());
        binding.shufflePlay.setEnabled(!entries.isEmpty());
        var list = new ArrayList<PersonalRows.Row>();
        long sameKey = entries.stream().filter(e -> e.entry.trackKey.equals(playingKey)).count();
        for (var entry : displayed()) {
            MusicTrack track = TrackRows.restored(entry.track);
            if (track == null) continue;
            String subtitle = Ui.or(this, track.artistOrChannel, R.string.unknown_artist);
            subtitle = getString(R.string.personal_duration, subtitle,
                    getString(track.key.source == MusicSource.SOUNDCLOUD ? R.string.sc_source : R.string.local_label));
            subtitle = getString(R.string.personal_duration, subtitle,
                    track.durationMs == null ? getString(R.string.unknown_duration) : Ui.time(this, track.durationMs));
            boolean disabled = unavailable.contains(entry.entry.trackKey);
            if (disabled) subtitle += " · " + getString(R.string.personal_unavailable);
            var row = new PersonalRows.Row(entry.entry.entryId, track.title, subtitle).track(track);
            row.unavailable = disabled;
            row.selected = sameKey == 1 && entry.entry.trackKey.equals(playingKey);
            row.favorite = favorites.contains(entry.entry.trackKey);
            list.add(row);
        }
        rows.submit(list, sort == R.string.personal_sort_manual);
        menu();
    }

    private void refreshAvailability() {
        var snapshot = entries;
        model.run(() -> {
            var missing = new HashSet<String>();
            var seen = new HashSet<String>();
            for (var entry : snapshot) {
                if (!seen.add(entry.entry.trackKey)) continue;
                MusicTrack track = TrackRows.restored(entry.track);
                if (track == null || track.key.source == MusicSource.LOCAL && !app.repository.isReadable(track)) {
                    missing.add(entry.entry.trackKey);
                }
            }
            return missing;
        }, missing -> {
            if (snapshot != entries || missing == null) return;
            unavailable = missing;
            render();
        });
    }

    private void edit() {
        if (detail != null) PlaylistDialogs.edit(this, detail.playlist, List.of(), saved -> {});
    }

    private void importCover(Uri uri) {
        if (uri != null) model.run(() -> app.personal.setCover(id, PlaylistArtwork.importCover(app, uri)), this::check);
    }

    private void chooseTracks() {
        model.run(app.repository::localTracks, source -> {
            if (source == null || source.isEmpty()) { PlaylistDialogs.notice(this, R.string.personal_pick_empty); return; }
            source.sort(LibraryText.byTitle());
            String[] names = source.stream().map(t -> t.title).toArray(String[]::new);
            boolean[] checked = new boolean[names.length];
            new MaterialAlertDialogBuilder(this).setTitle(R.string.personal_add_tracks)
                    .setMultiChoiceItems(names, checked, (d, i, value) -> checked[i] = value)
                    .setNegativeButton(R.string.cancel_action, null)
                    .setPositiveButton(R.string.personal_save, (d, which) -> {
                        List<MusicTrack> picked = new ArrayList<>();
                        for (int i = 0; i < checked.length; i++) if (checked[i]) picked.add(source.get(i));
                        if (picked.isEmpty()) return;
                        model.run(() -> app.personal.add(List.of(id), picked), added ->
                                PlaylistDialogs.notice(this, added == null ? R.string.personal_error
                                        : added > 0 ? R.string.personal_added : R.string.personal_already_in));
                    }).show();
        });
    }

    private void play(String entryId, boolean shuffle) {
        var list = displayed();
        int selected = -1;
        var tracks = new ArrayList<MusicTrack>();
        for (var entry : list) {
            MusicTrack track = TrackRows.restored(entry.track);
            if (track == null) continue;
            if (entry.entry.entryId.equals(entryId)) selected = tracks.size();
            tracks.add(track);
        }
        if (entryId != null && selected == -1) return;
        model.playMixed(this, tracks, selected, shuffle);
    }

    private void entryMenu(View anchor, PersonalRows.Row row) {
        var menu = new PopupMenu(this, anchor);
        if (!row.unavailable) menu.getMenu().add(R.string.queue_play_now).setOnMenuItemClickListener(item -> {
            play(row.id, false); return true;
        });
        if (sort == R.string.personal_sort_manual) {
            var ordered = ids(rows.snapshot());
            int index = ordered.indexOf(row.id);
            if (index > 0) moveOption(menu, R.string.queue_move_up, ordered, index, index - 1);
            if (index >= 0 && index + 1 < ordered.size()) moveOption(menu, R.string.queue_move_down, ordered, index, index + 1);
        }
        menu.getMenu().add(R.string.personal_add_playlist).setOnMenuItemClickListener(item -> {
            PlaylistDialogs.add(this, row.track); return true;
        });
        model.run(() -> app.repository.favoriteNow(row.track.key.storageKey()), favorite -> {
            if (!anchor.isAttachedToWindow()) return;
            if (favorite != null) menu.getMenu().add(favorite ? R.string.favorite_remove : R.string.favorite_add)
                    .setOnMenuItemClickListener(item -> {
                        model.run(() -> { app.repository.setFavorite(row.track, !favorite); return true; }, this::check);
                        return true;
                    });
            menu.show();
        });
        menu.getMenu().add(R.string.personal_remove_track).setOnMenuItemClickListener(item -> {
            model.run(() -> app.personal.remove(id, row.id), this::check);
            return true;
        });
    }

    private void moveOption(PopupMenu menu, int label, List<String> before, int from, int to) {
        menu.getMenu().add(label).setOnMenuItemClickListener(item -> {
            var next = new ArrayList<>(before);
            next.add(to, next.remove(from));
            saveOrder(before, next);
            return true;
        });
    }

    private void attachDrag() {
        var helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override public boolean isLongPressDragEnabled() { return false; }
            @Override public boolean onMove(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder from,
                                            @NonNull RecyclerView.ViewHolder to) {
                int origin = from.getBindingAdapterPosition(), target = to.getBindingAdapterPosition();
                if (sort != R.string.personal_sort_manual || savingOrder || origin < 0 || target < 0) return false;
                if (dragStart == null) dragStart = ids(rows.snapshot());
                rows.move(origin, target);
                return true;
            }
            @Override public void clearView(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder holder) {
                super.clearView(list, holder);
                if (dragStart == null) return;
                var expected = dragStart;
                dragStart = null;
                saveOrder(expected, ids(rows.snapshot()));
            }
            @Override public void onSwiped(@NonNull RecyclerView.ViewHolder holder, int direction) {}
        });
        helper.attachToRecyclerView(binding.entries);
        rows.setDrag(helper::startDrag);
    }

    private void saveOrder(List<String> expected, List<String> order) {
        if (savingOrder || expected.equals(order)) { render(); return; }
        savingOrder = true;
        model.run(() -> app.personal.reorder(id, expected, order), result -> {
            savingOrder = false;
            check(result);
            render();
        });
    }

    private static List<String> ids(List<PersonalRows.Row> data) {
        return data.stream().map(row -> row.id).collect(Collectors.toList());
    }

    private void check(Boolean done) {
        if (!Boolean.TRUE.equals(done)) PlaylistDialogs.notice(this, R.string.personal_error);
    }

    @Override protected void onStart() { super.onStart(); if (app != null) app.playback.connect(); }
    @Override protected void onResume() { super.onResume(); if (detail != null) refreshAvailability(); }
    @Override protected void onStop() { if (app != null) app.playback.disconnect(); super.onStop(); }
}
