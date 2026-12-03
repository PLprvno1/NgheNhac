package com.example.nghenhac.ui.library;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/** TASK16 library experience. Uses the device's own tracks read-only; every fixture row is removed again. */
@RunWith(AndroidJUnit4.class)
public class Task16LibraryTest {
    private static final String TAG = "Task16";
    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app = MusicApplication.from(inst.getTargetContext());

    private java.util.Set<String> trackRows() {
        var out = new HashSet<String>();
        try (var c = app.database.getOpenHelper().getReadableDatabase().query("SELECT trackKey FROM local_tracks")) {
            while (c.moveToNext()) out.add(c.getString(0));
        }
        return out;
    }

    /** Remove local_tracks rows this test created that nothing references (favourite metadata side effect). */
    private void dropCreatedRows(java.util.Set<String> before) {
        var db = app.database.getOpenHelper().getWritableDatabase();
        for (String key : trackRows()) {
            if (before.contains(key)) continue;
            db.execSQL("DELETE FROM local_tracks WHERE trackKey=? AND imported=0 "
                    + "AND trackKey NOT IN (SELECT trackKey FROM favorites) AND trackKey NOT IN (SELECT trackKey FROM playlist_tracks) "
                    + "AND trackKey NOT IN (SELECT trackKey FROM listening_history) AND trackKey NOT IN (SELECT trackKey FROM listening_events)",
                    new Object[]{key});
        }
    }

    /** Exact listening state (event ids + history rows) so playback done by a test can be undone precisely. */
    private java.util.Map<String, Long> history() {
        var out = new java.util.HashMap<String, Long>();
        try (var c = app.database.getOpenHelper().getReadableDatabase().query("SELECT trackKey, playedAt FROM listening_history")) {
            while (c.moveToNext()) out.put(c.getString(0), c.getLong(1));
        }
        return out;
    }

    private java.util.Set<String> events() {
        var out = new HashSet<String>();
        try (var c = app.database.getOpenHelper().getReadableDatabase().query("SELECT id FROM listening_events")) {
            while (c.moveToNext()) out.add(c.getString(0));
        }
        return out;
    }

    private void restoreListening(java.util.Set<String> eventsBefore, java.util.Map<String, Long> historyBefore) {
        var db = app.database.getOpenHelper().getWritableDatabase();
        for (String id : events()) if (!eventsBefore.contains(id)) db.execSQL("DELETE FROM listening_events WHERE id=?", new Object[]{id});
        for (var row : history().entrySet()) {
            Long old = historyBefore.get(row.getKey());
            if (old == null) db.execSQL("DELETE FROM listening_history WHERE trackKey=?", new Object[]{row.getKey()});
            else if (!old.equals(row.getValue()))
                db.execSQL("UPDATE listening_history SET playedAt=? WHERE trackKey=?", new Object[]{old, row.getKey()});
        }
    }

    private List<MusicTrack> device() {
        var rows = app.repository.localTracks();
        Assume.assumeTrue("needs at least two device tracks", rows.size() >= 2);
        return rows;
    }

    @Test public void groupsUseOnlyDeviceTracksAndSoundCloudMetadataStaysOut() {
        // Fixture: a SoundCloud favourite (metadata row in local_tracks) must never show in device groups.
        var sc = SoundCloudIdentity.track("https://soundcloud.com/task16/fixture", "TASK16 fixture", "Task16 Artist", null, 60_000L);
        app.repository.setFavorites(List.of(sc), true);
        try {
            var tracks = device();
            var facts = app.repository.libraryFacts();
            assertTrue(tracks.stream().allMatch(t -> t.key.source == MusicSource.LOCAL));
            assertTrue(tracks.stream().noneMatch(t -> "Task16 Artist".equals(t.artistOrChannel)));
            int withFolder = 0;
            for (var kind : LibraryGroups.Kind.values()) {
                var groups = LibraryGroups.groups(kind, tracks, t -> facts.getOrDefault(t.sourceUri, com.example.nghenhac.data.local.LibraryFacts.NONE));
                int members = groups.stream().mapToInt(g -> g.tracks().size()).sum();
                assertEquals("every device track in exactly one " + kind + " group", tracks.size(), members);
                var keys = new HashSet<String>();
                groups.forEach(g -> g.tracks().forEach(t -> assertTrue("no track merged/duplicated", keys.add(t.key.storageKey()))));
                Log.i(TAG, kind + " groups=" + groups.size() + " names=" + groups.stream().map(LibraryGroups.Group::name).toList());
            }
            for (var t : tracks) if (!facts.getOrDefault(t.sourceUri, com.example.nghenhac.data.local.LibraryFacts.NONE).folder().isEmpty()) withFolder++;
            Log.i(TAG, "tracks=" + tracks.size() + " withFolder=" + withFolder);
            assertTrue("MediaStore folder facts available", withFolder > 0);
        } finally {
            app.repository.setFavorites(List.of(sc), false);
        }
        assertFalse(app.database.library().favoriteKeys().contains(sc.key.storageKey()));
    }

    @Test public void batchFavoritesAndPlaylistUseOneTransactionAndKeepExistingData() {
        var tracks = device().subList(0, 2);
        var before = new HashSet<>(app.database.library().favoriteKeys());
        var rowsBefore = trackRows();
        long playlist = app.personal.create("TASK16 fixture playlist", null, List.of());
        try {
            app.repository.setFavorites(tracks, true);
            var after = new HashSet<>(app.database.library().favoriteKeys());
            for (var t : tracks) assertTrue(after.contains(t.key.storageKey()));
            assertEquals(2, app.personal.add(List.of(playlist), tracks));
            assertEquals("duplicates are not re-added", 0, app.personal.add(List.of(playlist), tracks));
            var entries = app.database.library().playlistEntries(playlist);
            assertEquals(2, entries.size());
            assertEquals(tracks.get(0).key.storageKey(), entries.get(0).trackKey);
        } finally {
            app.personal.delete(playlist);
            var added = tracks.stream().filter(t -> !before.contains(t.key.storageKey())).toList();
            if (!added.isEmpty()) app.repository.setFavorites(added, false);
            dropCreatedRows(rowsBefore);
        }
        assertEquals(before, new HashSet<>(app.database.library().favoriteKeys()));
        assertEquals(rowsBefore, trackRows());
    }

    @Test public void sortChoicePersistsAcrossScreens() {
        var prefs = app.getSharedPreferences(LibraryViewModel.PREFS, 0);
        var saved = prefs.getAll();
        try {
            var first = new LibraryViewModel(app);
            first.sort(LibraryGroups.SortKey.DURATION, true);
            first.scope(5);
            var second = new LibraryViewModel(app);
            assertEquals(LibraryGroups.SortKey.DURATION, second.sortKey());
            assertTrue(second.sortDescending());
            assertEquals(5, second.scope());
        } finally {
            var edit = prefs.edit().clear();
            saved.forEach((k, v) -> {
                if (v instanceof Integer i) edit.putInt(k, i);
                else if (v instanceof Boolean b) edit.putBoolean(k, b);
                else if (v instanceof String s) edit.putString(k, s);
            });
            edit.commit();
        }
    }

    @Test public void groupDetailMultiSelectAndPlayAll() {
        var tracks = device();
        var facts = app.repository.libraryFacts();
        var groups = LibraryGroups.groups(LibraryGroups.Kind.FOLDER, tracks,
                t -> facts.getOrDefault(t.sourceUri, com.example.nghenhac.data.local.LibraryFacts.NONE));
        var group = groups.stream().filter(g -> g.tracks().size() >= 2).findFirst().orElse(null);
        Assume.assumeTrue("needs a folder with two tracks", group != null);
        var intent = new Intent(app, LibraryGroupActivity.class).putExtra("kind", "FOLDER").putExtra("key", group.key())
                .putExtra("name", group.name());
        var before = new HashSet<>(app.database.library().favoriteKeys());
        var rowsBefore = trackRows();
        var eventsBefore = events();
        var historyBefore = history();
        try (ActivityScenario<LibraryGroupActivity> scenario = ActivityScenario.launch(intent)) {
            long end = SystemClock.elapsedRealtime() + 15_000;
            var count = new AtomicReference<Integer>(0);
            var laidOut = new AtomicReference<Boolean>(false);
            while ((count.get() < 2 || !laidOut.get()) && SystemClock.elapsedRealtime() < end) {
                scenario.onActivity(a -> {
                    RecyclerView list = a.findViewById(R.id.entries);
                    count.set(list.getAdapter().getItemCount());
                    laidOut.set(list.findViewHolderForAdapterPosition(1) != null); // rows bound, not just submitted
                });
                SystemClock.sleep(200);
            }
            scenario.onActivity(a -> {
                RecyclerView list = a.findViewById(R.id.entries);
                Log.i(TAG, "list height=" + list.getHeight() + " children=" + list.getChildCount() + " count="
                        + list.getAdapter().getItemCount() + " pending=" + list.hasPendingAdapterUpdates()
                        + " focus=" + a.hasWindowFocus() + " state=" + a.getLifecycle().getCurrentState());
            });
            assertEquals(group.tracks().size(), (int) count.get());
            var selected = new AtomicReference<Integer>();
            scenario.onActivity(a -> {
                RecyclerView list = a.findViewById(R.id.entries);
                // Take both rows first: the long-press re-binds the list (pending adapter update).
                var first = list.findViewHolderForAdapterPosition(0).itemView;
                var second = list.findViewHolderForAdapterPosition(1).itemView;
                first.performLongClick();
                second.performClick();
                selected.set(((android.widget.TextView) a.findViewById(R.id.selection_count)).getText().length());
                assertEquals(android.view.View.VISIBLE, a.findViewById(R.id.selection_bar).getVisibility());
                a.findViewById(R.id.selection_favorite).performClick();
            });
            end = SystemClock.elapsedRealtime() + 10_000;
            int favoritesAdded = 0;
            while (SystemClock.elapsedRealtime() < end) {
                var now = new HashSet<>(app.database.library().favoriteKeys());
                now.removeAll(before);
                favoritesAdded = now.size();
                long expected = group.tracks().stream().limit(2).filter(t -> !before.contains(t.key.storageKey())).count();
                if (favoritesAdded == expected) break;
                SystemClock.sleep(200);
            }
            Log.i(TAG, "multi-select favourites added=" + favoritesAdded);
            scenario.onActivity(a -> {
                assertEquals(android.view.View.GONE, a.findViewById(R.id.selection_bar).getVisibility());
                a.findViewById(R.id.play_all).performClick();
            });
            end = SystemClock.elapsedRealtime() + 15_000;
            var playing = new AtomicReference<Boolean>(false);
            while (!playing.get() && SystemClock.elapsedRealtime() < end) {
                inst.runOnMainSync(() -> playing.set(app.playback.state().getValue() != null && app.playback.state().getValue().playing));
                SystemClock.sleep(200);
            }
            assertTrue("Play all from the group", playing.get());
            var queue = new AtomicReference<Integer>();
            inst.runOnMainSync(() -> queue.set(app.playback.queue().getValue() == null ? -1 : app.playback.queue().getValue().ordered.size()));
            Log.i(TAG, "group play all queue=" + queue.get() + " group=" + group.tracks().size());
            assertEquals(group.tracks().size(), (int) queue.get());
        } finally {
            inst.runOnMainSync(app.playback::pauseNativePlayback);
            var added = tracks.stream().filter(t -> !before.contains(t.key.storageKey())
                    && app.database.library().favoriteKeys().contains(t.key.storageKey())).toList();
            if (!added.isEmpty()) app.repository.setFavorites(added, false);
            SystemClock.sleep(1_000); // let the paused event checkpoint land before restoring
            restoreListening(eventsBefore, historyBefore);
            dropCreatedRows(rowsBefore);
        }
        assertEquals(before, new HashSet<>(app.database.library().favoriteKeys()));
        assertEquals(eventsBefore, events());
        assertEquals(historyBefore, history());
        assertEquals(rowsBefore, trackRows());
    }
}
