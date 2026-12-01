package com.example.nghenhac.ui.player;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.SeekBar;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivityEqualizerBinding;
import com.example.nghenhac.databinding.RowEqualizerBandBinding;
import com.example.nghenhac.playback.nativeaudio.EqualizerPresets;
import com.example.nghenhac.playback.nativeaudio.PlaybackTools;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.chip.Chip;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

public final class EqualizerActivity extends AppCompatActivity {
    private ActivityEqualizerBinding binding;
    private MusicApplication app;
    private final ArrayList<RowEqualizerBandBinding> sliders = new ArrayList<>();
    private final HashMap<String, Chip> presets = new HashMap<>();
    private int[] centers = {};
    private int minimum, maximum;
    private boolean rendering;

    public static void open(AppCompatActivity context) {
        context.startActivity(new Intent(context, EqualizerActivity.class));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityEqualizerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        app = MusicApplication.from(this);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.effectEnabled.setOnCheckedChangeListener((button, checked) -> {
            if (!rendering) app.playbackTools.equalizerEnabled(checked);
        });
        for (String preset : EqualizerPresets.names()) addPreset(preset);
        addPreset(EqualizerPresets.CUSTOM);
        binding.reset.setOnClickListener(v -> app.playbackTools.resetEqualizer());
        app.playbackTools.equalizer().observe(this, this::render);
    }

    private String label(String preset) {
        return EqualizerPresets.CUSTOM.equals(preset) ? getString(R.string.equalizer_custom) : preset;
    }

    private void addPreset(String preset) {
        presets.put(preset, Ui.choice(binding.presets, label(preset), false,
                () -> app.playbackTools.equalizerPreset(preset)));
    }

    private void render(PlaybackTools.EqualizerState state) {
        rendering = true;
        boolean ready = state.status == PlaybackTools.EffectStatus.READY;
        binding.effectEnabled.setChecked(state.enabled);
        binding.effectEnabled.setEnabled(ready);
        binding.effectPanel.setVisibility(state.gainsMb.length == 0 ? View.GONE : View.VISIBLE);
        if (ready) binding.status.setText(getResources().getQuantityString(R.plurals.equalizer_range,
                state.gainsMb.length, state.gainsMb.length, db(state.minMb), db(state.maxMb)));
        else binding.status.setText(state.status == PlaybackTools.EffectStatus.WAITING ? R.string.equalizer_waiting
                : state.status == PlaybackTools.EffectStatus.CONTROLLED_ELSEWHERE ? R.string.equalizer_busy : R.string.equalizer_unavailable);
        binding.presetName.setText(getString(R.string.equalizer_preset, label(state.preset)));
        Chip selected = presets.get(state.preset);
        if (selected != null) binding.presets.check(selected.getId());
        for (Chip chip : presets.values()) chip.setEnabled(ready);
        binding.reset.setEnabled(ready);
        binding.nativePresets.setVisibility(state.devicePresets.length == 0 ? View.GONE : View.VISIBLE);
        binding.nativePresets.setText(getString(R.string.equalizer_native, String.join(", ", state.devicePresets)));
        binding.curve.show(state);
        if (!Arrays.equals(centers, state.frequenciesHz) || minimum != state.minMb || maximum != state.maxMb) {
            centers = state.frequenciesHz;
            minimum = state.minMb;
            maximum = state.maxMb;
            buildBands();
        }
        for (int i = 0; i < sliders.size(); i++) {
            var slider = sliders.get(i);
            slider.gain.setEnabled(ready);
            slider.gain.setProgress(state.gainsMb[i] - minimum);
            slider.level.setText(db(state.gainsMb[i]));
            slider.gain.setContentDescription(getString(R.string.equalizer_band_info,
                    slider.frequency.getText(), slider.level.getText()));
        }
        rendering = false;
    }

    private void buildBands() {
        binding.bands.removeAllViews();
        sliders.clear();
        NumberFormat format = NumberFormat.getNumberInstance();
        format.setMaximumFractionDigits(2);
        for (int i = 0; i < centers.length; i++) {
            int band = i;
            int hz = centers[i];
            var row = RowEqualizerBandBinding.inflate(getLayoutInflater(), binding.bands, false);
            row.frequency.setText(getString(hz >= 1000 ? R.string.equalizer_khz : R.string.equalizer_hz,
                    format.format(hz >= 1000 ? hz / 1000.0 : hz)));
            row.gain.setMax(maximum - minimum);
            row.gain.setKeyProgressIncrement(50);
            row.gain.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                boolean dragging;
                @Override public void onStartTrackingTouch(SeekBar seekBar) { dragging = true; }
                @Override public void onStopTrackingTouch(SeekBar seekBar) {
                    dragging = false;
                    app.playbackTools.equalizerBand(band, minimum + seekBar.getProgress());
                }
                @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean user) {
                    if (!user || rendering) return;
                    if (dragging) row.level.setText(db(minimum + progress));
                    else app.playbackTools.equalizerBand(band, minimum + progress);
                }
            });
            binding.bands.addView(row.getRoot());
            sliders.add(row);
        }
    }

    private String db(int mb) { return getString(R.string.equalizer_db, mb / 100f); }
    @Override protected void onStart() { super.onStart(); app.playback.connect(); }
    @Override protected void onStop() { app.playback.disconnect(); super.onStop(); }
}
