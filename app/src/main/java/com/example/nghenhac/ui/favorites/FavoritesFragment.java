package com.example.nghenhac.ui.favorites;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.FragmentFavoritesBinding;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.library.LibraryViewModel;
import com.example.nghenhac.ui.player.NativeTrackMenu;

public final class FavoritesFragment extends Fragment {
    private FragmentFavoritesBinding binding;
    private TrackAdapter adapter;
    private int previousCount = -1;

    public FavoritesFragment() { super(R.layout.fragment_favorites); }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        binding = FragmentFavoritesBinding.bind(view);
        var model = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        var playback = MusicApplication.from(requireContext()).playback;
        adapter = new TrackAdapter(track -> playback.play(adapter.tracks(), track),
                new NativeTrackMenu(this, track -> playback.play(adapter.tracks(), track)));
        binding.tracks.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.tracks.setAdapter(adapter);
        adapter.followPlayback(getViewLifecycleOwner(), playback);
        binding.openLibrary.setOnClickListener(v -> ((com.example.nghenhac.MainActivity) requireActivity())
                .navigateTo(R.id.nav_library));
        model.favorites().observe(getViewLifecycleOwner(), rows -> {
            binding.empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            binding.openLibrary.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            binding.count.setText(getResources().getQuantityString(R.plurals.track_count, rows.size(), rows.size()));
            if (previousCount >= 0 && previousCount != rows.size() && isResumed()
                    && com.example.nghenhac.ui.Ui.motionsEnabled()) {
                binding.count.animate().cancel();
                binding.count.setAlpha(0.55f);
                binding.count.animate().alpha(1f).setDuration(180).start();
            }
            previousCount = rows.size();
            adapter.submit(rows, false);
        });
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
