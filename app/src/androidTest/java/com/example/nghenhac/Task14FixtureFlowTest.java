package com.example.nghenhac;

import android.net.Uri;
import android.widget.ImageView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.Ui;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion = 29)
public class Task14FixtureFlowTest {
    private final android.app.Instrumentation device = InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app = MusicApplication.from(device.getTargetContext());
    private final List<Uri> fixtures = new ArrayList<>();

    @Test public void accentedSearchSourceSwitchArtworkAndLocalFlow() throws Exception {
        try {
            Uri a = tone("TASK14 Đêm Mưa", 440);
            tone("TASK14 Đêm Mưa Cover", 550);
            var harness = new Task12AFlowTest();
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
                harness.tap(R.id.nav_search);
                String[] labels = app.getResources().getStringArray(R.array.search_sources);
                onView(withText(labels[2])).perform(click());
                harness.text(R.id.query, "TASK14   ĐÊM MƯA");
                harness.tap(R.id.search);
                harness.waitFor("accented query finds both recordings", () -> rows(scenario) == 2);
                harness.text(R.id.query, "task14    dem mua");
                harness.tap(R.id.search);
                harness.waitFor("accent folded query finds both recordings", () -> rows(scenario) == 2);
                harness.shot("14-local");
                harness.text(R.id.query, "no such TASK14 fixture");
                harness.tap(R.id.search);
                onView(withText(labels[0])).perform(click());
                harness.waitFor("local rows not carried to YouTube", () -> rows(scenario) == 0);
                onView(withText(labels[2])).perform(click());
                harness.text(R.id.query, "task14 dem mua");
                harness.tap(R.id.search);
                harness.waitFor("new local results survive old worker", () -> rows(scenario) == 2);
                staleArtwork(scenario, a);
            }
            harness.localSearchFavoritePlaylistReopenAndPlayback();
        } finally {
            device.runOnMainSync(app.playback::pauseNativePlayback);
            app.libraryWorker.submit(() -> {}).get(10, TimeUnit.SECONDS);
            var db = app.database.getOpenHelper().getWritableDatabase();
            for (Uri uri : fixtures) {
                // Remove only the fixture the test created. Production rows use unrelated TrackKeys.
                db.execSQL("DELETE FROM local_tracks WHERE trackKey = ?", new Object[]{"LOCAL:" + uri});
                db.execSQL("DELETE FROM local_tracks WHERE trackKey = ?",
                        new Object[]{"LOCAL:" + canonical(uri)});
                app.getContentResolver().delete(uri, null, null);
            }
            app.repository.invalidateLocalSearch();
        }
    }

    private int rows(ActivityScenario<MainActivity> scenario) {
        var result = new java.util.concurrent.atomic.AtomicInteger();
        scenario.onActivity(host -> {
            var list = (androidx.recyclerview.widget.RecyclerView) host
                    .getSupportFragmentManager().getPrimaryNavigationFragment().requireView().findViewById(R.id.tracks);
            result.set(list.getAdapter().getItemCount());
        });
        return result.get();
    }

    private void staleArtwork(ActivityScenario<MainActivity> scenario, Uri uri) throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var finished = new CountDownLatch(1);
        var stale = new AtomicBoolean();
        var current = new CountDownLatch(1);
        var target = new java.util.concurrent.atomic.AtomicReference<ImageView>();
        scenario.onActivity(host -> {
            var image = new ImageView(host);
            target.set(image);
            Ui.cover(image, null, uri.toString(), bitmap -> {
                entered.countDown();
                try { release.await(5, TimeUnit.SECONDS); } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                }
                finished.countDown();
                return bitmap;
            }, bitmap -> stale.set(true));
        });
        try {
            assertTrue(entered.await(8, TimeUnit.SECONDS));
            scenario.onActivity(host -> Ui.cover(target.get(), null, uri.toString(),
                    bitmap -> bitmap == null, missing -> { if (missing) current.countDown(); }));
        } finally {
            release.countDown();
        }
        assertTrue(finished.await(5, TimeUnit.SECONDS));
        assertTrue(current.await(5, TimeUnit.SECONDS));
        device.waitForIdleSync();
        assertFalse("unbound image callback was delivered", stale.get());
    }

    private Uri tone(String title, int hz) throws Exception {
        Uri uri = TestAudioFixture.create(app, title, "NgheNhacTask14", 45, hz);
        fixtures.add(uri);
        return canonical(uri);
    }

    private static Uri canonical(Uri uri) {
        return Uri.parse(uri.toString().replace("/external/", "/external_primary/"));
    }
}
