package com.example.nghenhac.ui.library;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.LibraryRows;
import com.example.nghenhac.data.database.SavedLinkEntity;
import com.example.nghenhac.data.repository.PersonalLibrary;
import com.example.nghenhac.databinding.FragmentLibraryBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.download.DownloadManagerActivity;
import com.example.nghenhac.ui.download.OfflineMusicActivity;
import com.example.nghenhac.ui.player.NativeTrackMenu;
import com.example.nghenhac.ui.stats.ListeningStatsActivity;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class LibraryFragment extends Fragment {
    /** TASK 19A: public so the Account page can open the Playlist scope. */
    public static final int PLAYLIST = 1;
    private static final int ALL = 0, LOCAL = 2, SAVED = 3, ARTIST = 4, ALBUM = 5, FOLDER = 6;
    private TrackSelection selection;
    private androidx.activity.OnBackPressedCallback exitSelection;
    private FragmentLibraryBinding binding;
    private LibraryViewModel model;
    private TrackAdapter tracks;
    private PersonalRows collections;
    private List<MusicTrack> local = List.of(), favorites = List.of();
    private List<LibraryRows.PlaylistSummary> playlists = List.of();
    private List<SavedLinkEntity> links = List.of();
    private String query = "";
    private int scope;

    private final ActivityResultLauncher<String[]> documents = registerForActivityResult(
            new ActivityResultContracts.OpenMultipleDocuments(), uris -> model.importTracks(uris));
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> refresh());

    public LibraryFragment() { super(R.layout.fragment_library); }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        binding = FragmentLibraryBinding.bind(view);
        var host = (MainActivity) requireActivity();
        var app = MusicApplication.from(host);
        model = new ViewModelProvider(host).get(LibraryViewModel.class);
        // TASK16: scope + sort persist across visits; the typed query survives with the activity-scoped model.
        scope = state != null ? state.getInt("scope") : model.scope();
        var menu = new NativeTrackMenu(this, track -> app.playback.play(tracks.tracks(), track));
        tracks = new TrackAdapter(track -> app.playback.play(tracks.tracks(), track), menu);
        menu.follow(tracks);
        collections = new PersonalRows(this::openCollection, null);
        binding.tracks.setLayoutManager(new LinearLayoutManager(host));
        binding.tracks.setAdapter(new ConcatAdapter(collections, tracks));
        tracks.followPlayback(getViewLifecycleOwner(), app.playback);
        exitSelection = new androidx.activity.OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { selection.finish(); }
        };
        host.getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), exitSelection);
        selection = new TrackSelection(host, binding.getRoot().findViewById(R.id.selection_bar), () -> tracks.tracks(), () -> {
            if (tracks != null) tracks.selectionChanged();
            exitSelection.setEnabled(selection.active());
        });
        tracks.setSelection(selection);


        binding.grantAudio.setOnClickListener(v -> permission.launch(audioPermission()));
        binding.create.setOnClickListener(v -> PlaylistDialogs.edit(host, null, List.of(), id -> PlaylistDialogs.open(host, id)));
        binding.order.setOnClickListener(this::orders);
        int[] labels = {R.string.personal_all, R.string.library_scope_songs, R.string.library_scope_artists,
                R.string.library_scope_albums, R.string.library_scope_folders, R.string.personal_filter_playlists,
                R.string.personal_saved};
        int[] scopes = {ALL, LOCAL, ARTIST, ALBUM, FOLDER, PLAYLIST, SAVED};
        for (int i = 0; i < labels.length; i++) {
            int choice = scopes[i];
            Chip chip = new Chip(host);
            chip.setId(View.generateViewId());
            chip.setText(labels[i]);
            Ui.styleChoice(chip);
            binding.libraryFilters.addView(chip);
            if (scope == choice) binding.libraryFilters.check(chip.getId());
            chip.setOnClickListener(v -> { scope = choice; model.scope(choice); selection.finish(); render(); });
        }
        if (!model.query.isEmpty()) binding.libraryQuery.setText(model.query);
        query = LibraryText.normalize(model.query);
        binding.libraryQuery.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                model.query = s.toString();
                query = LibraryText.normalize(model.query);
                render();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        model.tracks().observe(getViewLifecycleOwner(), rows -> { local = rows; render(); });
        model.favorites().observe(getViewLifecycleOwner(), rows -> { favorites = rows; render(); });
        app.personal.playlists().observe(getViewLifecycleOwner(), rows -> { playlists = rows; render(); });
        app.personal.links().observe(getViewLifecycleOwner(), rows -> { links = rows; render(); });
        render();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        out.putInt("scope", scope);
        super.onSaveInstanceState(out);
    }

    private void orders(View anchor) {
        var menu = new PopupMenu(requireContext(), anchor);
        var sort = menu.getMenu().addSubMenu(R.string.library_sort_by);
        var keys = LibraryGroups.SortKey.values();
        int[] names = {R.string.library_sort_title, R.string.library_sort_artist, R.string.library_sort_album,
                R.string.library_sort_duration, R.string.library_sort_added};
        boolean collections = scope == PLAYLIST || scope == SAVED;
        for (int i = 0; i < keys.length; i++) {
            var key = keys[i];
            if (collections && key != LibraryGroups.SortKey.TITLE && key != LibraryGroups.SortKey.ADDED) continue;
            sort.add(1, i, 0, names[i]).setCheckable(true).setChecked(model.sortKey() == key).setOnMenuItemClickListener(item -> {
                model.sort(key, model.sortDescending());
                render();
                return true;
            });
        }
        sort.setGroupCheckable(1, true, true);
        sort.add(2, 100, 1, R.string.library_sort_ascending).setCheckable(true).setChecked(!model.sortDescending())
                .setOnMenuItemClickListener(item -> { model.sort(model.sortKey(), false); render(); return true; });
        sort.add(2, 101, 1, R.string.library_sort_descending).setCheckable(true).setChecked(model.sortDescending())
                .setOnMenuItemClickListener(item -> { model.sort(model.sortKey(), true); render(); return true; });
        sort.setGroupCheckable(2, true, true);
        if (scope == ALL || scope == LOCAL) menu.getMenu().add(R.string.library_select_mode).setOnMenuItemClickListener(item -> {
            selection.start(null);
            return true;
        });
        menu.getMenu().add(R.string.personal_history).setOnMenuItemClickListener(item -> {
            ListeningHistoryActivity.open((AppCompatActivity) requireActivity()); return true;
        });
        menu.getMenu().add(R.string.listening_stats).setOnMenuItemClickListener(item -> {
            ListeningStatsActivity.open((AppCompatActivity) requireActivity()); return true;
        });
        menu.getMenu().add(R.string.personal_wrapped).setOnMenuItemClickListener(item -> {
            com.example.nghenhac.ui.personal.WrappedActivity.open((AppCompatActivity)requireActivity());return true;
        });
        menu.getMenu().add(R.string.personal_daily).setOnMenuItemClickListener(item -> {
            com.example.nghenhac.ui.personal.PersonalizationActivity.open((AppCompatActivity)requireActivity(),0);return true;
        });
        var tools=menu.getMenu().addSubMenu(R.string.polish_storage);
        tools.add(R.string.download_manager).setOnMenuItemClickListener(item->{DownloadManagerActivity.open((AppCompatActivity)requireActivity());return true;});
        tools.add(R.string.download_scan).setOnMenuItemClickListener(item->{OfflineMusicActivity.open((AppCompatActivity)requireActivity(),null,true);return true;});
        tools.add(R.string.import_audio).setOnMenuItemClickListener(item->{importAudio();return true;});
        tools.add(R.string.library_refresh).setOnMenuItemClickListener(item->{refresh();return true;});
        menu.show();
    }

    private void render() {
        if (binding == null) return;
        var host = requireActivity();
        var items = new ArrayList<PersonalRows.Row>();
        if (scope == ALL && query.isEmpty()) {
            String favCount = count(favorites.size());
            items.add(new PersonalRows.Row("offline", getString(R.string.offline_music), getString(R.string.offline_ready))
                    .icon(R.drawable.ic_file_download, R.color.personal_blue));


            items.add(new PersonalRows.Row("favorites", getString(R.string.nav_favorites), favCount)
                    .icon(R.drawable.ic_nav_heart, R.color.personal_purple));
            items.add(new PersonalRows.Row("history", getString(R.string.recent_title), getString(R.string.personal_history))
                    .icon(R.drawable.ic_history, R.color.personal_amber));
            items.add(new PersonalRows.Row("smart", getString(R.string.polish_smart_title), getString(R.string.polish_smart_caption))
                    .icon(R.drawable.ic_play, R.color.personal_rose));
        }
        if (scope == ALL || scope == PLAYLIST) {
            var list = new ArrayList<>(playlists);
            Comparator<LibraryRows.PlaylistSummary> titles = Comparator.comparing(row -> LibraryText.normalize(row.playlist.name));
            boolean desc = model.sortDescending();
            if (model.sortKey() == LibraryGroups.SortKey.ADDED) {
                Comparator<LibraryRows.PlaylistSummary> created = Comparator.comparingLong(row -> row.playlist.createdAt);
                list.sort(desc ? created.reversed() : created);
            } else list.sort(desc ? titles.reversed() : titles);
            int start = items.size();
            for (var row : list) {
                if (LibraryText.matches(query, row.playlist.name, row.playlist.description)) {
                    items.add(new PersonalRows.Row("p:" + row.playlist.id, row.playlist.name, count(row.trackCount))
                            .playlist(row.playlist));
                }
            }
            if (items.size() > start) items.add(start, heading("playlist-heading", R.string.personal_your_playlists));
        }
        if (scope == ALL || scope == SAVED) {
            var saved = new ArrayList<>(links);
            boolean desc = model.sortDescending();
            if (model.sortKey() == LibraryGroups.SortKey.ADDED) {
                Comparator<SavedLinkEntity> when = Comparator.comparingLong(row -> row.savedAt);
                saved.sort(desc ? when.reversed() : when);
            } else {
                Comparator<SavedLinkEntity> label = Comparator.comparing(row -> LibraryText.normalize(row.label));
                saved.sort(desc ? label.reversed() : label);
            }
            int start = items.size();
            for (var link : saved) {
                if (!PersonalLibrary.active(link) || !LibraryText.matches(query, title(link), link.label)) continue;
                items.add(new PersonalRows.Row(link.source + ":" + link.locator, title(link),
                        getString("YOUTUBE".equals(link.source) ? R.string.youtube_label : R.string.sc_source)
                                + " · " + new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                        .format(new java.util.Date(link.savedAt))));
            }
            if (items.size() > start) items.add(start, heading("saved-heading", R.string.personal_link_title));
        }
        var matches = new ArrayList<MusicTrack>();
        if (scope == ALL || scope == LOCAL) {
            for (MusicTrack track : local) if (LibraryText.matches(query, track)) matches.add(track);
            matches.sort(LibraryGroups.comparator(model.sortKey(), model.sortDescending(), model::facts));
            if (!matches.isEmpty()) items.add(heading("music-heading", R.string.device_music));
        }
        if (scope == ARTIST || scope == ALBUM || scope == FOLDER) {
            var kind = scope == ARTIST ? LibraryGroups.Kind.ARTIST : scope == ALBUM ? LibraryGroups.Kind.ALBUM : LibraryGroups.Kind.FOLDER;
            for (var group : LibraryGroups.groups(kind, local, model::facts)) {
                String name = groupName(group);
                boolean hit = LibraryText.matches(query, name)
                        || group.tracks().stream().anyMatch(track -> LibraryText.matches(query, track));
                if (!hit) continue;
                String detail = getString(R.string.library_group_summary, count(group.tracks().size()),
                        com.example.nghenhac.ui.Ui.time(host, group.durationMs()));
                if (kind == LibraryGroups.Kind.ALBUM && group.tracks().get(0).artistOrChannel != null)
                    detail = group.tracks().get(0).artistOrChannel + " · " + detail;
                items.add(new PersonalRows.Row("g:" + kind.name() + ":" + group.key(), name, detail).track(cover(group)));
            }
        }
        collections.submit(items, false);
        tracks.submit(matches, false);
        selection.retainVisible();

        boolean granted = ContextCompat.checkSelfPermission(host, audioPermission()) == PackageManager.PERMISSION_GRANTED;
        binding.grantAudio.setVisibility(!granted && (scope == ALL || scope == LOCAL) ? View.VISIBLE : View.GONE);
        boolean empty = items.isEmpty() && matches.isEmpty();
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.empty.setText(!query.isEmpty() ? R.string.personal_no_results
                : scope == ARTIST || scope == ALBUM || scope == FOLDER ? R.string.library_groups_empty : scope == SAVED
                ? R.string.personal_links_empty : scope == PLAYLIST ? R.string.playlist_empty_state : R.string.library_empty);
    }

    private String groupName(LibraryGroups.Group group) {
        if (!group.name().isEmpty()) return group.name();
        return getString(group.kind() == LibraryGroups.Kind.ARTIST ? R.string.library_unknown_artist_group
                : group.kind() == LibraryGroups.Kind.ALBUM ? R.string.library_unknown_album_group : R.string.library_unknown_folder_group);
    }

    private static MusicTrack cover(LibraryGroups.Group group) {
        for (MusicTrack track : group.tracks()) if (track.artwork != null) return track;
        return group.tracks().get(0);
    }

    private PersonalRows.Row heading(String id, int name) {
        var row = new PersonalRows.Row(id, getString(name), null);
        row.heading = true;
        return row;
    }

    private String title(SavedLinkEntity link) {
        if (!link.label.isEmpty()) return link.label;
        if ("YOUTUBE".equals(link.source)) return getString(R.string.personal_link_video) + " · " + link.locator;
        String slug = android.net.Uri.parse(link.locator).getLastPathSegment();
        return slug == null ? link.locator : slug;
    }

    private String count(int number) {
        return getResources().getQuantityString(R.plurals.track_count, number, number);
    }

    private void openCollection(PersonalRows.Row row) {
        var host = (MainActivity) requireActivity();
        if (row.playlist != null) PlaylistDialogs.open(host, row.playlist.id);
        else if (row.id.startsWith("g:")) {
            String[] parts = row.id.split(":", 3);
            LibraryGroupActivity.open(host, LibraryGroups.Kind.valueOf(parts[1]), parts[2], row.title);
        }
        else if ("favorites".equals(row.id)) host.navigateTo(R.id.nav_favorites);
        else if ("history".equals(row.id)) ListeningHistoryActivity.open(host);
        else if ("smart".equals(row.id)) com.example.nghenhac.ui.personal.PersonalizationActivity.choose(host);
        else if ("stats".equals(row.id)) ListeningStatsActivity.open(host);
        else if ("offline".equals(row.id)) OfflineMusicActivity.open(host, null, false);
        else if ("scan".equals(row.id)) OfflineMusicActivity.open(host, null, true);
        else if ("downloads".equals(row.id)) DownloadManagerActivity.open(host);
        else for (var link : links) {
            if (!(link.source + ":" + link.locator).equals(row.id)) continue;
            var dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(host).setTitle(title(link))
                    .setNeutralButton(R.string.personal_remove_link, (d, i) -> SavedLinks.remove(host, link))
                    .setPositiveButton(R.string.play, (d, i) -> SavedLinks.open(host, link));
            // TASK15A: a saved SoundCloud track offers download (dismiss by Back/outside instead of Cancel).
            if ("SOUNDCLOUD".equals(link.source))
                dialog.setNegativeButton(R.string.sc_dl_action,
                        (d, i) -> com.example.nghenhac.ui.download.SoundCloudDownloadAction.start(host, link.locator));
            else dialog.setNegativeButton(R.string.cancel_action, null);
            dialog.show();
            break;
        }
    }

    @Override public void onResume() {
        super.onResume();
        model.refreshIfStale();
        render();
        var app = MusicApplication.from(requireContext());
        app.libraryWorker.execute(app.personal::pruneLinks);
    }

    public void importAudio() { documents.launch(new String[]{"audio/*"}); }

    private void refresh() {
        if (binding == null) return;
        model.refresh();
        render();
    }

    private static String audioPermission() {
        return Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    @Override public void onDestroyView() {
        selection.finish();
        binding.tracks.setAdapter(null);
        binding = null;
        tracks = null;
        collections = null;
        super.onDestroyView();
    }
}
