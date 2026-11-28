package com.example.nghenhac;

import static org.junit.Assert.*;

import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.MediaStore;

import androidx.annotation.OptIn;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.playback.nativeaudio.QueueState;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion = 29)
@OptIn(markerClass = UnstableApi.class)
public class Task04QueueTest {
    private final MusicApplication app = MusicApplication.from(
            InstrumentationRegistry.getInstrumentation().getTargetContext());
    private final NativePlayback playback = app.playback;
    private final List<Uri> fixtures = new ArrayList<>();

    @Test public void editsShuffleRepeatAndTransitions() throws Exception {
        MusicTrack a = fixture("A", 330);
        MusicTrack b = fixture("B", 440);
        MusicTrack c = fixture("C", 550);
        Intent opening = new Intent(app, MainActivity.class).putExtra(MainActivity.OPEN_LIBRARY, true);
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(opening)) {
            await("controller", () -> queue() != null);
            normalModes();
            onMain(() -> playback.play(Arrays.asList(a, b, c), b));
            await("selected B plays", () -> playing("B"));
            onMain(() -> {
                playback.toggle();
                playback.seek(2400);
            });
            await("paused at target", () -> at("B") && !state().willPlay && state().positionMs >= 2300);
            onMain(() -> playback.enqueue(a, true, accepted -> assertTrue(accepted)));
            await("play next inserted in native order", () -> titles().equals(Arrays.asList("A", "B", "A", "C")));
            onMain(() -> playback.enqueue(c, false, accepted -> assertTrue(accepted)));
            await("append native order", () -> titles().equals(Arrays.asList("A", "B", "A", "C", "C")));
            assertEquals(2400, state().positionMs);
            List<String> original = ids();
            onMain(playback::toggleShuffle);
            await("shuffle anchors current", () -> queue().shuffle && queue().current == 0);
            onMain(() -> playback.enqueue(a, true, accepted -> assertTrue(accepted)));
            await("play next under shuffle", () -> queue().ordered.size() == 6
                    && titles().get(1).equals("A") && !ids().get(1).equals(original.get(0))
                    && !ids().get(1).equals(original.get(2)));

            String newEntry = ids().get(1);
            String anchor = ids().get(2);
            onMain(() -> playback.move(newEntry, anchor, true, accepted -> assertTrue(accepted)));
            await("shuffle move", () -> ids().get(2).equals(newEntry));
            onMain(() -> playback.move(newEntry, anchor, false, accepted -> assertTrue(accepted)));
            await("shuffle move back", () -> ids().get(1).equals(newEntry));
            onMain(playback::next);
            await("next follows edited shuffle order", () -> state().item != null && state().item.mediaId.equals(newEntry));
            String duplicate = original.get(2);
            onMain(() -> playback.remove(duplicate, accepted -> assertTrue(accepted)));
            await("only specified duplicate removed", () -> !ids().contains(duplicate)
                    && ids().contains(newEntry) && ids().contains(original.get(0)));
            assertTrue(at("A"));
            onMain(playback::toggleShuffle);
            List<String> expected = new ArrayList<>(original);
            expected.remove(duplicate);
            expected.add(newEntry);
            await("restored physical order", () -> !queue().shuffle && ids().equals(expected));

            String bId = original.get(1);
            onMain(() -> playback.select(bId, accepted -> assertTrue(accepted)));
            await("tap queue entry starts B", () -> playing("B"));
            onMain(() -> playback.clearUpcoming(accepted -> assertTrue(accepted)));
            await("clear only upcoming", () -> titles().equals(Arrays.asList("A", "B")) && playing("B"));

            onMain(() -> playback.play(Arrays.asList(a, b), a));
            await("automatic next setup", () -> playing("A") && titles().equals(Arrays.asList("A", "B")));
            onMain(() -> playback.seek(5700));
            await("automatic next when repeat off", () -> playing("B"));
            onMain(() -> playback.seek(5700));
            await("repeat off reaches end", () -> at("B") && !state().playing && !state().willPlay);

            onMain(playback::cycleRepeat);
            await("repeat all", () -> queue().repeat == Player.REPEAT_MODE_ALL);
            onMain(playback::toggle);
            await("restart last track", () -> playing("B"));
            onMain(() -> playback.seek(5700));
            await("repeat all wraps", () -> playing("A"));

            onMain(playback::cycleRepeat);
            await("repeat one", () -> queue().repeat == Player.REPEAT_MODE_ONE);
            onMain(() -> playback.seek(5700));
            await("repeat one loops same item", () -> playing("A") && state().positionMs < 2300);
            onMain(playback::next);
            await("manual next exits repeat-one item", () -> playing("B"));
            onMain(playback::previous);
            await("manual previous reaches preceding item", () -> playing("A"));
            onMain(() -> {
                playback.toggle();
                playback.play(Arrays.asList(c), c);
            });
            await("single item", () -> playing("C") && queue().ordered.size() == 1);
            String currentId = ids().get(0);
            onMain(() -> playback.remove(currentId, accepted -> assertFalse(accepted)));
            onMain(playback::toggle);
        } finally {
            for (Uri uri : fixtures) app.getContentResolver().delete(uri, null, null);
        }
    }

    private void normalModes() {
        if (queue().shuffle) {
            onMain(playback::toggleShuffle);
            await("shuffle off", () -> !queue().shuffle);
        }
        for (int i = 0; i < 2 && queue().repeat != Player.REPEAT_MODE_OFF; i++) {
            int current = queue().repeat;
            onMain(playback::cycleRepeat);
            await("repeat updated", () -> queue().repeat != current);
        }
    }

    private MusicTrack fixture(String title, int hz) throws Exception {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Audio.Media.DISPLAY_NAME, "nghenhac-queue-test-" + title + "-" + System.nanoTime() + ".wav");
        values.put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav");
        values.put(MediaStore.Audio.Media.RELATIVE_PATH, "Music");
        Uri uri = app.getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
        assertNotNull(uri);
        fixtures.add(uri);
        int rate = 16000;
        int size = rate * 6 * 2;
        ByteBuffer wave = ByteBuffer.allocate(size + 44).order(ByteOrder.LITTLE_ENDIAN);
        wave.putInt(0x46464952).putInt(size + 36).putInt(0x45564157).putInt(0x20746d66).putInt(16)
                .putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2)
                .putShort((short) 2).putShort((short) 16).putInt(0x61746164).putInt(size);
        for (int i = 0; i < rate * 6; i++) {
            wave.putShort((short) (Math.sin(2 * Math.PI * hz * i / rate) * 3000));
        }
        try (var stream = app.getContentResolver().openOutputStream(uri)) {
            assertNotNull(stream);
            stream.write(wave.array());
        }
        return LocalMusicProvider.track(uri, title, "Queue fixture", null, 6000L);
    }

    private boolean at(String title) {
        var item = state() == null ? null : state().item;
        return item != null && title.contentEquals(item.mediaMetadata.title);
    }

    private boolean playing(String title) { return at(title) && state().playing; }
    private PlaybackState state() { return onMain(() -> playback.state().getValue()); }
    private QueueState queue() { return onMain(() -> playback.queue().getValue()); }
    private List<String> titles() {
        return queue().ordered.stream().map(item -> item.mediaMetadata.title.toString()).collect(Collectors.toList());
    }
    private List<String> ids() {
        return queue().ordered.stream().map(item -> item.mediaId).collect(Collectors.toList());
    }

    private static void await(String step, BooleanSupplier predicate) {
        long end = SystemClock.elapsedRealtime() + 9000;
        while (SystemClock.elapsedRealtime() < end) {
            if (predicate.getAsBoolean()) return;
            SystemClock.sleep(50);
        }
        fail(step);
    }

    private static void onMain(Runnable work) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(work);
    }

    private static <T> T onMain(Supplier<T> work) {
        AtomicReference<T> result = new AtomicReference<>();
        onMain(() -> { result.set(work.get()); });
        return result.get();
    }
}
