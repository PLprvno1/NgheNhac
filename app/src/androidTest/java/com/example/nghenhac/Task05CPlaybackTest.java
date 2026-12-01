package com.example.nghenhac;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.OptIn;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.ui.player.LyricsActivity;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Run on the lab emulator with the synthetic A/B and tone fixtures from TASK 05B. */
@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion = 26)
@OptIn(markerClass = UnstableApi.class)
public class Task05CPlaybackTest {
    private static final String TAG = "Task05CPlayback";
    private final MusicApplication app = MusicApplication.from(
            InstrumentationRegistry.getInstrumentation().getTargetContext());
    private final NativePlayback playback = app.playback;
    private MusicTrack a, b, noLyrics;

    @Before public void loadFixtures() {
        assumeTrue("Enable task05cFixtures on the emulator with the TASK 05B synthetic fixtures",
                "true".equals(InstrumentationRegistry.getArguments().getString("task05cFixtures")));
        var tracks = new LocalMusicProvider(app).scan();
        a = named(tracks, "05B A");
        b = named(tracks, "05B B");
        noLyrics = named(tracks, "TASK04B-Local-Tone");
    }

    @Test public void actualSpeedRelativeSeekAndAudioFocus() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            setup(a);
            String id = state().item.mediaId;
            main(() -> playback.setSpeed(id, .75f));
            await("actual playback parameters .75x", () -> state().speed == .75f && state().playing);
            long first = position(id);
            SystemClock.sleep(950);
            long slow = position(id) - first;
            main(() -> playback.setSpeed(id, 1.5f));
            await("actual playback parameters 1.5x", () -> state().speed == 1.5f && state().playing);
            first = position(id);
            SystemClock.sleep(950);
            long fast = position(id) - first;
            assertTrue("Measured content clock should advance faster: " + slow + " / " + fast, fast > slow + 300);
            Log.i(TAG, "actual content advance at 0.75x and 1.5x (ms): " + slow + ", " + fast);
            main(playback::toggle);
            await("paused", () -> !state().willPlay);
            main(() -> playback.seekInItem(id, 3_000));
            await("seek to 3s", () -> Math.abs(state().positionMs - 3_000) < 200);
            main(() -> playback.skipBy(id, -10_000));
            await("clamp start", () -> state().positionMs == 0);
            main(() -> playback.skipBy(id, 10_000));
            await("relative +10s", () -> state().positionMs == 10_000);
            main(playback::next);
            await("B selected", () -> at(b));
            String nextId = state().item.mediaId;
            assertEquals(1.5f, state().speed, 0f);
            main(() -> playback.skipBy(id, 10_000));
            SystemClock.sleep(200);
            assertEquals("Ignored stale seek for A", 0, position(nextId));
            main(() -> playback.setSpeed(nextId, 1f));
            main(playback::toggle);
            await("playing at 1.0x", () -> state().playing && state().speed == 1f);

            var audio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
            assertNotNull(audio);
            focus(audio, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT, true);
            await("resumed after transient focus", () -> state().playing);
            focus(audio, AudioManager.AUDIOFOCUS_GAIN, false);
            assertFalse(state().playing);
            Log.i(TAG, "Seek, stale ID, speed reset and transient/permanent focus verified");
        }
    }

    @Test public void lyricsAtSpeedRepeatEndAndRotate() {
        try (ActivityScenario<LyricsActivity> scenario = ActivityScenario.launch(LyricsActivity.class)) {
            setup(a);
            String id = state().item.mediaId;
            await("A lyrics", () -> screen(scenario, activity -> text(activity, R.id.lyrics_mode).contains("+0.5")));
            main(() -> playback.setSpeed(id, 1.5f));
            main(() -> playback.skipBy(id, 10_000));
            await("highlight after +10 at 1.5", () -> highlighted(scenario, "Ánh sáng trên cửa sổ")
                    || highlighted(scenario, "Bước chân qua sân"));
            main(playback::toggle);
            await("paused for rotate", () -> !state().willPlay);
            long before = position(id);
            scenario.onActivity(value -> value.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            await("landscape and saved lyrics", () -> screen(scenario, activity ->
                    activity.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE
                            && text(activity, R.id.lyrics_mode).contains("+0.5")
                            && text(activity, R.id.playback_speed).equals("1.5x")));
            assertTrue(Math.abs(position(id) - before) < 150);
            scenario.onActivity(value -> value.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            await("portrait", () -> screen(scenario, activity -> activity.getResources()
                    .getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT));
            setRepeat(Player.REPEAT_MODE_ONE);
            long end = state().durationMs - 900;
            assertTrue(get(() -> playback.seekInItem(id, end)));
            await("paused seek reached near end", () -> position(id) >= end - 200);
            main(playback::toggle);
            await("Repeat One engine loops", () -> state().playing && position(id) >= 0 && position(id) < 3000);
            await("Repeat One first lyric highlighted", () -> highlighted(scenario, "Tín hiệu bắt đầu"));
            setRepeat(Player.REPEAT_MODE_OFF);
            main(() -> playback.seekInItem(id, playback.state().getValue().durationMs - 900));
            await("EOS A to B with TXT", () -> at(b) && screen(scenario, activity ->
                    text(activity, R.id.lyrics_mode).equals(activity.getString(R.string.lyrics_plain_label))));
            assertEquals(1.5f, state().speed, 0f);
            String bId = state().item.mediaId;
            main(() -> playback.seekInItem(bId, playback.state().getValue().durationMs - 900));
            await("EOS B to track without lyrics", () -> at(noLyrics) && screen(scenario, activity ->
                    text(activity, R.id.lyrics_status).equals(activity.getString(R.string.lyrics_missing))));
            main(playback::toggle);
            Log.i(TAG, "Lyrics speed, +10, rotation with position, Repeat One and EOS verified");
        }
    }

    private void focus(AudioManager audio, int gain, boolean transientLoss) {
        var request = new AudioFocusRequest.Builder(gain).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).build()).setOnAudioFocusChangeListener(change -> {}).build();
        assertEquals(AudioManager.AUDIOFOCUS_REQUEST_GRANTED, audio.requestAudioFocus(request));
        try {
            await("Media3 focus loss", () -> !state().playing && (transientLoss ? state().interrupted : !state().willPlay));
        } finally {
            audio.abandonAudioFocusRequest(request);
        }
    }

    private void setup(MusicTrack track) {
        await("queue controller ready", () -> get(() -> playback.queue().getValue()) != null);
        if (get(() -> playback.queue().getValue().shuffle)) {
            main(playback::toggleShuffle);
            await("shuffle off", () -> !get(() -> playback.queue().getValue().shuffle));
        }
        setRepeat(Player.REPEAT_MODE_OFF);
        main(() -> playback.play(List.of(a, b, noLyrics), track));
        await("local audio", () -> at(track) && state().playing && state().canSkip && state().canSpeed);
    }

    private void setRepeat(int wanted) {
        for (int count = 0; count < 3 && repeat() != wanted; count++) {
            int previous = repeat();
            main(playback::cycleRepeat);
            await("repeat changed", () -> repeat() != previous);
        }
        assertEquals(wanted, repeat());
    }

    private int repeat() { return get(() -> playback.queue().getValue().repeat); }

    private static MusicTrack named(List<MusicTrack> tracks, String prefix) {
        return tracks.stream().filter(t -> t.title.startsWith(prefix)).findFirst()
                .orElseThrow(() -> new AssertionError("Fixture missing: " + prefix));
    }

    private boolean at(MusicTrack track) {
        var current = state();
        return current != null && current.item != null && track.title.contentEquals(current.item.mediaMetadata.title);
    }

    private long position(String mediaId) { return get(() -> playback.positionInItem(mediaId)); }
    private PlaybackState state() { return get(() -> playback.state().getValue()); }

    private static boolean highlighted(ActivityScenario<LyricsActivity> scenario, String value) {
        return screen(scenario, activity -> {
            RecyclerView list = activity.findViewById(R.id.lyrics_lines);
            for (int i = 0; i < list.getChildCount(); i++) {
                View child = list.getChildAt(i);
                TextView lyric = child.findViewById(R.id.lyric_text);
                if (child.isSelected() && value.contentEquals(lyric.getText())) return true;
            }
            return false;
        });
    }

    private static String text(LyricsActivity a, int id) {
        TextView view = a.findViewById(id);
        return view.getText().toString();
    }

    private static boolean screen(ActivityScenario<LyricsActivity> scenario,
                                  java.util.function.Predicate<LyricsActivity> inspect) {
        AtomicReference<Boolean> value = new AtomicReference<>(false);
        scenario.onActivity(activity -> value.set(inspect.test(activity)));
        return value.get();
    }

    private static void await(String step, BooleanSupplier ready) {
        long end = SystemClock.elapsedRealtime() + 9500;
        while (SystemClock.elapsedRealtime() < end) {
            if (ready.getAsBoolean()) return;
            SystemClock.sleep(60);
        }
        fail(step);
    }

    private static void main(Runnable work) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(work);
    }

    private static <T> T get(Supplier<T> read) {
        AtomicReference<T> result = new AtomicReference<>();
        main(() -> result.set(read.get()));
        return result.get();
    }
}
