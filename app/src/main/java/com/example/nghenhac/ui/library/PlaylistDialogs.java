package com.example.nghenhac.ui.library;

import android.content.Intent;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.LibraryRows;
import com.example.nghenhac.data.database.PlaylistEntity;
import com.example.nghenhac.databinding.DialogPlaylistEditorBinding;
import com.example.nghenhac.databinding.SheetAddPlaylistBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.LongConsumer;

public final class PlaylistDialogs {
    private PlaylistDialogs() {}

    public static void open(AppCompatActivity host, long id) {
        host.startActivity(new Intent(host, PlaylistDetailActivity.class).putExtra(PlaylistDetailActivity.ID, id));
    }

    public static void edit(AppCompatActivity host, PlaylistEntity entry, List<MusicTrack> initial, LongConsumer done) {
        var binding = DialogPlaylistEditorBinding.inflate(host.getLayoutInflater());
        var app = MusicApplication.from(host);
        var model = new ViewModelProvider(host).get(PersonalViewModel.class);
        if (entry != null) {
            binding.playlistName.setText(entry.name);
            binding.playlistDescription.setText(entry.description);
        }
        var dialog = new MaterialAlertDialogBuilder(host)
                .setTitle(entry == null ? R.string.personal_create : R.string.personal_edit)
                .setView(binding.getRoot()).setNegativeButton(R.string.cancel_action, null)
                .setPositiveButton(R.string.personal_save, null).create();
        dialog.setOnShowListener(show -> dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = binding.playlistName.getText().toString().trim();
            String description = binding.playlistDescription.getText().toString();
            if (title.isEmpty()) {
                binding.nameField.setError(host.getString(R.string.personal_name_required));
                return;
            }
            v.setEnabled(false);
            model.run(() -> entry == null ? app.personal.create(title, description, initial)
                    : app.personal.edit(entry.id, title, description) ? entry.id : -1L, id -> {
                if (!dialog.isShowing()) return;
                v.setEnabled(true);
                if (id == null || id < 0) { notice(host, R.string.personal_error); return; }
                dialog.dismiss();
                done.accept(id);
            });
        }));
        dialog.show();
    }

    public static void add(AppCompatActivity host, MusicTrack track) {
        if (!track.capabilities.nativeQueue) return;
        var app = MusicApplication.from(host);
        var model = new ViewModelProvider(host).get(PersonalViewModel.class);
        var binding = SheetAddPlaylistBinding.inflate(host.getLayoutInflater());
        var dialog = new BottomSheetDialog(host, R.style.ThemeOverlay_NgheNhac_SpeedSheet);
        dialog.setContentView(binding.getRoot());
        var selected = new HashSet<Long>();
        var playlists = app.personal.playlists();
        var adapter = new PersonalRows(row -> {
            Long id = row.playlist.id;
            if (!selected.add(id)) selected.remove(id);
            List<LibraryRows.PlaylistSummary> items = playlists.getValue();
            if (items != null) renderChoices(host, model, binding, adapterFrom(binding), items, selected, track);
        }, null);
        binding.playlists.setLayoutManager(new LinearLayoutManager(host));
        binding.playlists.setAdapter(adapter);
        binding.save.setEnabled(false);
        binding.create.setOnClickListener(v -> {
            dialog.dismiss();
            edit(host, null, List.of(track), id -> open(host, id));
        });
        Observer<List<LibraryRows.PlaylistSummary>> observer = rows ->
                renderChoices(host, model, binding, adapter, rows, selected, track);
        binding.save.setOnClickListener(v -> {
            v.setEnabled(false);
            var targets = new ArrayList<>(selected);
            model.run(() -> app.personal.add(targets, List.of(track)), count -> {
                if (!dialog.isShowing()) return;
                if (count == null) { v.setEnabled(true); notice(host, R.string.personal_error); return; }
                notice(host, count > 0 ? R.string.personal_added : R.string.personal_already_in);
                dialog.dismiss();
            });
        });
        dialog.setOnDismissListener(v -> playlists.removeObserver(observer));
        dialog.show();
        playlists.observe(host, observer);
    }

    private static PersonalRows adapterFrom(SheetAddPlaylistBinding binding) {
        return (PersonalRows) binding.playlists.getAdapter();
    }

    private static void renderChoices(AppCompatActivity host, PersonalViewModel model, SheetAddPlaylistBinding binding,
                                      PersonalRows adapter, List<LibraryRows.PlaylistSummary> choices,
                                      HashSet<Long> selected, MusicTrack track) {
        var app = MusicApplication.from(host);
        model.run(() -> app.personal.membership(track.key.storageKey()), membership -> {
            if (membership == null || !binding.getRoot().isAttachedToWindow()) return;
            selected.removeAll(membership);
            var rows = new ArrayList<PersonalRows.Row>();
            for (var summary : choices) {
                var playlist = summary.playlist;
                boolean already = membership.contains(playlist.id);
                String count = host.getResources().getQuantityString(R.plurals.track_count, summary.trackCount, summary.trackCount);
                var row = new PersonalRows.Row("p:" + playlist.id, playlist.name,
                        already ? count + " · " + host.getString(R.string.personal_already_in) : count).playlist(playlist);
                row.checkbox = already || selected.contains(playlist.id);
                row.unavailable = already;
                rows.add(row);
            }
            adapter.submit(rows, false);
            binding.save.setEnabled(!selected.isEmpty());
        });
    }

    public static void notice(AppCompatActivity host, int id) {
        if (!host.isFinishing() && !host.isDestroyed()) Toast.makeText(host, id, Toast.LENGTH_SHORT).show();
    }

    public static void skipped(AppCompatActivity host, int count) {
        if (count < 0) notice(host, R.string.personal_unavailable);
        else if (count > 0) Toast.makeText(host,
                host.getResources().getQuantityString(R.plurals.personal_skipped, count, count), Toast.LENGTH_SHORT).show();
    }
}
