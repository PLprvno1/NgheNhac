package com.example.nghenhac.ui.favorites;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.FragmentFavoritesBinding;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.library.LibraryViewModel;
import com.example.nghenhac.ui.library.LibraryText;
import com.example.nghenhac.ui.library.PersonalViewModel;
import com.example.nghenhac.ui.library.PlaylistDialogs;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.playback.soundcloud.SoundCloudDiscoveryActivity;
import com.example.nghenhac.playback.soundcloud.SoundCloudNativeLauncher;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.player.NativeTrackMenu;

public final class FavoritesFragment extends Fragment {
    private FragmentFavoritesBinding binding;
    private TrackAdapter adapter;
    private int previousCount = -1;
    private java.util.List<MusicTrack> all = java.util.List.of();
    private int order;
    private String query = "";

    public FavoritesFragment() { super(R.layout.fragment_favorites); }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        binding = FragmentFavoritesBinding.bind(view);
        var model = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        var playback = MusicApplication.from(requireContext()).playback;
        var host = (AppCompatActivity) requireActivity();
        var personal = new ViewModelProvider(host).get(PersonalViewModel.class);
        order = host.getSharedPreferences("favorite_filters", 0).getInt("order", 0);
        java.util.function.Consumer<MusicTrack> play = track -> {
            if (track.key.source == MusicSource.SOUNDCLOUD) {
                var entry = new SoundCloudNativeLauncher.Entry(track.key.id, track.title, track.artistOrChannel, track.artwork);
                SoundCloudDiscoveryActivity.openPublicLink(host, track.key.id, false, java.util.List.of(entry), 0);
            } else {
                Ui.cancelTrackOpening(host);
                playback.play(adapter.tracks(), track);
            }
        };
        var menu = new NativeTrackMenu(this, play);
        adapter = new TrackAdapter(play, menu);
        menu.follow(adapter);
        LibraryText.watch(binding.favoriteQuery, text -> { query = text; render(); });
        binding.playAll.setOnClickListener(v -> personal.playMixed(host, adapter.tracks(), -1, false));
        binding.shufflePlay.setOnClickListener(v -> personal.playMixed(host, adapter.tracks(), -1, true));
        binding.order.setOnClickListener(anchor -> {
            var popup = new PopupMenu(host, anchor);
            int[] choices = {R.string.personal_sort_new, R.string.personal_sort_old, R.string.personal_sort_title,
                    R.string.personal_sort_reverse, R.string.personal_sort_artist};
            for (int i = 0; i < choices.length; i++) {
                int option = i;
                popup.getMenu().add(1, i, 0, choices[i]).setCheckable(true).setChecked(order == i)
                        .setOnMenuItemClickListener(item -> {
                            order = option;
                            host.getSharedPreferences("favorite_filters", 0).edit().putInt("order", order).apply();
                            render(); return true;
                        });
            }
            popup.getMenu().setGroupCheckable(1, true, true);
            popup.show();
        });
        binding.tracks.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.tracks.setAdapter(adapter);
        adapter.followPlayback(getViewLifecycleOwner(), playback);
        binding.openLibrary.setOnClickListener(v -> ((com.example.nghenhac.MainActivity) requireActivity())
                .navigateTo(R.id.nav_library));
        binding.favoriteDiscover.setOnClickListener(v -> ((com.example.nghenhac.MainActivity) requireActivity())
                .navigateTo(R.id.nav_search));
        model.favorites().observe(getViewLifecycleOwner(), rows -> {
            binding.empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            binding.count.setText(getResources().getQuantityString(R.plurals.track_count, rows.size(), rows.size()));
            if (previousCount >= 0 && previousCount != rows.size() && isResumed()
                    && com.example.nghenhac.ui.Ui.motionsEnabled()) {
                binding.count.animate().cancel();
                binding.count.setAlpha(0.55f);
                binding.count.animate().alpha(1f).setDuration(180).start();
            }
            previousCount = rows.size();
            all = rows;
            render();
        });
    }

    private void render() {
        if (binding == null) return;
        var rows = new java.util.ArrayList<MusicTrack>();
        for (var track : all) if (LibraryText.matches(query, track)) rows.add(track);
        if (order == 1) java.util.Collections.reverse(rows);
        else if (order == 2) rows.sort(LibraryText.byTitle());
        else if (order == 3) rows.sort(LibraryText.byTitle().reversed());
        else if (order == 4) rows.sort(java.util.Comparator.comparing(track -> LibraryText.normalize(track.artistOrChannel)));
        adapter.submit(rows, false);
        binding.favoriteActions.setVisibility(all.isEmpty() ? View.GONE : View.VISIBLE);
        binding.noMatches.setVisibility(!all.isEmpty() && rows.isEmpty() ? View.VISIBLE : View.GONE);
        binding.playAll.setEnabled(!rows.isEmpty());
        binding.shufflePlay.setEnabled(!rows.isEmpty());
    }

    @Override public void onDestroyView() {
        binding.count.animate().cancel();
        previousCount = -1;
        binding.tracks.setAdapter(null);
        binding = null;
        adapter = null;
        super.onDestroyView();
    }
}
