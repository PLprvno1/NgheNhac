package com.example.nghenhac.data.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;

@Database(version = 1, exportSchema = true, entities = {LocalTrackEntity.class, FavoriteEntity.class,
        PlaylistEntity.class, PlaylistTrackCrossRef.class, ListeningHistoryEntity.class})
public abstract class MusicDatabase extends RoomDatabase {
    public abstract LibraryDao library();
}
