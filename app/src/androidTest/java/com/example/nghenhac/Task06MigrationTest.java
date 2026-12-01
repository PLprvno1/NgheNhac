package com.example.nghenhac;

import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.data.database.MusicDatabase;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task06MigrationTest {
    @Test public void migrationKeepsLegacyRowsOrderAndForeignKeys() {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String name = "migration-06-" + UUID.randomUUID() + ".db";
        var path = context.getDatabasePath(name);
        assertTrue(path.getParentFile().isDirectory() || path.getParentFile().mkdirs());
        try (var old = SQLiteDatabase.openOrCreateDatabase(path, null)) {
            old.execSQL("CREATE TABLE local_tracks (trackKey TEXT NOT NULL PRIMARY KEY, uri TEXT NOT NULL, title TEXT NOT NULL, artist TEXT, album TEXT, artwork TEXT, durationMs INTEGER, imported INTEGER NOT NULL)");
            old.execSQL("CREATE TABLE favorites (trackKey TEXT NOT NULL PRIMARY KEY, addedAt INTEGER NOT NULL, FOREIGN KEY(trackKey) REFERENCES local_tracks(trackKey) ON DELETE CASCADE)");
            old.execSQL("CREATE TABLE playlists (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, createdAt INTEGER NOT NULL)");
            old.execSQL("CREATE TABLE playlist_tracks (playlistId INTEGER NOT NULL, position INTEGER NOT NULL, trackKey TEXT NOT NULL, PRIMARY KEY(playlistId, position), FOREIGN KEY(playlistId) REFERENCES playlists(id) ON DELETE CASCADE, FOREIGN KEY(trackKey) REFERENCES local_tracks(trackKey) ON DELETE CASCADE)");
            old.execSQL("CREATE INDEX index_playlist_tracks_trackKey ON playlist_tracks(trackKey)");
            old.execSQL("CREATE TABLE listening_history (trackKey TEXT NOT NULL PRIMARY KEY, playedAt INTEGER NOT NULL, FOREIGN KEY(trackKey) REFERENCES local_tracks(trackKey) ON DELETE CASCADE)");
            old.execSQL("CREATE INDEX index_listening_history_playedAt ON listening_history(playedAt)");
            old.execSQL("INSERT INTO local_tracks (trackKey,uri,title,imported) VALUES ('a','content://fixture/a','Fixture A',1),('b','content://fixture/b','Fixture B',0)");
            old.execSQL("INSERT INTO favorites VALUES ('a',123)");
            old.execSQL("INSERT INTO listening_history VALUES ('a',456)");
            old.execSQL("INSERT INTO playlists VALUES (17,'Playlist bản cũ',321), (18,'Playlist khác',654)");
            old.execSQL("INSERT INTO playlist_tracks VALUES (17,0,'a'),(17,1,'b'),(17,4,'a'),(18,0,'b')");
            old.setVersion(1);
        }
        var room = Room.databaseBuilder(context, MusicDatabase.class, name)
                .addMigrations(MusicDatabase.MIGRATION_1_2, MusicDatabase.MIGRATION_2_3).build();
        try {
            var db = room.getOpenHelper().getWritableDatabase();
            assertEquals(3, db.getVersion());
            assertEquals(0, count(db, "SELECT count(*) FROM download_tasks"));
            assertEquals(2, count(db,"SELECT count(*) FROM local_tracks"));
            assertEquals(123, count(db,"SELECT addedAt FROM favorites WHERE trackKey='a'"));
            assertEquals(456, count(db,"SELECT playedAt FROM listening_history WHERE trackKey='a'"));
            assertEquals(0, count(db,"SELECT count(*) FROM listening_events"));
            assertEquals(1, count(db, "SELECT count(*) FROM playlists WHERE id=17 AND createdAt=321 AND name='Playlist bản cũ' AND description IS NULL"));
            var dao = room.library();
            var entries = dao.playlistEntries(17);
            assertEquals(List.of(0, 1, 4), entries.stream().map(e -> e.position).collect(java.util.stream.Collectors.toList()));
            assertEquals(List.of("a", "b", "a"), entries.stream().map(e -> e.trackKey).collect(java.util.stream.Collectors.toList()));
            var ids = entries.stream().map(e -> e.entryId).collect(java.util.stream.Collectors.toList());
            assertEquals(3, new java.util.HashSet<>(ids).size());
            assertTrue(dao.reorderPlaylist(17, ids, List.of(ids.get(2), ids.get(0), ids.get(1)), 890));
            assertFalse(dao.reorderPlaylist(17, ids, ids, 891));
            assertTrue(dao.removePlaylistEntry(17, ids.get(0), 900));
            assertEquals(ids.get(2), dao.playlistEntries(17).get(0).entryId);
            assertThrows(SQLiteConstraintException.class, () -> db.execSQL(
                    "INSERT INTO playlist_tracks (playlistId, position, trackKey,entryId) VALUES (19,1,'a','invalid')"));
            assertEquals(1, dao.deletePlaylist(17));
            assertEquals(0, dao.playlistEntries(17).size());
            assertEquals(1, dao.playlistEntries(18).size());
            assertEquals(2, count(db,"SELECT count(*) FROM local_tracks"));
            assertEquals(1, count(db,"SELECT count(*) FROM favorites"));
            assertEquals(1, count(db,"SELECT count(*) FROM listening_history"));
            db.execSQL("INSERT INTO listening_events (id,trackKey,queueId,startedAt,checkpointAt,listenedMs,completed,qualified) VALUES ('event','a','queue',802,804,2,0,0)");
            dao.clearHistory();
            dao.updateListeningEvent("event", 805, null, 3, null, false, false, null);
            assertEquals(0, count(db,"SELECT count(*) FROM listening_history"));
            assertEquals(0, count(db,"SELECT count(*) FROM listening_events"));
            assertEquals(1, count(db,"SELECT count(*) FROM favorites"));
            assertEquals(1, count(db,"SELECT count(*) FROM playlists"));
        } finally { room.close(); context.deleteDatabase(name); }
    }

    private static long count(SupportSQLiteDatabase db, String sql) {
        try (var cursor = db.query(sql)) {
            assertTrue(cursor.moveToFirst());
            return cursor.getLong(0);
        }
    }
}
