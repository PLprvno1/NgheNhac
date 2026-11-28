package com.example.nghenhac;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;
import com.example.nghenhac.app.MusicApplication;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Opt in using the liveYoutube instrumentation argument. Uses the lab project's search quota. */
@RunWith(AndroidJUnit4.class)
public class YouTubeLiveSmokeTest {
    private static final String TAG = "Task01Youtube";
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();

    @Test
    public void searchAndPlayFromResults() throws Exception {
        Assume.assumeTrue("Enable liveYoutube to use the LAB key",
                "true".equals(InstrumentationRegistry.getArguments().getString("liveYoutube")));
        assertTrue("LAB key required", !BuildConfig.YOUTUBE_API_KEY.isEmpty());

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            AtomicReference<MainActivity> activity = new AtomicReference<>();
            scenario.onActivity(value -> {
                activity.set(value);
                YouTubePrivacy.requireConsent(value, () -> {});
            });
            // This test only runs when the lab operator has opted in and accepted in the app.
            assertTrue("Accept the YouTube privacy prompt in the app first",
                    onMain(() -> YouTubePrivacy.accepted(activity.get())));
            MainActivity main = activity.get();
            List<String> failures = new ArrayList<>();
            if ("true".equals(InstrumentationRegistry.getArguments().getString("verifyAudioPause"))) {
                onMain(() -> { main.navigateTo(R.id.nav_library); return null; });
                until("local tracks available", () -> !rows(main).isEmpty());
                var localTrack = rows(main).get(0).button;
                onMain(localTrack::performClick);
                until("local audio started", () -> nativePlaying(main));
            }
            onMain(() -> { main.navigateTo(R.id.nav_search); return null; });
            runCase(main, "Nơi Này Có Anh", "NƠI NÀY CÓ ANH", "Sơn Tùng M-TP", failures);
            runCase(main, "Faded", "Alan Walker - Faded", "Alan Walker", failures);
            assertTrue(failures.toString(), failures.isEmpty());
            scenario.recreate();
            scenario.onActivity(activity::set);
            until("search retained across Activity recreation", () -> rows(activity.get()).stream()
                    .anyMatch(row -> row.label.contains("Alan Walker - Faded")));
            assertEquals("Faded", text(activity.get(), R.id.query));
            Log.i(TAG, "Search and query retained across Activity recreation");
        }
    }

    private void runCase(MainActivity main, String query, String title, String channel,
                         List<String> failures) {
        try {
            Log.i(TAG, "START " + query);
            onMain(() -> {
                EditText input = main.findViewById(R.id.query);
                input.setText(query);
                main.findViewById(R.id.search).performClick();
                main.findViewById(R.id.search).performClick(); // Duplicate while in flight.
                return null;
            });
            until("search completed", () -> !text(main, R.id.status).equals(main.getString(R.string.searching)));
            until("search rows attached", () -> !rows(main).isEmpty());
            until("thumbnail rendered", () -> rows(main).stream().anyMatch(row -> row.imageVisible));
            List<Result> results = rows(main);
            for (Result row : results) {
                Log.i(TAG, "ROW " + row.id + " image=" + row.imageVisible + " | " + row.label);
            }
            onMain(() -> main.findViewById(R.id.search).performClick()); // Reuses visible results.
            if (title != null) {
                Result selected = results.stream()
                        .filter(row -> row.canOpenPlayer)
                        .filter(row -> row.label.split("¦", 2)[0].toLowerCase(java.util.Locale.ROOT)
                                .contains(title.toLowerCase(java.util.Locale.ROOT)))
                        .filter(row -> row.label.contains(channel))
                        .filter(row -> !row.label.contains(main.getString(R.string.unknown_duration)))
                        .findFirst().orElseThrow(() -> new AssertionError("No playable matching result"));
                play(main, selected);
            }
            onMain(() -> { main.navigateTo(R.id.nav_home); main.navigateTo(R.id.nav_search); return null; });
            until("search retained across tabs", () -> !rows(main).isEmpty());
            Log.i(TAG, "PASS " + query + " status=" + text(main, R.id.status));
        } catch (Exception | AssertionError e) {
            failures.add(query + " " + e.getMessage());
            Log.i(TAG, "FAIL " + query + " " + e.getMessage());
            if (resumedActivity(YouTubePlayerActivity.class) != null) {
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
                until("returned to search", () -> resumedActivity(MainActivity.class) == main);
            }
        }
    }

    private void play(MainActivity main, Result selected) throws Exception {
        boolean audioWasPlaying = nativePlaying(main);
        onMain(() -> selected.button.performClick());
        until("Player Activity", () -> resumedActivity(YouTubePlayerActivity.class) != null);
        YouTubePlayerActivity player = resumedActivity(YouTubePlayerActivity.class);
        assertEquals(selected.id, player.getIntent().getStringExtra(YouTubePlayerActivity.VIDEO_ID));
        until("IFrame ready", () -> text(player, R.id.player_status).equals(player.getString(R.string.player_ready)));
        WebView web = onMain(() -> player.findViewById(R.id.video_player));
        assertTrue(onMain(() -> web.isShown() && web.getWidth() > 0 && web.getHeight() > 0));
        float[] center = onMain(() -> {
            int[] coordinates = new int[2];
            web.getLocationOnScreen(coordinates);
            return new float[]{coordinates[0] + web.getWidth() / 2f, coordinates[1] + web.getHeight() / 2f};
        });
        SystemClock.sleep(1800);
        tap(center);
        SystemClock.sleep(2400);
        double state = number(web, "youtubePlayer.getPlayerState()");
        if (state == -1 || state == 5) {
            tap(center);
        }
        until("play", () -> text(player, R.id.player_status).equals(player.getString(R.string.player_playing)));
        SystemClock.sleep(1300);
        double before = number(web, "youtubePlayer.getCurrentTime()");
        double duration = number(web, "youtubePlayer.getDuration()");
        assertTrue(before > 0 && duration > 10);
        tap(center);
        SystemClock.sleep(300);
        if (!text(player, R.id.player_status).equals(player.getString(R.string.player_paused))) {
            tap(center);
        }
        until("pause", () -> text(player, R.id.player_status).equals(player.getString(R.string.player_paused)));
        double paused = number(web, "youtubePlayer.getCurrentTime()");
        tap(center);
        until("resume", () -> text(player, R.id.player_status).equals(player.getString(R.string.player_playing)));
        SystemClock.sleep(1100);
        double resumed = number(web, "youtubePlayer.getCurrentTime()");
        assertTrue(resumed > paused);
        int seekTo = (int) Math.min(duration - 3, resumed + 20);
        evaluate(web, "youtubePlayer.seekTo(" + seekTo + ", true)");
        until("seek position", () -> {
            try {
                return Math.abs(number(web, "youtubePlayer.getCurrentTime()") - seekTo) < 4;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        });
        double seekPosition = number(web, "youtubePlayer.getCurrentTime()");
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
        until("returned to search", () -> resumedActivity(MainActivity.class) == main);
        assertTrue("selected result retained", rows(main).stream().anyMatch(row -> row.id.equals(selected.id)));
        if (audioWasPlaying) {
            until("native playback paused for YouTube", () -> onMain(() -> {
                var stateAfterVideo = MusicApplication.from(main).playback.state().getValue();
                return stateAfterVideo != null && stateAfterVideo.item != null && !stateAfterVideo.willPlay;
            }));
            Log.i(TAG, "Native playback paused for video; remained paused after Back");
        }
        Log.i(TAG, String.format(java.util.Locale.ROOT,
                "PLAYBACK %s play=%.1f pause=%.1f resume=%.1f seek=%.1f target=%d duration=%.1f back=retained",
                selected.id, before, paused, resumed, seekPosition, seekTo, duration));
    }

    private boolean nativePlaying(MainActivity main) {
        return onMain(() -> {
            var state = MusicApplication.from(main).playback.state().getValue();
            return state != null && state.playing;
        });
    }

    private List<Result> rows(MainActivity main) {
        return onMain(() -> {
            var fragment = main.getSupportFragmentManager().getPrimaryNavigationFragment();
            RecyclerView list = fragment == null ? null : fragment.requireView().findViewById(R.id.tracks);
            List<Result> results = new ArrayList<>();
            if (list == null) return results;
            for (int i = 0; i < list.getChildCount(); i++) {
                View child = list.getChildAt(i);
                if (child.getTag() instanceof MusicTrack) {
                    MusicTrack track = (MusicTrack) child.getTag();
                    ImageView picture = child.findViewById(R.id.artwork);
                    TextView subtitle = child.findViewById(R.id.track_subtitle);
                    results.add(new Result(track.key.id, track.title + "¦" + subtitle.getText(),
                            child, picture.getDrawable() instanceof android.graphics.drawable.BitmapDrawable
                                    || picture.getDrawable() instanceof android.graphics.drawable.TransitionDrawable,
                            track.capabilities.embeddedVideo));
                }
            }
            return results;
        });
    }

    private String text(Activity activity, int id) {
        return onMain(() -> activity.<TextView>findViewById(id).getText().toString());
    }

    private <T extends Activity> T resumedActivity(Class<T> type) {
        return onMain(() -> ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .stream().filter(type::isInstance).map(type::cast).findFirst().orElse(null));
    }

    private void tap(float[] point) throws IOException {
        String command = "input tap " + Math.round(point[0]) + " " + Math.round(point[1]);
        ParcelFileDescriptor pipe = instrumentation.getUiAutomation().executeShellCommand(command);
        try (ParcelFileDescriptor.AutoCloseInputStream output = new ParcelFileDescriptor.AutoCloseInputStream(pipe)) {
            while (output.read() != -1) {
                // Wait for the shell command to finish delivering the tap.
            }
        }
    }

    private double number(WebView web, String expression) throws InterruptedException {
        String value = evaluate(web, expression);
        return "null".equals(value) ? -1 : Double.parseDouble(value);
    }

    private String evaluate(WebView web, String javascript) throws InterruptedException {
        CountDownLatch callback = new CountDownLatch(1);
        AtomicReference<String> result = new AtomicReference<>();
        onMain(() -> {
            web.evaluateJavascript(javascript, value -> {
                result.set(value);
                callback.countDown();
            });
            return null;
        });
        assertTrue("IFrame API response", callback.await(5, TimeUnit.SECONDS));
        assertNotNull(result.get());
        return result.get();
    }

    private static void until(String step, BooleanSupplier ready) {
        long deadline = SystemClock.elapsedRealtime() + 20000;
        while (!ready.getAsBoolean()) {
            assertTrue(step, SystemClock.elapsedRealtime() < deadline);
            SystemClock.sleep(200);
        }
    }

    private <T> T onMain(Supplier<T> operation) {
        AtomicReference<T> value = new AtomicReference<>();
        instrumentation.runOnMainSync(() -> value.set(operation.get()));
        return value.get();
    }

    private static final class Result {
        final String id;
        final String label;
        final View button;
        final boolean imageVisible;
        final boolean canOpenPlayer;

        Result(String id, String label, View button, boolean imageVisible, boolean canOpenPlayer) {
            this.id = id;
            this.label = label;
            this.button = button;
            this.imageVisible = imageVisible;
            this.canOpenPlayer = canOpenPlayer;
        }
    }
}
