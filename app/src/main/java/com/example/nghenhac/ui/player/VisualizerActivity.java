package com.example.nghenhac.ui.player;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.SeekBar;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivityVisualizerBinding;
import com.example.nghenhac.playback.nativeaudio.PlaybackTools;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class VisualizerActivity extends AppCompatActivity implements PlaybackTools.SignalObserver {
    private ActivityVisualizerBinding binding;
    private MusicApplication app;
    private String identifier;
    private boolean started, scrubbing;
    private int mode;
    private static final int[] MODES = {R.string.visual_spectrum, R.string.visual_wave, R.string.visual_circle};

    private final androidx.activity.result.ActivityResultLauncher<String> requestPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> usePermission());

    public static void open(AppCompatActivity context) {
        context.startActivity(new Intent(context, VisualizerActivity.class));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityVisualizerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        app = MusicApplication.from(this);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        mode = Math.max(0, Math.min(2, getPreferences(MODE_PRIVATE).getInt("mode", 0)));
        for (int i = 0; i < MODES.length; i++) {
            int value = i;
            Ui.choice(binding.modes, getString(MODES[i]), mode == i, () -> choose(value));
        }
        choose(mode);
        binding.permission.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.visual_permission_title).setMessage(R.string.visual_permission_message)
                .setNegativeButton(R.string.cancel_action, null)
                .setPositiveButton(R.string.visual_permission_button,
                        (dialog, id) -> requestPermission.launch(Manifest.permission.RECORD_AUDIO)).show());
        binding.previous.setOnClickListener(v -> app.playback.previous());
        binding.next.setOnClickListener(v -> app.playback.next());
        binding.toggle.setOnClickListener(v -> app.playback.toggle());
        binding.seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar bar) { scrubbing = true; }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                scrubbing = false;
                app.playback.seekInItem(identifier, bar.getProgress());
            }
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && !scrubbing) app.playback.seekInItem(identifier, progress);
            }
        });
        app.playback.state().observe(this, playback -> {
            var item = playback.item;
            boolean local = QueueMedia.trackKey(item) != null;
            String id = local ? item.mediaId : null;
            if (!java.util.Objects.equals(identifier, id)) {
                identifier = id;
                var metadata = local ? item.mediaMetadata : null;
                binding.trackTitle.setText(Ui.or(this, metadata == null ? null : metadata.title, R.string.audio_empty));
                binding.artist.setText(metadata == null ? "" : Ui.or(this, metadata.artist, R.string.unknown_artist));
                Ui.cover(binding.artwork, metadata == null || metadata.artworkUri == null ? null : metadata.artworkUri.toString(),
                        local ? QueueMedia.uri(item) : null);
                if (id != null && started && hasPermission()) app.playbackTools.startSignal(this);
            }
            binding.previous.setEnabled(local && playback.hasPrevious);
            binding.next.setEnabled(local && playback.hasNext);
            binding.toggle.setEnabled(local);
            binding.toggle.setImageResource(playback.willPlay ? R.drawable.ic_pause : R.drawable.ic_play);
            binding.toggle.setContentDescription(getString(playback.willPlay ? R.string.pause : R.string.play));
            binding.seek.setEnabled(local && playback.canSeek && playback.durationMs > 0);
            if (!scrubbing) {
                binding.seek.setMax((int) Math.min(Integer.MAX_VALUE, Math.max(0, playback.durationMs)));
                binding.seek.setProgress((int) Math.min(Integer.MAX_VALUE, Math.max(0, playback.positionMs)));
            }
            binding.time.setText(getString(R.string.audio_time, Ui.time(this, playback.positionMs),
                    Ui.time(this, playback.durationMs)));
        });
    }

    private void choose(int value) {
        mode = value;
        getPreferences(MODE_PRIVATE).edit().putInt("mode", value).apply();
        binding.signal.setMode(value);
        binding.artwork.setVisibility(mode == 2 ? View.VISIBLE : View.GONE);
    }

    private boolean hasPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void usePermission() {
        boolean granted = hasPermission();
        binding.permission.setVisibility(granted ? View.GONE : View.VISIBLE);
        if (!granted) binding.status.setText(R.string.visual_permission_missing);
        else if (started) app.playbackTools.startSignal(this);
    }

    @Override public void status(PlaybackTools.CaptureStatus status) {
        if (!started || !hasPermission()) return;
        binding.signal.signalActive(status == PlaybackTools.CaptureStatus.CAPTURING);
        binding.status.setText(status == PlaybackTools.CaptureStatus.CAPTURING ? R.string.visual_active
                : status == PlaybackTools.CaptureStatus.NOT_SUPPORTED ? R.string.visual_unsupported : R.string.visual_waiting);
    }

    @Override public void frame(byte[] samples, int rate, boolean fft) {
        if (started) binding.signal.accept(samples, rate, fft);
    }

    @Override protected void onStart() {
        super.onStart();
        started = true;
        app.playback.connect();
        usePermission();
    }

    @Override protected void onStop() {
        started = false;
        app.playbackTools.stopSignal(this);
        binding.signal.clear();
        app.playback.disconnect();
        super.onStop();
    }
}
