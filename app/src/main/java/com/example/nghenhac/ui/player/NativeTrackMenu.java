package com.example.nghenhac.ui.player;

import android.view.ContextMenu;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.library.LibraryViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public final class NativeTrackMenu implements TrackAdapter.Menu {
    private final Fragment fragment;
    private final View anchor;
    private final LibraryViewModel library;
    private final Consumer<MusicTrack> play;
    private List<MusicTrack> favorites = Collections.emptyList();

    public NativeTrackMenu(Fragment fragment, Consumer<MusicTrack> play) {
        this.fragment = fragment;
        this.anchor = fragment.requireView();
        this.play = play;
        library = new ViewModelProvider(fragment.requireActivity()).get(LibraryViewModel.class);
        library.favorites().observe(fragment.getViewLifecycleOwner(), items -> favorites = items);
    }

    @Override public void create(ContextMenu menu, MusicTrack track) {
        if (!track.capabilities.nativeQueue) return;
        menu.setHeaderTitle(Ui.or(fragment.requireContext(), track.title, R.string.track_missing_title));
        menu.add(R.string.queue_play_now).setOnMenuItemClickListener(item -> {
            play.accept(track);
            return true;
        });
        menu.add(R.string.queue_play_next).setOnMenuItemClickListener(item -> enqueue(track, true));
        menu.add(R.string.queue_add).setOnMenuItemClickListener(item -> enqueue(track, false));
        boolean saved = favorites.stream().anyMatch(row -> row.key.equals(track.key));
        menu.add(saved ? R.string.favorite_remove : R.string.favorite_add).setOnMenuItemClickListener(item -> {
            library.setFavorite(track, !saved);
            return true;
        });
        menu.add(R.string.track_info).setOnMenuItemClickListener(item -> {
            var context = fragment.requireContext();
            new AlertDialog.Builder(context).setTitle(Ui.or(context, track.title, R.string.track_missing_title))
                    .setMessage(context.getString(R.string.track_info_body,
                            Ui.or(context, track.artistOrChannel, R.string.unknown_artist),
                            Ui.or(context, track.album, R.string.unknown_album),
                            Ui.time(context, track.durationMs == null ? -1 : track.durationMs)))
                    .setPositiveButton(android.R.string.ok, null).show();
            return true;
        });
    }

    private boolean enqueue(MusicTrack track, boolean next) {
        MusicApplication.from(anchor.getContext()).playback.enqueue(track, next, success -> {
            if (anchor.isAttachedToWindow()) {
                Snackbar.make(anchor, success ? (next ? R.string.queue_next_added : R.string.queue_added)
                        : R.string.queue_edit_error, Snackbar.LENGTH_SHORT).show();
            }
        });
        return true;
    }
}
