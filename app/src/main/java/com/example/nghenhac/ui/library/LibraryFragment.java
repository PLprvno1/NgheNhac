package com.example.nghenhac.ui.library;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.FragmentLibraryBinding;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.player.NativeTrackMenu;

import java.util.stream.Collectors;

public final class LibraryFragment extends Fragment {
    private FragmentLibraryBinding binding;
    private LibraryViewModel model;
    private TrackAdapter tracks;
    private final ActivityResultLauncher<String[]> documents = registerForActivityResult(
            new ActivityResultContracts.OpenMultipleDocuments(), uris -> model.importTracks(uris));
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> refresh());

    public LibraryFragment() { super(R.layout.fragment_library); }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        binding = FragmentLibraryBinding.bind(view);
        model = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        var playback = MusicApplication.from(requireContext()).playback;
        tracks = new TrackAdapter(track -> playback.play(tracks.tracks(), track),
                new NativeTrackMenu(this, track -> playback.play(tracks.tracks(), track)));
        binding.tracks.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.tracks.setAdapter(tracks);
        tracks.followPlayback(getViewLifecycleOwner(), playback);
        binding.importAudio.setOnClickListener(v -> importAudio());
        binding.refresh.setOnClickListener(v -> refresh());
        binding.grantAudio.setOnClickListener(v -> permission.launch(audioPermission()));
        model.tracks().observe(getViewLifecycleOwner(), rows -> {
            binding.empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            binding.count.setText(getResources().getQuantityString(R.plurals.track_count, rows.size(), rows.size()));
            tracks.submit(rows, false);
        });
        model.playlists().observe(getViewLifecycleOwner(), rows -> {
            if (rows.isEmpty()) binding.playlists.setText(R.string.playlist_empty_state);
            else binding.playlists.setText(rows.stream().map(row -> row.name).collect(Collectors.joining(", ")));
        });
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    public void importAudio() { documents.launch(new String[]{"audio/*"}); }

    private void refresh() {
        if (binding == null) return;
        boolean granted = ContextCompat.checkSelfPermission(requireContext(), audioPermission())
                == PackageManager.PERMISSION_GRANTED;
        binding.grantAudio.setVisibility(granted ? View.GONE : View.VISIBLE);
        model.refresh();
    }

    private static String audioPermission() {
        return Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    @Override public void onDestroyView() {
        binding.tracks.setAdapter(null);
        binding = null;
        tracks = null;
        super.onDestroyView();
    }
}
