package com.example.nghenhac.data.download;

import android.app.Instrumentation;
import android.os.SystemClock;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task07BCapabilityTest {
    @Test public void switchingActualVideoIdsDoesNotReuseThePriorCapability() {
        var test = InstrumentationRegistry.getInstrumentation();
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task07bFixtures")));
        assumeTrue(YouTubePrivacy.accepted(test.getTargetContext()));
        var allowed = track("vxZL0Fizx-E", "Fugue No. 2 in C minor, BWV 847", "OpenGoldberg");
        var other = track("PIw4_t5hCsM", "Fugue No. 2 · animated score", "Bach Pack");
        var monitor = new Instrumentation.ActivityMonitor(YouTubePlayerActivity.class.getName(), null, false);
        test.addMonitor(monitor);
        try (ActivityScenario<MainActivity> main = ActivityScenario.launch(MainActivity.class)) {
            main.onActivity(host -> YouTubePlayerActivity.open(host, allowed, Arrays.asList(allowed, other)));
            var player = test.waitForMonitorWithTimeout(monitor, 10_000);
            assertNotNull(player);
            try {
                String blocked = player.getString(R.string.download_unavailable);
                String original = waitForCapability(test, (YouTubePlayerActivity) player, false, blocked);
                awaitPlayer(test, (YouTubePlayerActivity) player);
                test.runOnMainSync(() -> player.findViewById(R.id.video_next).performClick());
                assertEquals(blocked, waitForCapability(test, (YouTubePlayerActivity) player, true, blocked));
                SystemClock.sleep(500);
                assertEquals(blocked, label(test, (YouTubePlayerActivity) player));
                test.runOnMainSync(() -> player.findViewById(R.id.video_previous).performClick());
                assertEquals(original, waitForCapability(test, (YouTubePlayerActivity) player, true, original));
            } finally { test.runOnMainSync(player::finish); }
        } finally { test.removeMonitor(monitor); }
    }

    private static void awaitPlayer(Instrumentation test, YouTubePlayerActivity player) {
        var ready = new java.util.concurrent.atomic.AtomicBoolean();
        long until = SystemClock.elapsedRealtime() + 10000;
        do {
            test.runOnMainSync(() -> {
                var web = player.findViewById(R.id.video_player);
                var visible = new android.graphics.Rect();
                ready.set(player.hasWindowFocus() && web.isShown() && web.getGlobalVisibleRect(visible)
                        && (long) visible.width() * visible.height() * 2 > (long) web.getWidth() * web.getHeight()
                        && web.getWidth() > 0);
            });
            if (ready.get()) return;
            SystemClock.sleep(60);
        } while (SystemClock.elapsedRealtime() < until);
        assertTrue("Player is focused and visible", ready.get());
    }

    private static String label(Instrumentation test, YouTubePlayerActivity player) {
        var label = new AtomicReference<String>();
        test.runOnMainSync(() -> label.set(((TextView) player.findViewById(R.id.download)).getText().toString()));
        return label.get();
    }

    private static String waitForCapability(Instrumentation test, YouTubePlayerActivity player, boolean exact, String expected) {
        long end = SystemClock.elapsedRealtime() + 6000;
        String value;
        do {
            value = label(test, player);
            if (exact ? value.equals(expected) : value.equals(player.getString(R.string.download_mp3))
                    || value.equals(player.getString(R.string.download_done))) return value;
            SystemClock.sleep(50);
        } while (SystemClock.elapsedRealtime() < end);
        fail("Unexpected download capability " + value);
        return value;
    }

    private static MusicTrack track(String key, String title, String channel) {
        return new MusicTrack(new TrackKey(MusicSource.YOUTUBE, key), title, channel, null, null, null,
                null, MusicTrack.Availability.AVAILABLE);
    }
}

