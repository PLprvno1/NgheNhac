package com.example.nghenhac.playback.nativeaudio;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.Equalizer;

import com.example.nghenhac.playback.nativeaudio.PlaybackTools.EffectStatus;
import com.example.nghenhac.playback.nativeaudio.PlaybackTools.EqualizerState;

import java.util.TreeMap;
import java.util.function.Consumer;

final class SessionEqualizer {
    private final SharedPreferences prefs;
    private final Consumer<EqualizerState> output;
    private Equalizer effect;
    private int session;
    private String preset;
    private boolean wanted;
    private int[] customFrequencies = new int[0], customLevels = new int[0];

    SessionEqualizer(Context context, Consumer<EqualizerState> output) {
        prefs = context.getSharedPreferences("local_equalizer", Context.MODE_PRIVATE);
        this.output = output;
        preset = prefs.getString("preset", "Flat");
        wanted = prefs.getBoolean("enabled", false);
        readCustom(prefs.getString("custom", ""));
    }

    void session(int next) {
        if (session == next) return;
        release();
        session = next;
        if (next <= 0) {
            output.accept(EqualizerState.empty(EffectStatus.WAITING));
            return;
        }
        try {
            effect = new Equalizer(0, next);
            if (effect.getNumberOfBands() == 0) { unsupported(); return; }
            effect.setControlStatusListener((fx, control) -> {
                if (fx != effect) return;
                update(control ? this::apply : () -> {});
            });
            effect.setEnableStatusListener((fx, enabled) -> {
                if (fx == effect) update(() -> {});
            });
            update(this::apply);
        } catch (RuntimeException failure) { unsupported(); }
    }

    void enabled(boolean value) {
        change(() -> {
            wanted = value;
            apply();
            if (effect.getEnabled() == wanted) persist();
        });
    }

    void preset(String value) {
        if (EqualizerPresets.values(value) == null && !EqualizerPresets.CUSTOM.equals(value)) return;
        change(() -> {
            if (EqualizerPresets.CUSTOM.equals(value) && customFrequencies.length == 0) rememberActual();
            preset = value;
            apply();
            persist();
        });
    }

    void band(int index, int gain) {
        change(() -> {
            if (index < 0 || index >= effect.getNumberOfBands()) return;
            short[] range = effect.getBandLevelRange();
            effect.setBandLevel((short) index, (short) EqualizerPresets.clamp(gain, range[0], range[1]));
            preset = EqualizerPresets.CUSTOM;
            rememberActual();
            persist();
        });
    }

    void reset() {
        change(() -> {
            wanted = false;
            preset = "Flat";
            customFrequencies = new int[0];
            customLevels = new int[0];
            apply();
            persist();
        });
    }

    private void change(Runnable action) {
        if (effect == null) return;
        update(() -> { if (effect.hasControl()) action.run(); });
    }

    private void update(Runnable action) {
        try {
            action.run();
            short[] range = effect.getBandLevelRange();
            int count = effect.getNumberOfBands();
            int[] centers = new int[count], gains = new int[count];
            for (short i = 0; i < count; i++) {
                centers[i] = Math.max(1, effect.getCenterFreq(i) / 1000);
                gains[i] = effect.getBandLevel(i);
            }
            String[] nativePresets = new String[effect.getNumberOfPresets()];
            for (short i = 0; i < nativePresets.length; i++) {
                String name = effect.getPresetName(i);
                int terminator = name.indexOf(0);
                nativePresets[i] = (terminator < 0 ? name : name.substring(0, terminator)).trim();
            }
            output.accept(new EqualizerState(effect.hasControl() ? EffectStatus.READY : EffectStatus.CONTROLLED_ELSEWHERE,
                    effect.getEnabled(), range[0], range[1], centers, gains, preset, nativePresets));
        } catch (RuntimeException failure) { unsupported(); }
    }

    private void apply() {
        if (!effect.hasControl()) return;
        int[] frequencies = EqualizerPresets.ANCHORS;
        int[] levels = EqualizerPresets.values(preset);
        if (levels == null && customFrequencies.length > 0) {
            frequencies = customFrequencies;
            levels = customLevels;
        } else if (levels == null) {
            preset = "Flat";
            levels = EqualizerPresets.values(preset);
        }
        short[] range = effect.getBandLevelRange();
        for (short i = 0; i < effect.getNumberOfBands(); i++) {
            int gain = EqualizerPresets.at(effect.getCenterFreq(i) / 1000, frequencies, levels);
            effect.setBandLevel(i, (short) EqualizerPresets.clamp(gain, range[0], range[1]));
        }
        int status = effect.setEnabled(wanted);
        if (status != AudioEffect.SUCCESS && effect.getEnabled() != wanted) {
            wanted = effect.getEnabled();
        }
    }

    private void rememberActual() {
        var curve = new TreeMap<Integer, Integer>();
        for (short i = 0; i < effect.getNumberOfBands(); i++) {
            curve.put(Math.max(1, effect.getCenterFreq(i) / 1000), (int) effect.getBandLevel(i));
        }
        setCustom(curve);
    }

    private void readCustom(String content) {
        var curve = new TreeMap<Integer, Integer>();
        for (String row : content.split(";")) {
            String[] pair = row.split(":");
            if (pair.length != 2) continue;
            try {
                int center = Integer.parseInt(pair[0]), gain = Integer.parseInt(pair[1]);
                if (center > 0) curve.put(center, gain);
            } catch (NumberFormatException ignored) {}
        }
        setCustom(curve);
    }

    private void setCustom(TreeMap<Integer, Integer> curve) {
        customFrequencies = new int[curve.size()];
        customLevels = new int[curve.size()];
        int i = 0;
        for (var entry : curve.entrySet()) {
            customFrequencies[i] = entry.getKey();
            customLevels[i++] = entry.getValue();
        }
    }

    private void persist() {
        var curve = new StringBuilder();
        for (int i = 0; i < customFrequencies.length; i++)
            curve.append(customFrequencies[i]).append(':').append(customLevels[i]).append(';');
        prefs.edit().putBoolean("enabled", wanted).putString("preset", preset)
                .putString("custom", curve.toString()).apply();
    }

    private void unsupported() {
        release();
        output.accept(EqualizerState.empty(EffectStatus.UNAVAILABLE));
    }

    void release() {
        if (effect == null) return;
        Equalizer old = effect;
        effect = null;
        old.release();
    }
}
