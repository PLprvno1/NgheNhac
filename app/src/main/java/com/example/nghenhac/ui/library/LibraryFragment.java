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
import com.example.nghenhac.ui.download.DownloadManagerActivity;
import com.example.nghenhac.ui.download.OfflineMusicActivity;
import com.example.nghenhac.ui.player.NativeTrackMenu;
import com.example.nghenhac.ui.stats.ListeningStatsActivity;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class LibraryFragment extends Fragment {
    private static final int ALL = 0, PLAYLIST = 1, LOCAL = 2, SAVED = 3;
    private FragmentLibraryBinding binding;
    private LibraryViewModel model;
    private TrackAdapter tracks;
    private PersonalRows collections;
    private List<MusicTrack> local = List.of(), favorites = List.of();
    private List<LibraryRows.PlaylistSummary> playlists = List.of();
    private List<SavedLinkEntity> links = List.of();
    private String query = "";
    private int scope;
    private int order;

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
        order = host.getSharedPreferences("library_filters", Context.MODE_PRIVATE).getInt("order", -1);
        if (state != null) scope = state.getInt("scope");
        var menu = new NativeTrackMenu(this, track -> app.playback.play(tracks.tracks(), track));
        tracks = new TrackAdapter(track -> app.playback.play(tracks.tracks(), track), menu);
        menu.follow(tracks);
        collections = new PersonalRows(this::openCollection, null);
        binding.tracks.setLayoutManager(new LinearLayoutManager(host));
        binding.tracks.setAdapter(new ConcatAdapter(collections, tracks));
        tracks.followPlayback(getViewLifecycleOwner(), app.playback);


        binding.grantAudio.setOnClickListener(v -> permission.launch(audioPermission()));
        binding.create.setOnClickListener(v -> PlaylistDialogs.edit(host, null, List.of(), id -> PlaylistDialogs.open(host, id)));
        binding.order.setOnClickListener(this::orders);
        int[] labels = {R.string.personal_all, R.string.personal_filter_playlists, R.string.personal_filter_device,
                R.string.personal_saved};
        for (int i = 0; i < labels.length; i++) {
            int choice = i;
            Chip chip = new Chip(host);
            chip.setId(View.generateViewId());
            chip.setText(labels[i]);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setChipBackgroundColor(host.getColorStateList(R.color.source_fill));
            chip.setTextColor(host.getColorStateList(R.color.source_ink));
            binding.libraryFilters.addView(chip);
            if (scope == i) binding.libraryFilters.check(chip.getId());
            chip.setOnClickListener(v -> { scope = choice; render(); });
        }
        LibraryText.watch(binding.libraryQuery, text -> { query = text; render(); });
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
        var sort = menu.getMenu().addSubMenu(R.string.personal_sort);
        int[] choices = {R.string.personal_sort_title, R.string.personal_sort_reverse, R.string.personal_sort_artist,
                R.string.personal_sort_new, R.string.personal_sort_old};
        int count = scope == PLAYLIST || scope == SAVED ? choices.length : 3;
        for (int i = 0; i < count; i++) {
            if ((scope == PLAYLIST || scope == SAVED) && i == 2) continue;
            int item = i;
            sort.add(1, i, 0, choices[i]).setCheckable(true).setChecked(order == i).setOnMenuItemClickListener(selected -> {
                order = item;
                requireActivity().getSharedPreferences("library_filters", Context.MODE_PRIVATE).edit().putInt("order", order).apply();
                render();
                return true;
            });
        }
        sort.setGroupCheckable(1, true, true);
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
            items.add(new PersonalRows.Row("offline", getString(R.string.offline_music), getString(R.string.offline_ready)));


            items.add(new PersonalRows.Row("favorites", getString(R.string.nav_favorites), favCount));
            items.add(new PersonalRows.Row("history", getString(R.string.recent_title), getString(R.string.personal_history)));
            items.add(new PersonalRows.Row("smart", getString(R.string.polish_smart_title), getString(R.string.polish_smart_caption)));
        }
        if (scope == ALL || scope == PLAYLIST) {
            var list = new ArrayList<>(playlists);
            Comparator<LibraryRows.PlaylistSummary> titles = Comparator.comparing(row -> LibraryText.normalize(row.playlist.name));
            if (order == 4) list.sort(Comparator.comparingLong(row -> row.playlist.createdAt));
            else if (order == 3) list.sort(Comparator.comparingLong((LibraryRows.PlaylistSummary row) -> row.playlist.createdAt).reversed());
            else list.sort(order == 1 ? titles.reversed() : titles);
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
            if (order == 4) saved.sort(Comparator.comparingLong(row -> row.savedAt));
            else if (order == 0 || order == 1) {
                Comparator<SavedLinkEntity> label = Comparator.comparing(row -> LibraryText.normalize(row.label));
                saved.sort(order == 1 ? label.reversed() : label);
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
            if (order == 2) matches.sort(Comparator.comparing(track -> LibraryText.normalize(track.artistOrChannel)));
            else if (order == 1) matches.sort(LibraryText.byTitle().reversed());
            else if (order >= 0) matches.sort(LibraryText.byTitle());
            if (!matches.isEmpty()) items.add(heading("music-heading", R.string.device_music));
        }
        collections.submit(items, false);
        tracks.submit(matches, false);

        boolean granted = ContextCompat.checkSelfPermission(host, audioPermission()) == PackageManager.PERMISSION_GRANTED;
        binding.grantAudio.setVisibility(!granted && (scope == ALL || scope == LOCAL) ? View.VISIBLE : View.GONE);
        boolean empty = items.isEmpty() && matches.isEmpty();
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.empty.setText(!query.isEmpty() ? R.string.personal_no_results : scope == SAVED
                ? R.string.personal_links_empty : scope == PLAYLIST ? R.string.playlist_empty_state : R.string.library_empty);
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
        else if ("favorites".equals(row.id)) host.navigateTo(R.id.nav_favorites);
        else if ("history".equals(row.id)) ListeningHistoryActivity.open(host);
        else if ("smart".equals(row.id)) com.example.nghenhac.ui.personal.PersonalizationActivity.choose(host);
        else if ("stats".equals(row.id)) ListeningStatsActivity.open(host);
        else if ("offline".equals(row.id)) OfflineMusicActivity.open(host, null, false);
        else if ("scan".equals(row.id)) OfflineMusicActivity.open(host, null, true);
        else if ("downloads".equals(row.id)) DownloadManagerActivity.open(host);
        else for (var link : links) {
            if (!(link.source + ":" + link.locator).equals(row.id)) continue;
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(host).setTitle(title(link))
                    .setNeutralButton(R.string.personal_remove_link, (d, i) -> SavedLinks.remove(host, link))
                    .setNegativeButton(R.string.cancel_action, null)
                    .setPositiveButton(R.string.play, (d, i) -> SavedLinks.open(host, link)).show();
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
        binding.tracks.setAdapter(null);
        binding = null;
        tracks = null;
        collections = null;
        super.onDestroyView();
    }
}
