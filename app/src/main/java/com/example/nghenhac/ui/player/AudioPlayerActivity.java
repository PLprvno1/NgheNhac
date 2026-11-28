package com.example.nghenhac.ui.player;

import android.content.Intent;
import android.os.Bundle;
import android.widget.SeekBar;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.Player;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivityAudioPlayerBinding;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.Ui;

import java.util.Objects;

public final class AudioPlayerActivity extends AppCompatActivity {
    private ActivityAudioPlayerBinding binding;
    private NativePlayback controller;
    private String displayedId;
    private boolean dragging;
    private Boolean wasPlaying;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityAudioPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_nav_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        controller = MusicApplication.from(this).playback;
        binding.toggle.setOnClickListener(v -> controller.toggle());
        binding.next.setOnClickListener(v -> controller.next());
        binding.previous.setOnClickListener(v -> controller.previous());
        binding.shuffle.setEnabled(false);
        binding.repeat.setEnabled(false);
        binding.shuffle.setOnClickListener(v -> controller.toggleShuffle());
        binding.repeat.setOnClickListener(v -> controller.cycleRepeat());
        binding.openQueue.setOnClickListener(v -> startActivity(new Intent(this, QueueActivity.class)));
        controller.queue().observe(this, queue -> {
            binding.shuffle.setEnabled(true);
            binding.repeat.setEnabled(true);
            binding.shuffle.setText(queue.shuffle ? R.string.queue_shuffle_on : R.string.queue_shuffle_off);
            binding.repeat.setText(queue.repeat == Player.REPEAT_MODE_ONE ? R.string.queue_repeat_one
                    : queue.repeat == Player.REPEAT_MODE_ALL ? R.string.queue_repeat_all : R.string.queue_repeat_off);
            binding.repeat.setIconResource(queue.repeat == Player.REPEAT_MODE_ONE ? R.drawable.ic_repeat_one
                    : R.drawable.ic_repeat);
        });
        binding.seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar bar) { dragging = true; }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                dragging = false;
                controller.seek(bar.getProgress());
            }
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                binding.time.setText(getString(R.string.audio_time, Ui.time(AudioPlayerActivity.this, progress),
                        Ui.time(AudioPlayerActivity.this, bar.getMax())));
                if (!dragging) controller.seek(progress);
            }
        });
        binding.seek.setEnabled(false);
        binding.toggle.setEnabled(false);
        binding.previous.setEnabled(false);
        binding.next.setEnabled(false);
        Ui.cover(binding.artwork, null, null);
        controller.state().observe(this, this::render);
    }

    private void render(PlaybackState state) {
        var item = state.item;
        String id = item == null ? null : item.mediaId;
        var metadata = item == null ? null : item.mediaMetadata;
        if (!Objects.equals(displayedId, id)) {
            displayedId = id;
            Ui.cover(binding.artwork, metadata == null || metadata.artworkUri == null
                    ? null : metadata.artworkUri.toString(), QueueMedia.uri(item));
        }
        binding.title.setText(Ui.or(this, metadata == null ? null : metadata.title, R.string.audio_empty));
        binding.artist.setText(item == null ? "" : Ui.or(this, metadata.artist, R.string.unknown_artist));
        binding.toggle.setEnabled(item != null);
        binding.toggle.setText(state.willPlay ? R.string.pause : R.string.play);
        binding.toggle.setIconResource(state.willPlay ? R.drawable.ic_pause : R.drawable.ic_play);
        if (wasPlaying != null && wasPlaying != state.willPlay && Ui.motionsEnabled() && hasWindowFocus()) {
            binding.toggle.animate().cancel();
            binding.toggle.setScaleX(0.94f);
            binding.toggle.setScaleY(0.94f);
            binding.toggle.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
        }
        wasPlaying = state.willPlay;
        binding.previous.setEnabled(state.hasPrevious);
        binding.next.setEnabled(state.hasNext);
        binding.seek.setEnabled(state.canSeek && state.durationMs > 0);
        if (!dragging) {
            binding.seek.setMax((int) Math.max(1, Math.min(Integer.MAX_VALUE, state.durationMs)));
            binding.seek.setProgress((int) Math.max(0, Math.min(Integer.MAX_VALUE, state.positionMs)));
            binding.time.setText(getString(R.string.audio_time, Ui.time(this, state.positionMs),
                    Ui.time(this, state.durationMs)));
        }
        binding.error.setText(state.error ? getString(state.errorMessage)
                : state.buffering ? getString(R.string.queue_buffering) : "");
    }

    @Override protected void onStart() { super.onStart(); controller.connect(); }
    @Override protected void onStop() { controller.disconnect(); super.onStop(); }
}
