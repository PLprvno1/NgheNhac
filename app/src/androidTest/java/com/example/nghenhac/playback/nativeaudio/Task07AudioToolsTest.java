package com.example.nghenhac.playback.nativeaudio;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.audiofx.AudioEffect;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.media3.common.Player;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.domain.model.MusicTrack;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public class Task07AudioToolsTest {
    private static final String TAG = "Task07Audio";
    private final MusicApplication app = MusicApplication.from(
            InstrumentationRegistry.getInstrumentation().getTargetContext());
    private final NativePlayback playback = app.playback;
    private final PlaybackTools tools = app.playbackTools;
    private MusicTrack signal;
    private MusicTrack next;

    @Before public void readFixtures() {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task07Fixtures")));
        List<MusicTrack> tracks = new LocalMusicProvider(app).scan();
        signal = tracks.stream().filter(track -> track.title.equals("07-Signal-Test")).findFirst().orElseThrow();
        next = tracks.stream().filter(track -> track.title.startsWith("05B A")).findFirst().orElseThrow();
    }

    @Test public void wallTimeAndNaturalMediaBoundaryUseTheExistingService() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            start();
            String id = state().item.mediaId;
            main(() -> playback.setSpeed(id, 2f));
            await("2x playback", () -> state().speed == 2f);
            main(() -> tools.startSleepForDuration(2400));
            SystemClock.sleep(700);
            assertTrue(state().playing);
            main(playback::toggle);
            await("manual pause", () -> !state().willPlay);
            assertTrue(sleep().active());
            main(playback::toggle);
            await("resumed", () -> state().playing);
            await("wall timer pauses", () -> !sleep().active() && !state().willPlay);
            assertEquals(id, state().item.mediaId);
            assertTrue(state().positionMs > 1000);
            main(() -> { playback.setSpeed(id, 1f); tools.startSleepForDuration(5000); });
            main(tools::cancelSleep);
            assertFalse(sleep().active());

            for (int repeat : new int[]{Player.REPEAT_MODE_ONE, Player.REPEAT_MODE_OFF}) {
                repeat(repeat);
                long end = state().durationMs - 1200;
                main(() -> playback.seekInItem(id, end));
                await("seek near end", () -> state().positionMs >= end - 150);
                main(tools::stopAtEndOfItem);
                assertTrue(sleep().endOfItem);
                main(playback::toggle);
                await("natural boundary paused", () -> !sleep().active() && !state().willPlay);
                assertEquals(id, state().item.mediaId);
                assertTrue("Stopped at the end of this item", state().positionMs >= end);
            }
            main(() -> playback.seekInItem(id, 4000));
            await("mid-item position", () -> state().positionMs == 4000);
            main(tools::stopAtEndOfItem);
            main(playback::next);
            await("manual Next cancels", () -> !sleep().active() && !state().item.mediaId.equals(id));
            Object embedded = new Object();
            main(() -> tools.startSleepForDuration(5000));
            assertTrue(sleep().active());
            main(() -> playback.enterEmbeddedPlayback(embedded, () -> {}));
            await("external source cancels", () -> !sleep().active() && !sleep().available);
            main(() -> playback.leaveEmbeddedPlayback(embedded));
            assertFalse(state().willPlay);
            Log.i(TAG, "2x wall timer, pause/resume, multi-item natural end, Repeat One, Next and source ownership checked");
        }
    }

    @Test public void usePlatformEffectAndMeasurePlaybackSamples() {
        assertEquals(PackageManager.PERMISSION_GRANTED, app.checkSelfPermission(Manifest.permission.RECORD_AUDIO));
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            start();
            var actual = eq();
            boolean bass = Arrays.stream(AudioEffect.queryEffects())
                    .anyMatch(effect -> AudioEffect.EFFECT_TYPE_BASS_BOOST.equals(effect.type));
            Log.i(TAG, "effect=" + actual.status + " bands=" + actual.frequenciesHz.length
                    + " gainMb=" + actual.minMb + ".." + actual.maxMb + " bassBoostAdvertised=" + bass);
            if (actual.status == PlaybackTools.EffectStatus.READY) {
                main(() -> { tools.equalizerEnabled(true); tools.equalizerPreset("EDM"); });
                assertTrue(eq().enabled);
                assertEquals("EDM", eq().preset);
                int high = eq().maxMb;
                main(() -> tools.equalizerBand(0, high));
                assertEquals(high, eq().gainsMb[0]);
                main(tools::resetEqualizer);
            }
            Samples samples = new Samples();
            main(() -> tools.startSignal(samples));
            await("platform capture outcome", () -> samples.status != PlaybackTools.CaptureStatus.WAITING);
            Log.i(TAG, "capture=" + samples.status);
            if (samples.status == PlaybackTools.CaptureStatus.CAPTURING) {
                String id = state().item.mediaId;
                verifySignal(samples, id, 4000, 220);
                verifySignal(samples, id, 19000, 1760);
                main(() -> playback.seekInItem(id, 34000));
                SystemClock.sleep(1300);
                assertTrue("Silent fixture segment is quiet", samples.wavePeak <= 2 && samples.power <= 4);
                main(playback::toggle);
                await("no capture while paused", () -> samples.status == PlaybackTools.CaptureStatus.WAITING);
                int pausedFrames = samples.frames;
                long pausedPosition = state().positionMs;
                SystemClock.sleep(250);
                assertEquals(pausedFrames, samples.frames);
                main(playback::toggle);
                await("capture resumes at the same occurrence",
                        () -> samples.status == PlaybackTools.CaptureStatus.CAPTURING && samples.frames > pausedFrames);
                assertEquals(id, state().item.mediaId);
                assertTrue(state().positionMs >= pausedPosition - 250);
                main(() -> tools.stopSignal(samples));
                int departedFrames = samples.frames;
                SystemClock.sleep(250);
                assertEquals(departedFrames, samples.frames);
                Log.i(TAG, "Distinct FFT peaks, silence, capture release on Pause and leave, Resume retains position");
            }
            main(() -> tools.stopSignal(samples));
        }
    }

    private void verifySignal(Samples samples, String id, long seek, int target) {
        main(() -> playback.seekInItem(id, seek));
        await("live FFT near " + target + "Hz", () -> Math.abs(samples.frequency - target) <= 100
                && samples.power > 4 && samples.wavePeak > 2);
        Log.i(TAG, "targetHz=" + target + " fftPeakHz=" + samples.frequency
                + " fftPower=" + samples.power + " waveformPeak=" + samples.wavePeak);
    }

    private static final class Samples implements PlaybackTools.SignalObserver {
        volatile PlaybackTools.CaptureStatus status = PlaybackTools.CaptureStatus.WAITING;
        volatile int frames, wavePeak, frequency, power;
        public void status(PlaybackTools.CaptureStatus value) { status = value; }
        public void frame(byte[] samples, int rate, boolean fft) {
            frames++;
            int peak = 0;
            int bin = 0;
            if (fft) {
                for (int i = 2; i + 1 < samples.length; i += 2) {
                    int magnitude = samples[i] * samples[i] + samples[i + 1] * samples[i + 1];
                    if (magnitude > peak) { peak = magnitude; bin = i / 2; }
                }
                frequency = bin * rate / samples.length;
                power = peak;
            } else {
                for (byte sample : samples) peak = Math.max(peak, Math.abs((sample & 255) - 128));
                wavePeak = peak;
            }
        }
    }

    private void start() {
        await("controller", () -> get(() -> playback.queue().getValue()) != null);
        if (get(() -> playback.queue().getValue().shuffle)) {
            main(playback::toggleShuffle);
            await("shuffle off", () -> !get(() -> playback.queue().getValue().shuffle));
        }
        repeat(Player.REPEAT_MODE_OFF);
        main(() -> playback.play(List.of(signal, next), signal));
        await("local fixture playing", () -> state().playing && state().durationMs == 45000);
        main(() -> playback.setSpeed(state().item.mediaId, 1f));
    }

    private void repeat(int wanted) {
        for (int i = 0; i < 3 && currentRepeat() != wanted; i++) {
            int previous = currentRepeat();
            main(playback::cycleRepeat);
            await("repeat changed", () -> currentRepeat() != previous);
        }
        assertEquals(wanted, currentRepeat());
    }

    private int currentRepeat() { return get(() -> playback.queue().getValue().repeat); }
    private PlaybackState state() { return get(() -> playback.state().getValue()); }
    private PlaybackTools.SleepState sleep() { return get(() -> tools.sleep().getValue()); }
    private PlaybackTools.EqualizerState eq() { return get(() -> tools.equalizer().getValue()); }
    private static void main(Runnable action) { InstrumentationRegistry.getInstrumentation().runOnMainSync(action); }
    private static <T> T get(Supplier<T> query) {
        if (Looper.myLooper() == Looper.getMainLooper()) return query.get();
        AtomicReference<T> result = new AtomicReference<>();
        main(() -> result.set(query.get()));
        return result.get();
    }
    private static void await(String label, BooleanSupplier test) {
        long end = SystemClock.elapsedRealtime() + 9000;
        while (!test.getAsBoolean() && SystemClock.elapsedRealtime() < end) SystemClock.sleep(60);
        assertTrue(label, test.getAsBoolean());
    }
}
