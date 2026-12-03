package com.example.nghenhac.account;

import android.app.Instrumentation;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.SystemClock;

import androidx.room.Room;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.TestAudioFixture;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.MusicDatabase;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.ui.account.LoginActivity;
import com.example.nghenhac.ui.download.OfflineMusicActivity;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

/**
 * TASK 19A: account data spaces. Fake UIDs open account spaces directly through {@link AccountSession} (no Firebase
 * credentials are used); every database, prefs file and folder created here is removed afterwards and the session
 * returns to Guest, which is what the device was using before the run.
 */
@RunWith(AndroidJUnit4.class)
public final class Task19AAccountTest {
    private static final String[] SCOPED_PREFS = {"search_history", "native_playback", "personalization", "guest_import"};
    private final Instrumentation test = InstrumentationRegistry.getInstrumentation();
    private final Context context = test.getTargetContext();
    private final MusicApplication app = MusicApplication.from(context);
    private final List<AccountScope> created = new ArrayList<>();
    private Map<String, ?> savedSession;

    @Before public void remember() {
        savedSession = context.getSharedPreferences(AccountSession.PREFS, Context.MODE_PRIVATE).getAll();
    }

    @After public void cleanUp() throws Exception {
        test.runOnMainSync(() -> app.account.enterGuest());
        app.libraryWorker.submit(() -> {}).get(10, TimeUnit.SECONDS);
        for (AccountScope scope : created) {
            context.deleteDatabase(scope.databaseName());
            for (String base : SCOPED_PREFS) {
                // Flush pending apply() writes first so nothing recreates the file after it is deleted.
                context.getSharedPreferences(scope.prefs(base), Context.MODE_PRIVATE).edit().clear().commit();
                context.deleteSharedPreferences(scope.prefs(base));
            }
            delete(new File(context.getFilesDir(), "accounts/" + scope.id()));
        }
        var edit = context.getSharedPreferences(AccountSession.PREFS, Context.MODE_PRIVATE).edit().clear();
        for (var entry : savedSession.entrySet()) edit.putString(entry.getKey(), String.valueOf(entry.getValue()));
        edit.commit();
    }

    private AccountScope account() {
        AccountScope scope = AccountScope.firebase("t19a-test-" + UUID.randomUUID());
        created.add(scope);
        return scope;
    }

    private void enter(AccountScope scope) {
        test.runOnMainSync(() -> {
            if (scope.guest()) app.account.enterGuest();
            else app.account.enterAccount(scope.uid());
        });
    }

    @Test public void scopeNamesKeepGuestFilesAndSeparateAccounts() {
        AccountScope a = AccountScope.firebase("uid-A"), b = AccountScope.firebase("uid-B");
        assertEquals("nghenhac.db", AccountScope.GUEST.databaseName());
        assertEquals("native_playback", AccountScope.GUEST.prefs("native_playback"));
        assertEquals("lyrics", AccountScope.GUEST.folder("lyrics"));
        assertTrue(a.databaseName().matches("nghenhac_u_[0-9a-f]{20}\\.db"));
        assertEquals(a, AccountScope.firebase("uid-A"));
        assertNotEquals(a.databaseName(), b.databaseName());
        assertEquals("native_playback__" + a.id(), a.prefs("native_playback"));
        assertEquals("accounts/" + a.id() + "/lyrics", a.folder("lyrics"));
        assertFalse("The raw UID is never used as a file name", a.databaseName().contains("uid-A"));
    }

    @Test public void savedFirebaseChoiceNeedsTheSameSignedInUser() {
        var prefs = context.getSharedPreferences(AccountSession.PREFS, Context.MODE_PRIVATE);
        AccountSession.Opener none = scope -> {};
        prefs.edit().putString("mode", "firebase").putString("uid", "uid-A").commit();
        var restored = new AccountSession(context, none, () -> "uid-A");
        assertTrue(restored.ready());
        assertEquals(AccountScope.firebase("uid-A"), restored.scope());
        var signedOut = new AccountSession(context, none, () -> null);
        assertFalse("No Firebase user: never pretend to be signed in", signedOut.ready());
        assertTrue(signedOut.scope().guest());
        assertFalse(new AccountSession(context, none, () -> "uid-B").ready());
        prefs.edit().putString("mode", "guest").remove("uid").commit();
        var guest = new AccountSession(context, none, () -> { throw new AssertionError("Guest must not ask Firebase"); });
        assertTrue(guest.ready());
        assertTrue(guest.scope().guest());
        prefs.edit().clear().commit();
        assertFalse(new AccountSession(context, none, () -> null).ready());
    }

    @Test public void favoritesPlaylistsAndSearchStaySeparatePerSpace() throws Exception {
        AccountScope a = account(), b = account();
        var song = LocalMusicProvider.track(Uri.parse("content://media/external/audio/media/919191"),
                "Bài thử 19A", "Nghệ sĩ", null, 120_000L);
        enter(AccountScope.GUEST);
        MusicDatabase guestDb = app.database;
        int guestFavorites = guestDb.library().favoriteCount(), guestPlaylists = guestDb.library().playlistCount();
        String downloadsBefore = String.valueOf(app.sharedDatabase.downloads().completed().size());

        enter(a);
        assertNotSame(guestDb, app.database);
        assertEquals(0, app.database.library().favoriteCount());
        app.repository.setFavorite(song, true);
        app.personal.create("Playlist A", null, List.of(song));
        app.searchHistory.remember("tim kiem A");
        MusicDatabase aDb = app.database;
        assertEquals(1, aDb.library().favoriteCount());
        assertEquals(1, aDb.library().playlistCount());

        enter(b);
        assertNotSame(aDb, app.database);
        assertEquals(0, app.database.library().favoriteCount());
        assertEquals(0, app.database.library().playlistCount());
        assertFalse(app.searchHistory.terms().contains("tim kiem A"));
        assertEquals("Downloads are shared, never re-downloaded per account", downloadsBefore,
                String.valueOf(app.sharedDatabase.downloads().completed().size()));

        enter(AccountScope.GUEST);
        assertSame(guestDb, app.database);
        assertEquals(guestFavorites, app.database.library().favoriteCount());
        assertEquals(guestPlaylists, app.database.library().playlistCount());
        assertFalse(app.repository.favoriteNow(song.key.storageKey()));

        enter(a);
        assertTrue(app.repository.favoriteNow(song.key.storageKey()));
        assertEquals(1, app.database.library().playlistCount());
        assertTrue(app.searchHistory.terms().contains("tim kiem A"));
    }

    @Test public void guestImportCopiesOnceAndNeverChangesGuest() {
        String guestName = "task19a_guest_" + UUID.randomUUID(), accountName = "task19a_account_" + UUID.randomUUID();
        String mapName = "task19a_map_" + UUID.randomUUID();
        MusicDatabase guest = Room.databaseBuilder(context, MusicDatabase.class, guestName).build();
        MusicDatabase account = Room.databaseBuilder(context, MusicDatabase.class, accountName).build();
        try {
            var g = guest.getOpenHelper().getWritableDatabase();
            for (String key : new String[]{"local:t19-1", "local:t19-2"}) {
                var row = new ContentValues();
                row.put("trackKey", key); row.put("uri", "content://media/external/audio/media/" + key.hashCode());
                row.put("title", "Bài " + key); row.put("imported", 0);
                g.insert("local_tracks", SQLiteDatabase.CONFLICT_ABORT, row);
            }
            g.execSQL("INSERT INTO favorites VALUES('local:t19-1', 10)");
            g.execSQL("INSERT INTO saved_links VALUES('youtube','abc','Link','video',5,NULL)");
            g.execSQL("INSERT INTO listening_history VALUES('local:t19-2', 50)");
            g.execSQL("INSERT INTO listening_events VALUES('e1','local:t19-2','q',40,45,48,8000,10000,0,1,'skip')");
            g.execSQL("INSERT INTO playlists(id,name,createdAt) VALUES(7,'Chung',100)");
            g.execSQL("INSERT INTO playlist_tracks VALUES(7,0,'local:t19-1','x1',1)");
            g.execSQL("INSERT INTO playlist_tracks VALUES(7,1,'local:t19-2','x2',2)");
            g.execSQL("INSERT INTO playlist_covers VALUES(7, X'FFD8FF')");
            var a = account.getOpenHelper().getWritableDatabase();
            a.execSQL("INSERT INTO playlists(id,name,createdAt) VALUES(1,'Chung',200)");
            String guestBefore = dump(guest);

            var prefs = context.getSharedPreferences(mapName, Context.MODE_PRIVATE);
            var first = new GuestImport(guest, account, prefs, "(Khách)").run();
            assertEquals(new GuestImport.Result(1, 1, 1, 1), first);
            assertEquals(1, count(account, "SELECT COUNT(*) FROM playlists WHERE name='Chung (Khách)'"));
            assertEquals("Existing account playlist is never overwritten", 1,
                    count(account, "SELECT COUNT(*) FROM playlists WHERE name='Chung' AND id=1"));
            assertEquals(2, count(account, "SELECT COUNT(*) FROM playlist_tracks pt JOIN playlists p ON p.id=pt.playlistId WHERE p.name='Chung (Khách)'"));
            assertEquals(1, count(account, "SELECT COUNT(*) FROM playlist_covers"));

            g.execSQL("UPDATE listening_history SET playedAt = 90 WHERE trackKey='local:t19-2'");
            g.execSQL("INSERT INTO playlist_tracks VALUES(7,2,'local:t19-1','x3',3)");
            String guestAfterEdit = dump(guest);
            var second = new GuestImport(guest, account, prefs, "(Khách)").run();
            assertTrue("Running the import again adds nothing twice", second.empty());
            assertEquals(2, count(account, "SELECT COUNT(*) FROM playlists"));
            assertEquals(1, count(account, "SELECT COUNT(*) FROM favorites"));
            assertEquals(1, count(account, "SELECT COUNT(*) FROM listening_events"));
            assertEquals(2, count(account, "SELECT COUNT(*) FROM playlist_tracks"));
            assertEquals(90, count(account, "SELECT playedAt FROM listening_history WHERE trackKey='local:t19-2'"));
            assertNotEquals(guestBefore, guestAfterEdit);
            assertEquals("Guest rows are only read", guestAfterEdit, dump(guest));
        } finally {
            guest.close();
            account.close();
            context.deleteDatabase(guestName);
            context.deleteDatabase(accountName);
            context.deleteSharedPreferences(mapName);
        }
    }

    @Test public void signOutClosesTheSpaceAndEveryScreenGoesToLogin() throws Exception {
        enter(AccountScope.GUEST);
        test.runOnMainSync(() -> app.account.leave());
        assertFalse(app.account.ready());
        Instrumentation.ActivityMonitor login = test.addMonitor(LoginActivity.class.getName(), null, false);
        try {
            context.startActivity(new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            var shown = test.waitForMonitorWithTimeout(login, 10_000);
            assertNotNull("Without a chosen space the app must show the login screen", shown);
            shown.finish();
        } finally {
            test.removeMonitor(login);
        }
        enter(AccountScope.GUEST);
        assertTrue(app.account.ready());
    }

    @Test public void firebaseFailuresBecomeVietnameseMessages() {
        assertEquals(R.string.account_error_network, FirebaseAccounts.error(new FirebaseNetworkException("offline")));
        assertEquals(R.string.account_error_network, FirebaseAccounts.error(
                new RuntimeException(new FirebaseNetworkException("offline"))));
        assertEquals(R.string.account_error_exists, FirebaseAccounts.error(
                new FirebaseAuthUserCollisionException("ERROR_EMAIL_ALREADY_IN_USE", "x")));
        assertEquals(R.string.account_error_weak_password, FirebaseAccounts.error(
                new FirebaseAuthWeakPasswordException("ERROR_WEAK_PASSWORD", "x", "short")));
        assertEquals(R.string.account_error_email, FirebaseAccounts.error(
                new FirebaseAuthInvalidCredentialsException("ERROR_INVALID_EMAIL", "x")));
        assertEquals(R.string.account_error_credentials, FirebaseAccounts.error(
                new FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "x")));
        assertEquals(R.string.account_error_generic, FirebaseAccounts.error(new IllegalStateException("x")));
        // A configured build reports the SDK state without throwing; Guest never depends on it.
        FirebaseAccounts.signedInUid();
    }

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion = 29)
    public void switchingWhilePlayingPausesSavesOldAccountAndRestoresPaused() throws Exception {
        AccountScope a = account(), b = account();
        Uri fixture = TestAudioFixture.create(app, "Task19A switch", "NgheNhacTask19A", 30, 440);
        var track = LocalMusicProvider.track(fixture, "Task19A switch", null, null, 30_000L);
        enter(a);
        MusicDatabase aDb = app.database;
        try (ActivityScenario<OfflineMusicActivity> scenario = ActivityScenario.launch(OfflineMusicActivity.class)) {
            scenario.onActivity(host -> app.playback.play(List.of(track), track));
            assertTrue("Native playback starts", waitFor(() -> playing(), 15_000));
            SystemClock.sleep(3_000);
            enter(b);
            assertFalse("Switching account pauses playback", playing());
            MusicDatabase bDb = app.database;
            assertTrue(waitFor(() -> queueSize() == 0, 10_000));
            app.libraryWorker.submit(() -> {}).get(10, TimeUnit.SECONDS);
            String key = track.key.storageKey();
            assertTrue("The old account keeps the listening it had", count(aDb,
                    "SELECT COUNT(*) FROM listening_events WHERE trackKey='" + key + "' AND listenedMs > 0") > 0);
            assertEquals("Nothing from account A leaks into B", 0,
                    count(bDb, "SELECT COUNT(*) FROM listening_events WHERE trackKey='" + key + "'"));

            enter(a);
            assertTrue("A's queue comes back", waitFor(() -> queueSize() == 1, 10_000));
            SystemClock.sleep(1_000);
            assertFalse("Restored paused, never auto-play", playing());
        } finally {
            test.runOnMainSync(() -> app.playback.pauseNativePlayback());
            app.getContentResolver().delete(fixture, null, null);
        }
    }

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion = 29)
    public void signOutNeverOverwritesTheGuestQueue() throws Exception {
        AccountScope a = account();
        var guestQueue = context.getSharedPreferences("native_playback", Context.MODE_PRIVATE);
        String guestBefore = guestQueue.getString("snapshot", null);
        Uri fixture = TestAudioFixture.create(app, "Task19A sign-out", "NgheNhacTask19A", 30, 440);
        var track = LocalMusicProvider.track(fixture, "Task19A sign-out", null, null, 30_000L);
        enter(a);
        try (ActivityScenario<OfflineMusicActivity> scenario = ActivityScenario.launch(OfflineMusicActivity.class)) {
            scenario.onActivity(host -> app.playback.play(List.of(track), track));
            assertTrue(waitFor(this::playing, 15_000));
            test.runOnMainSync(() -> app.account.leave());
            assertFalse(playing());
            assertTrue(waitFor(() -> queueSize() == 0, 10_000));
            SystemClock.sleep(1_500);
            app.snapshotWorker.submit(() -> {}).get(10, TimeUnit.SECONDS);
            assertEquals("Signed-out state must not write into the Guest queue", guestBefore,
                    guestQueue.getString("snapshot", null));
            enter(a);
            assertTrue("The account queue survives sign-out", waitFor(() -> queueSize() == 1, 10_000));
            assertFalse(playing());
        } finally {
            test.runOnMainSync(() -> app.playback.pauseNativePlayback());
            app.getContentResolver().delete(fixture, null, null);
        }
    }

    private boolean playing() {
        AtomicReference<Boolean> value = new AtomicReference<>(false);
        test.runOnMainSync(() -> {
            var state = app.playback.state().getValue();
            value.set(state != null && (state.playing || state.willPlay));
        });
        return value.get();
    }

    private int queueSize() {
        AtomicReference<Integer> value = new AtomicReference<>(-1);
        test.runOnMainSync(() -> {
            var queue = app.playback.queue().getValue();
            value.set(queue == null ? 0 : queue.ordered.size());
        });
        return value.get();
    }

    private static boolean waitFor(BooleanSupplier condition, long timeoutMs) {
        long deadline = SystemClock.elapsedRealtime() + timeoutMs;
        while (SystemClock.elapsedRealtime() < deadline) {
            if (condition.getAsBoolean()) return true;
            SystemClock.sleep(100);
        }
        return condition.getAsBoolean();
    }

    private static long count(MusicDatabase db, String sql) {
        try (var c = db.getOpenHelper().getReadableDatabase().query(sql)) {
            return c.moveToFirst() ? c.getLong(0) : -1;
        }
    }

    private static String dump(MusicDatabase db) {
        var out = new StringBuilder();
        for (String table : new String[]{"local_tracks", "favorites", "saved_links", "listening_history",
                "listening_events", "playlists", "playlist_tracks", "playlist_covers"}) {
            try (var c = db.getOpenHelper().getReadableDatabase().query("SELECT * FROM " + table + " ORDER BY 1, 2")) {
                while (c.moveToNext()) {
                    out.append(table);
                    for (int i = 0; i < c.getColumnCount(); i++) {
                        out.append('|').append(c.getType(i) == android.database.Cursor.FIELD_TYPE_BLOB
                                ? "blob" + c.getBlob(i).length : c.getString(i));
                    }
                    out.append('\n');
                }
            }
        }
        return out.toString();
    }

    private static void delete(File file) {
        File[] children = file.listFiles();
        if (children != null) for (File child : children) delete(child);
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
