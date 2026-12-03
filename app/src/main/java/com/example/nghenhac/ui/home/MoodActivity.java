package com.example.nghenhac.ui.home;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivityMoodBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.library.PersonalViewModel;
import com.example.nghenhac.ui.library.PlaylistDialogs;
import com.example.nghenhac.ui.player.NativeTrackMenu;

public final class MoodActivity extends AppCompatActivity {
    private TrackAdapter rows;
    private PersonalViewModel personal;

    static void open(Context context, MusicMood mood) {
        context.startActivity(new Intent(context, MoodActivity.class).putExtra(MusicMood.EXTRA, mood.name()));
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        MusicMood mood = MusicMood.valueOf(getIntent().getStringExtra(MusicMood.EXTRA));
        EdgeToEdge.enable(this);
        var binding = ActivityMoodBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setTitle(mood.label);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        var models = new ViewModelProvider(this);
        personal = models.get(PersonalViewModel.class);
        var discovery = models.get(DiscoveryViewModel.class);
        var playback = MusicApplication.from(this).playback;
        new com.example.nghenhac.ui.player.MiniPlayerBar(this, binding.miniPlayer, visible -> {});
        var menu = new NativeTrackMenu(this, binding.getRoot(), this::play);
        rows = new TrackAdapter(this::play, menu);
        menu.follow(rows);
        binding.tracks.setLayoutManager(new LinearLayoutManager(this));
        binding.tracks.setAdapter(rows);
        rows.followPlayback(this, playback);
        playback.notices().observe(this, message -> {
            if (message != null) {
                PlaylistDialogs.notice(this, message);
                playback.notice(null);
            }
        });
        binding.playAll.setOnClickListener(v -> personal.playMixed(this, rows.tracks(), -1, false));
        binding.shuffle.setOnClickListener(v -> personal.playMixed(this, rows.tracks(), -1, true));
        binding.refresh.setOnClickListener(v -> discovery.refresh());
        discovery.state().observe(this, state -> {
            int count = state.rows.size();
            binding.count.setText(count == 0 ? "" : getResources().getQuantityString(R.plurals.mood_tracks, count, count));
            binding.progress.setVisibility(state.loading ? View.VISIBLE : View.GONE);
            binding.actions.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
            binding.refresh.setEnabled(!state.loading);
            int message = state.message;
            if (message == 0 && state.loading && count == 0) message = R.string.home_discover_loading;
            binding.status.setVisibility(message == 0 ? View.GONE : View.VISIBLE);
            if (message != 0) binding.status.setText(message);
            rows.submit(DailyDiscovery.tracks(state.rows), false);
        });
        discovery.start();
    }

    @Override protected void onStart() {
        super.onStart();
        MusicApplication.from(this).playback.connect();
    }

    @Override protected void onStop() {
        MusicApplication.from(this).playback.disconnect();
        super.onStop();
    }

    private void play(MusicTrack track) {
        var tracks = rows.tracks();
        for (int i = 0; i < tracks.size(); i++) {
            if (tracks.get(i).key.equals(track.key)) {
                personal.playMixed(this, tracks, i, false);
                return;
            }
        }
    }
}
