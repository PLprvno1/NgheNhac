package com.example.nghenhac.ui.library;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.LibraryRows;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.databinding.ActivityListeningHistoryBinding;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

public final class ListeningHistoryActivity extends AppCompatActivity {
    private ActivityListeningHistoryBinding binding;
    private MusicApplication app;
    private PersonalViewModel model;
    private PersonalRows rows;
    private List<LibraryRows.History> all = List.of();
    private final HashMap<String, LibraryRows.History> visible = new HashMap<>();
    private int filter;
    private int[] groups;

    public static void open(AppCompatActivity host) {
        host.startActivity(new Intent(host, ListeningHistoryActivity.class));
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        EdgeToEdge.enable(this);
        binding = ActivityListeningHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        app = MusicApplication.from(this);
        model = new ViewModelProvider(this).get(PersonalViewModel.class);
        if (saved != null) filter = saved.getInt("filter");
        groups = new int[]{R.string.personal_history_today, R.string.personal_history_yesterday,
                R.string.personal_history_week, R.string.personal_history_older};
        var menu = binding.toolbar.getMenu();
        var filters = menu.addSubMenu(R.string.personal_filter);
        filters.add(1, 0, 0, R.string.personal_all).setCheckable(true).setChecked(filter == 0)
                .setOnMenuItemClickListener(item -> { filter = 0; render(); return true; });
        for (int group : groups) filters.add(1, group, 0, group).setCheckable(true).setChecked(filter == group)
                .setOnMenuItemClickListener(item -> { filter = group; render(); return true; });
        filters.setGroupCheckable(1, true, true);
        menu.add(R.string.personal_history_clear).setOnMenuItemClickListener(item -> {
            confirm(R.string.personal_history_clear_confirm, () -> app.personal.clearHistory());
            return true;
        });
        rows = new PersonalRows(this::play, this::menu);
        binding.entries.setLayoutManager(new LinearLayoutManager(this));
        binding.entries.setAdapter(rows);
        app.personal.history().observe(this, entries -> { all = entries; render(); });
    }

    private void render() {
        Calendar date = Calendar.getInstance();
        date.set(Calendar.HOUR_OF_DAY, 0);
        date.set(Calendar.MINUTE, 0);
        date.set(Calendar.SECOND, 0);
        date.set(Calendar.MILLISECOND, 0);
        long today = date.getTimeInMillis();
        date.add(Calendar.DATE, -1);
        long yesterday = date.getTimeInMillis();
        date.add(Calendar.DATE, -5);
        long week = date.getTimeInMillis();
        var list = new ArrayList<PersonalRows.Row>();
        visible.clear();
        int previous = -1;
        for (var entry : all) {
            int group = groups[entry.whenAt >= today ? 0 : entry.whenAt >= yesterday ? 1 : entry.whenAt >= week ? 2 : 3];
            if (filter != 0 && filter != group) continue;
            if (previous != group) {
                var divider = new PersonalRows.Row("heading:" + group, getString(group), null);
                divider.heading = true;
                list.add(divider);
                previous = group;
            }
            var track = com.example.nghenhac.data.repository.TrackRows.restored(entry.track);
            if (track == null) continue;
            boolean soundCloud = track.key.source == com.example.nghenhac.domain.model.MusicSource.SOUNDCLOUD;
            String text = Ui.or(this, track.artistOrChannel, R.string.unknown_artist) + " · "
                    + getString(soundCloud ? R.string.sc_source : R.string.local_label)
                    + "\n" + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT)
                        .format(new Date(entry.whenAt));
            if (entry.listened != null) text += " · " + (entry.listened < 1000
                    ? getString(R.string.personal_history_under_second)
                    : getString(R.string.personal_history_listened, Ui.time(this, entry.listened)));
            list.add(new PersonalRows.Row(entry.id, track.title, text).track(track));
            visible.put(entry.id, entry);
        }
        rows.submit(list, false);
        binding.empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        binding.empty.setText(all.isEmpty() ? R.string.personal_history_empty : R.string.personal_no_results);
    }

    private void play(PersonalRows.Row row) {
        model.playMixed(this, List.of(row.track), 0, false);
    }

    private void menu(View anchor, PersonalRows.Row row) {
        var entry = visible.get(row.id);
        if (entry == null) return;
        var menu = new PopupMenu(this, anchor);
        menu.getMenu().add(R.string.queue_play_now).setOnMenuItemClickListener(item -> { play(row); return true; });
        menu.getMenu().add(R.string.personal_add_playlist).setOnMenuItemClickListener(item -> {
            PlaylistDialogs.add(this, row.track); return true;
        });
        menu.getMenu().add(R.string.personal_history_remove).setOnMenuItemClickListener(item -> {
            confirm(R.string.personal_history_remove_confirm,
                    () -> app.personal.removeHistory(entry.id, entry.track.trackKey));
            return true;
        });
        model.run(() -> app.repository.favoriteNow(entry.track.trackKey), favorite -> {
            if (!anchor.isAttachedToWindow()) return;
            if (favorite != null) menu.getMenu().add(favorite ? R.string.favorite_remove : R.string.favorite_add)
                    .setOnMenuItemClickListener(item -> {
                        model.run(() -> { app.repository.setFavorite(row.track, !favorite); return true; }, success -> {
                            if (success == null) PlaylistDialogs.notice(this, R.string.personal_error);
                        });
                        return true;
                    });
            menu.show();
        });
    }

    private void confirm(int message, Runnable action) {
        new MaterialAlertDialogBuilder(this).setMessage(message).setNegativeButton(R.string.cancel_action, null)
                .setPositiveButton(R.string.personal_confirm_delete, (d, which) -> model.run(() -> {
                    action.run(); return true;
                }, success -> { if (success == null) PlaylistDialogs.notice(this, R.string.personal_error); })).show();
    }

    @Override protected void onSaveInstanceState(Bundle saved) {
        saved.putInt("filter", filter);
        super.onSaveInstanceState(saved);
    }

    @Override protected void onStart() { super.onStart(); app.playback.connect(); }
    @Override protected void onStop() { app.playback.disconnect(); super.onStop(); }
}
