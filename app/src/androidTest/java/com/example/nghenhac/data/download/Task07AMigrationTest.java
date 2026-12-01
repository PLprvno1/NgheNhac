package com.example.nghenhac.data.download;

import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.data.database.MusicDatabase;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task07AMigrationTest {
    @Test public void versionTwoPreservesEveryLibraryTable() {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String name = "migration-07a-" + UUID.randomUUID() + ".db";
        var file = context.getDatabasePath(name);
        assertTrue(file.getParentFile().isDirectory() || file.getParentFile().mkdirs());
        try (var old = SQLiteDatabase.openOrCreateDatabase(file, null)) {
            // Frozen DDL from Room's exported schema 2.
            for (String sql : List.of(
                    "CREATE TABLE IF NOT EXISTS local_tracks (trackKey TEXT NOT NULL, uri TEXT NOT NULL, title TEXT NOT NULL, artist TEXT, album TEXT, artwork TEXT, durationMs INTEGER, imported INTEGER NOT NULL, PRIMARY KEY(trackKey))",
                    "CREATE TABLE IF NOT EXISTS favorites (trackKey TEXT NOT NULL, addedAt INTEGER NOT NULL, PRIMARY KEY(trackKey), FOREIGN KEY(trackKey) REFERENCES local_tracks(trackKey) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE TABLE IF NOT EXISTS playlists (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, createdAt INTEGER NOT NULL, description TEXT, updatedAt INTEGER, coverRevision INTEGER)",
                    "CREATE TABLE IF NOT EXISTS playlist_tracks (playlistId INTEGER NOT NULL, position INTEGER NOT NULL, trackKey TEXT NOT NULL, entryId TEXT NOT NULL DEFAULT '', addedAt INTEGER, PRIMARY KEY(playlistId, position), FOREIGN KEY(playlistId) REFERENCES playlists(id) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(trackKey) REFERENCES local_tracks(trackKey) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS index_playlist_tracks_trackKey ON playlist_tracks (trackKey)",
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_playlist_tracks_entryId ON playlist_tracks (entryId)",
                    "CREATE TABLE IF NOT EXISTS listening_history (trackKey TEXT NOT NULL, playedAt INTEGER NOT NULL, PRIMARY KEY(trackKey), FOREIGN KEY(trackKey) REFERENCES local_tracks(trackKey) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS index_listening_history_playedAt ON listening_history (playedAt)",
                    "CREATE TABLE IF NOT EXISTS playlist_covers (playlistId INTEGER NOT NULL, jpeg BLOB NOT NULL, PRIMARY KEY(playlistId), FOREIGN KEY(playlistId) REFERENCES playlists(id) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE TABLE IF NOT EXISTS listening_events (id TEXT NOT NULL, trackKey TEXT NOT NULL, queueId TEXT NOT NULL, startedAt INTEGER NOT NULL, checkpointAt INTEGER NOT NULL, endedAt INTEGER, listenedMs INTEGER NOT NULL, durationMs INTEGER, completed INTEGER NOT NULL, qualified INTEGER NOT NULL, endReason TEXT, PRIMARY KEY(id), FOREIGN KEY(trackKey) REFERENCES local_tracks(trackKey) ON UPDATE NO ACTION ON DELETE CASCADE )",
                    "CREATE INDEX IF NOT EXISTS index_listening_events_trackKey ON listening_events (trackKey)",
                    "CREATE INDEX IF NOT EXISTS index_listening_events_startedAt ON listening_events (startedAt)",
                    "CREATE TABLE IF NOT EXISTS saved_links (source TEXT NOT NULL, locator TEXT NOT NULL, label TEXT NOT NULL, kind TEXT NOT NULL, savedAt INTEGER NOT NULL, expiresAt INTEGER, PRIMARY KEY(source, locator))"
            )) old.execSQL(sql);
            old.execSQL("INSERT INTO local_tracks VALUES ('LOCAL:demo','content://fixture/demo','Demo','Artist',NULL,NULL,60000,1)");
            old.execSQL("INSERT INTO favorites VALUES ('LOCAL:demo',19)");
            old.execSQL("INSERT INTO playlists VALUES (2,'Demo',21,'Memo',31,41)");
            old.execSQL("INSERT INTO playlist_tracks VALUES (2,0,'LOCAL:demo','entry',51)");
            old.execSQL("INSERT INTO playlist_covers VALUES (2,X'000102')");
            old.execSQL("INSERT INTO listening_history VALUES ('LOCAL:demo',61)");
            old.execSQL("INSERT INTO listening_events VALUES ('event','LOCAL:demo','entry',71,72,73,30000,60000,0,1,'PAUSED')");
            old.execSQL("INSERT INTO saved_links VALUES ('YOUTUBE','fixture','Saved','VIDEO',83,93)");
            old.setVersion(2);
        }
        var room = Room.databaseBuilder(context, MusicDatabase.class, name)
                .addMigrations(MusicDatabase.MIGRATION_2_3).build();
        try {
            var database = room.getOpenHelper().getWritableDatabase();
            assertEquals(3, database.getVersion());
            for (String sql : List.of(
                    "SELECT COUNT(*) FROM local_tracks WHERE imported=1 AND durationMs=60000",
                    "SELECT COUNT(*) FROM favorites WHERE addedAt=19",
                    "SELECT COUNT(*) FROM playlists WHERE description='Memo' AND coverRevision=41",
                    "SELECT COUNT(*) FROM playlist_tracks WHERE entryId='entry' AND addedAt=51",
                    "SELECT COUNT(*) FROM playlist_covers WHERE hex(jpeg)='000102'",
                    "SELECT COUNT(*) FROM listening_history WHERE playedAt=61",
                    "SELECT COUNT(*) FROM listening_events WHERE listenedMs=30000 AND qualified=1",
                    "SELECT COUNT(*) FROM saved_links WHERE label='Saved' AND expiresAt=93"
            )) {
                try (var rows = database.query(sql)) { assertTrue(rows.moveToFirst()); assertEquals(1, rows.getInt(0)); }
            }
            try (var rows = database.query("SELECT COUNT(*) FROM download_tasks")) {
                assertTrue(rows.moveToFirst());
                assertEquals(0, rows.getInt(0));
            }
        } finally { room.close(); context.deleteDatabase(name); }
    }
}

