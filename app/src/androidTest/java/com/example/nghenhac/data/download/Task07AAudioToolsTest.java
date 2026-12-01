package com.example.nghenhac.data.download;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.SystemClock;
import android.util.Log;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.playback.nativeaudio.PlaybackTools;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task07AAudioToolsTest {
    @Test public void downloadedTrackUsesTheCurrentSessionToolsAndNaturalBoundary() {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task07aDownload")));
        var app = MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
        var track = app.downloads.asLocal(app.database.downloads().bySource("LICENSED:bwv846"));
        assertNotNull(track);
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            run(() -> app.playback.play(List.of(track), track));
            await(() -> read(() -> app.playback.state().getValue()).playing);
            var playback = read(() -> app.playback.state().getValue());
            String entry = playback.item.mediaId;
            assertTrue(playback.durationMs > 240_000);
            var tools = app.playbackTools;
            await(() -> read(() -> tools.equalizer().getValue()).status == PlaybackTools.EffectStatus.READY);
            assertEquals(5, read(() -> tools.equalizer().getValue()).gainsMb.length);

            assertEquals(PackageManager.PERMISSION_GRANTED, app.checkSelfPermission(Manifest.permission.RECORD_AUDIO));
            {
                var peak = new AtomicInteger();
                var observer = new PlaybackTools.SignalObserver() {
                    @Override public void status(PlaybackTools.CaptureStatus status) {}
                    @Override public void frame(byte[] samples, int sampleRate, boolean fft) {
                        if (fft) {
                            for (byte value : samples) peak.accumulateAndGet(Math.abs(value), Math::max);
                        }
                    }
                };
                run(() -> {
                    app.playback.seekInItem(entry, 190_000);
                    tools.startSignal(observer);
                });
                await(() -> peak.get() >= 2);
                Log.i("Task07AAudio", "Downloaded MP3 FFT peak " + peak.get());
                run(() -> tools.stopSignal(observer));
            }

            long end = playback.durationMs - 1200;
            run(() -> {
                tools.stopAtEndOfItem();
                app.playback.seekInItem(entry, end);
            });
            await(() -> {
                var state = read(() -> app.playback.state().getValue());
                return !state.willPlay && state.positionMs >= end && !read(() -> tools.sleep().getValue()).active();
            });
            assertEquals(entry, read(() -> app.playback.state().getValue()).item.mediaId);
            Log.i("Task07AAudio", "Equalizer session and natural-end Sleep Timer verified on the downloaded MP3");
        }
    }

    private static void run(Runnable action) { InstrumentationRegistry.getInstrumentation().runOnMainSync(action); }
    private static <T> T read(Supplier<T> query) {
        var result = new AtomicReference<T>();
        run(() -> result.set(query.get()));
        return result.get();
    }
    private static void await(BooleanSupplier condition) {
        long deadline = SystemClock.elapsedRealtime() + 10_000;
        while (!condition.getAsBoolean() && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(60);
        assertTrue(condition.getAsBoolean());
    }
}

