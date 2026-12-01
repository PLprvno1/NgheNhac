package com.example.nghenhac.data.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.annotation.NonNull;

import com.example.nghenhac.data.download.DownloadDao;
import com.example.nghenhac.data.download.DownloadTask;

@Database(version = 3, exportSchema = true, entities = {LocalTrackEntity.class, FavoriteEntity.class,
        PlaylistEntity.class, PlaylistTrackCrossRef.class, ListeningHistoryEntity.class,
        PlaylistCoverEntity.class, ListeningEventEntity.class, SavedLinkEntity.class, DownloadTask.class})
public abstract class MusicDatabase extends RoomDatabase {
    public abstract LibraryDao library();
    public abstract DownloadDao downloads();

    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE download_tasks (id TEXT NOT NULL PRIMARY KEY, sourceKey TEXT NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, state TEXT NOT NULL, artist TEXT, album TEXT, localUri TEXT, trackKey TEXT, mime TEXT, failure TEXT, bytes INTEGER NOT NULL, total INTEGER NOT NULL, createdAt INTEGER NOT NULL, completedAt INTEGER NOT NULL, durationMs INTEGER NOT NULL, attempts INTEGER NOT NULL)");
            db.execSQL("CREATE UNIQUE INDEX index_download_tasks_sourceKey ON download_tasks(sourceKey)");
        }
    };

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE playlists ADD COLUMN description TEXT");
            db.execSQL("ALTER TABLE playlists ADD COLUMN updatedAt INTEGER");
            db.execSQL("ALTER TABLE playlists ADD COLUMN coverRevision INTEGER");
            db.execSQL("ALTER TABLE playlist_tracks ADD COLUMN entryId TEXT NOT NULL DEFAULT ''");
            db.execSQL("UPDATE playlist_tracks SET entryId = playlistId || ':' || position");
            db.execSQL("ALTER TABLE playlist_tracks ADD COLUMN addedAt INTEGER");
            db.execSQL("CREATE UNIQUE INDEX index_playlist_tracks_entryId ON playlist_tracks(entryId)");
            db.execSQL("CREATE TABLE playlist_covers (playlistId INTEGER NOT NULL PRIMARY KEY, jpeg BLOB NOT NULL, FOREIGN KEY(playlistId) REFERENCES playlists(id) ON DELETE CASCADE)");
            db.execSQL("CREATE TABLE listening_events (id TEXT NOT NULL PRIMARY KEY, trackKey TEXT NOT NULL, queueId TEXT NOT NULL, startedAt INTEGER NOT NULL, checkpointAt INTEGER NOT NULL, endedAt INTEGER, listenedMs INTEGER NOT NULL, durationMs INTEGER, completed INTEGER NOT NULL, qualified INTEGER NOT NULL, endReason TEXT, FOREIGN KEY(trackKey) REFERENCES local_tracks(trackKey) ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX index_listening_events_trackKey ON listening_events(trackKey)");
            db.execSQL("CREATE INDEX index_listening_events_startedAt ON listening_events(startedAt)");
            db.execSQL("CREATE TABLE saved_links (source TEXT NOT NULL, locator TEXT NOT NULL, label TEXT NOT NULL, kind TEXT NOT NULL, savedAt INTEGER NOT NULL, expiresAt INTEGER, PRIMARY KEY(source, locator))");
        }
    };
}
