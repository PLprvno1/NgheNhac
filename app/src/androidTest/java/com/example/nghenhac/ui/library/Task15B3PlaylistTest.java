package com.example.nghenhac.ui.library;

import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

import androidx.room.Room;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.R;
import com.example.nghenhac.TestAudioFixture;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.MusicDatabase;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.data.repository.MusicRepository;
import com.example.nghenhac.data.repository.PersonalLibrary;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;
import com.example.nghenhac.playback.soundcloud.SoundCloudStream;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task15B3PlaylistTest {
    private static final String TAG = "Task15B3";
    private static final String HIRAETH = "https://soundcloud.com/scottbuckley/hiraeth-cc-by";
    private static final String SENTINEL = "https://soundcloud.com/scottbuckley/sentinel-cc-by";
    private final android.app.Instrumentation device = InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app = MusicApplication.from(device.getTargetContext());

    @Test public void mixedRoomEntriesSurviveReopenAndFavoriteKeepsMetadata() {
        String filename = "task15b3_" + UUID.randomUUID();
        var remote = SoundCloudIdentity.track("https://m.soundcloud.com/Fixture/Recording/?si=x",
                "Bài kiểm thử", "Nghệ sĩ", "https://i1.sndcdn.com/artworks-fixture.jpg", 2000L);
        var local = LocalMusicProvider.track(android.net.Uri.parse("content://media/external/audio/media/999997"),
                remote.title, remote.artistOrChannel, null, 2000L);
        try {
            MusicDatabase db = Room.databaseBuilder(app, MusicDatabase.class, filename).build();
            long id;
            try {
                var repo = new PersonalLibrary(db.library());
                id = repo.create("Bản thử riêng", null, List.of(local, remote));
                assertEquals(0, repo.add(List.of(id), List.of(remote)));
                assertEquals(1, db.library().storedTracks().size());
                assertTrue(repo.edit(id, "Bản thử đã đổi tên", null));
                var ids = db.library().playlistEntries(id).stream().map(entry -> entry.entryId).toList();
                assertTrue(repo.reorder(id, ids, List.of(ids.get(1), ids.get(0))));
            } finally {
                db.close();
            }
            db = Room.databaseBuilder(app, MusicDatabase.class, filename).build();
            try {
                var library = new PersonalLibrary(db.library());
                var favorites = new MusicRepository(null, null, db.library());
                var rows = library.coverTracks(id);
                assertEquals(List.of(remote.key, local.key), rows.stream().map(track -> track.key).toList());
                assertEquals(remote.artwork, rows.get(0).artwork);
                assertEquals(remote.durationMs, rows.get(0).durationMs);
                favorites.setFavorite(remote, true);
                assertTrue(library.remove(id, db.library().playlistEntries(id).get(0).entryId));
                assertTrue(favorites.favoriteNow(remote.key.storageKey()));
                favorites.setFavorite(remote, false);
                assertTrue(library.delete(id));
                try (var rowsAfter = db.query("SELECT COUNT(*) FROM local_tracks WHERE trackKey=?",
                        new Object[]{remote.key.storageKey()})) {
                    assertTrue(rowsAfter.moveToFirst());
                    assertEquals(0, rowsAfter.getInt(0));
                }
            } finally {
                db.close();
            }
        } finally {
            app.deleteDatabase(filename);
        }
    }

    @Test public void offlineKeepsMatchingDownloadAndStandardUsesWidgetForOnlineOnly() {
        var downloaded = app.downloads.downloadedSoundCloud(SoundCloudIdentity.key(HIRAETH));
        Assume.assumeNotNull(downloaded);
        var remote = song(HIRAETH, "Hiraeth");
        var onlineOnly = song(SENTINEL, "Sentinel");
        var mixed = MixedQueue.prepare(app, List.of(remote, onlineOnly, downloaded), -1, false, false);
        assertEquals(2, mixed.items().size());
        assertTrue(mixed.offline());
        assertEquals(MusicSource.LOCAL, QueueMedia.identity(mixed.items().get(0)).source);
        assertEquals(remote.key, QueueMedia.downloadOrigin(mixed.items().get(0)));
        assertEquals(downloaded.key, QueueMedia.identity(mixed.items().get(1)));
        assertNotEquals(mixed.items().get(0).mediaId, mixed.items().get(1).mediaId);
        var selected = MixedQueue.prepare(app, List.of(downloaded, onlineOnly), 1, false, true);
        if (SoundCloudStream.available()) {
            assertEquals(1, selected.start());
            assertEquals(onlineOnly.key, QueueMedia.identity(selected.items().get(1)));
        } else {
            assertEquals(onlineOnly.key, selected.widget().key);
            assertTrue(selected.items().isEmpty());
        }
        Log.i(TAG, "offline local-first origin exact=true distinct queue entries=2 native=" + SoundCloudStream.available());
    }

    @Test public void livePlaylistPlayAllTransitionsInBackgroundAndSupportsQueueNavigation() throws Exception {
        Assume.assumeTrue(SoundCloudStream.available()
                && "true".equals(InstrumentationRegistry.getArguments().getString("liveMixed")));
        String label = "TASK15B3-" + UUID.randomUUID();
        var uri = TestAudioFixture.create(app, label, "TASK15B3", 8, 440);
        var local = LocalMusicProvider.track(uri, label, "Fixture", null, 8000L);
        var remote = song(SENTINEL, "Sentinel (CC-BY)");
        long id = app.personal.create(label, null, List.of(local, remote));
        device.runOnMainSync(app.playback::connect);
        try {
            try (var scenario = ActivityScenario.<PlaylistDetailActivity>launch(
                    new Intent(app, PlaylistDetailActivity.class).putExtra(PlaylistDetailActivity.ID, id))) {
                onView(withId(R.id.play_all)).perform(click());
                await("local plays first", 12_000, state -> current(state, local) && state.playing);
                shell("input keyevent KEYCODE_SLEEP");
                try {
                    var next = await("natural transition while screen is off", 70_000,
                            state -> current(state, remote) && state.playing && state.positionMs > 300);
                    assertFalse(app.getSystemService(android.os.PowerManager.class).isInteractive());
                    Log.i(TAG, "automatic background transition LOCAL -> SOUNDCLOUD positionMs=" + next.positionMs);
                } finally {
                    shell("input keyevent KEYCODE_WAKEUP");
                    shell("wm dismiss-keyguard");
                }
                assertEquals(List.of(local.key, remote.key), main(() -> app.playback.queue().getValue().ordered.stream()
                        .map(QueueMedia::identity).toList()));
                device.runOnMainSync(app.playback::previous);
                await("Previous to local", 12_000, state -> current(state, local) && state.playing);
                device.runOnMainSync(app.playback::next);
                await("Next to SoundCloud", 45_000, state -> current(state, remote) && state.playing);
                device.runOnMainSync(app.playback::pauseNativePlayback);
                onView(withId(R.id.shuffle_play)).perform(click());
                await("shuffle queue active", 45_000, state -> state.playing
                        && main(() -> app.playback.queue().getValue().shuffle));
                Log.i(TAG, "Play All and Shuffle mixed queue size=2 Next/Previous passed");
                var image = device.getUiAutomation().takeScreenshot();
                try (var output = new java.io.FileOutputStream(new java.io.File(app.getCacheDir(), "task15b3-mixed.png"))) {
                    image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output);
                } finally {
                    image.recycle();
                }
                var preview = SoundCloudIdentity.track("https://soundcloud.com/edsheeran/shape-of-you",
                        "Preview control", null, null, null);
                var fallback = MixedQueue.prepare(app, List.of(preview, local), 0, false, true);
                device.runOnMainSync(() -> assertTrue(app.playback.playNativeItems(fallback.items(), fallback.start(), false)));
                await("preview-only stream skipped to local entry", 70_000,
                        state -> current(state, local) && state.playing);
                Log.i(TAG, "preview/unavailable entry skipped to local fixture");
            }
        } finally {
            device.runOnMainSync(() -> {
                app.playback.pauseNativePlayback();
                app.playback.disconnect();
            });
            app.libraryWorker.submit(() -> {}).get(10, TimeUnit.SECONDS);
            app.personal.delete(id);
            app.database.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM local_tracks WHERE trackKey=?",
                    new Object[]{local.key.storageKey()});
            app.getContentResolver().delete(uri, null, null);
        }
    }

    @Test public void playAllStartsExistingDownloadWithEmulatorOffline() {
        Assume.assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("offlineMixed")));
        assertNull(app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork());
        var downloaded = app.downloads.downloadedSoundCloud(SoundCloudIdentity.key(HIRAETH));
        Assume.assumeNotNull(downloaded);
        var remote = song(HIRAETH, "Hiraeth");
        long id = app.personal.create("TASK15B3-offline-" + UUID.randomUUID(), null,
                List.of(song(SENTINEL, "Sentinel"), remote));
        try {
            try (var scenario = ActivityScenario.<PlaylistDetailActivity>launch(
                    new Intent(app, PlaylistDetailActivity.class).putExtra(PlaylistDetailActivity.ID, id))) {
                onView(withId(R.id.play_all)).perform(click());
                var played = await("published file plays offline", 18_000,
                        state -> current(state, downloaded) && state.playing && state.positionMs > 200);
                assertEquals(remote.key, QueueMedia.downloadOrigin(played.item));
                assertEquals(1, (int) main(() -> app.playback.queue().getValue().ordered.size()));
                Log.i(TAG, "offline Playlist Play All picked downloaded LOCAL; online-only entry omitted");
                device.runOnMainSync(app.playback::pauseNativePlayback);
            }
        } finally {
            app.personal.delete(id);
        }
    }

    private static MusicTrack song(String link, String title) {
        return SoundCloudIdentity.track(link, title, "Scott Buckley", null, null);
    }

    private static boolean current(PlaybackState state, MusicTrack track) {
        return track.key.equals(QueueMedia.identity(state.item));
    }

    private <T> T main(Supplier<T> work) {
        var result = new AtomicReference<T>();
        device.runOnMainSync(() -> result.set(work.get()));
        return result.get();
    }

    private PlaybackState await(String label, long ms, Predicate<PlaybackState> predicate) {
        long deadline = SystemClock.elapsedRealtime() + ms;
        while (SystemClock.elapsedRealtime() < deadline) {
            var state = main(() -> app.playback.state().getValue());
            if (state != null && predicate.test(state)) return state;
            SystemClock.sleep(160);
        }
        throw new AssertionError(label);
    }

    private void shell(String command) throws java.io.IOException {
        try (var stream = new android.os.ParcelFileDescriptor.AutoCloseInputStream(
                device.getUiAutomation().executeShellCommand(command))) {
            stream.transferTo(java.io.OutputStream.nullOutputStream());
        }
    }
}
