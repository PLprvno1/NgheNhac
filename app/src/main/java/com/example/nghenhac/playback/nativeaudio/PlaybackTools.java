package com.example.nghenhac.playback.nativeaudio;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public final class PlaybackTools {
    public enum EffectStatus { WAITING, UNAVAILABLE, CONTROLLED_ELSEWHERE, READY }
    public enum CaptureStatus { WAITING, CAPTURING, NOT_SUPPORTED }

    public static final class EqualizerState {
        public final EffectStatus status;
        public final boolean enabled;
        public final int minMb, maxMb;
        public final int[] frequenciesHz, gainsMb;
        public final String preset;
        public final String[] devicePresets;

        EqualizerState(EffectStatus status, boolean enabled, int minMb, int maxMb, int[] frequenciesHz,
                       int[] gainsMb, String preset, String[] devicePresets) {
            this.status = status;
            this.enabled = enabled;
            this.minMb = minMb;
            this.maxMb = maxMb;
            this.frequenciesHz = frequenciesHz;
            this.gainsMb = gainsMb;
            this.preset = preset;
            this.devicePresets = devicePresets;
        }

        static EqualizerState empty(EffectStatus status) {
            return new EqualizerState(status, false, 0, 0, new int[0], new int[0], "Flat", new String[0]);
        }
    }

    public static final class SleepState {
        public final boolean available, endOfItem;
        public final long remainingMs;

        SleepState(boolean available, boolean endOfItem, long remainingMs) {
            this.available = available;
            this.endOfItem = endOfItem;
            this.remainingMs = remainingMs;
        }

        public boolean active() { return endOfItem || remainingMs > 0; }
    }

    public interface SignalObserver {
        void status(CaptureStatus status);
        void frame(byte[] samples, int sampleRateHz, boolean fft);
    }

    final MutableLiveData<EqualizerState> equalizer = new MutableLiveData<>(EqualizerState.empty(EffectStatus.WAITING));
    final MutableLiveData<SleepState> sleep = new MutableLiveData<>(new SleepState(false, false, 0));
    private LocalAudioTools owner;
    private SignalObserver observer;

    public LiveData<EqualizerState> equalizer() { return equalizer; }
    public LiveData<SleepState> sleep() { return sleep; }

    void attach(LocalAudioTools source) {
        owner = source;
        if (observer != null) source.capture(observer);
    }

    void detach(LocalAudioTools source) {
        if (owner != source) return;
        owner = null;
        equalizer.setValue(EqualizerState.empty(EffectStatus.WAITING));
        sleep.setValue(new SleepState(false, false, 0));
        if (observer != null) observer.status(CaptureStatus.WAITING);
    }

    public void equalizerEnabled(boolean value) { if (owner != null) owner.equalizer.enabled(value); }
    public void equalizerPreset(String value) { if (owner != null) owner.equalizer.preset(value); }
    public void equalizerBand(int index, int mb) { if (owner != null) owner.equalizer.band(index, mb); }
    public void resetEqualizer() { if (owner != null) owner.equalizer.reset(); }

    public void startSleepMinutes(int minutes) {
        if (minutes >= 1 && minutes <= 180) startSleepForDuration(minutes * 60_000L);
    }

    void startSleepForDuration(long durationMs) {
        if (owner != null) owner.startSleep(durationMs);
    }

    public void stopAtEndOfItem() { if (owner != null) owner.endOfItem(); }
    public void cancelSleep() { if (owner != null) owner.cancelTimer(); }

    public void startSignal(SignalObserver next) {
        observer = next;
        if (owner == null) next.status(CaptureStatus.WAITING);
        else owner.capture(next);
    }

    public void stopSignal(SignalObserver current) {
        if (observer != current) return;
        observer = null;
        if (owner != null) owner.capture(null);
    }
}
