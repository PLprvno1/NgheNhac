package com.example.nghenhac.data.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Upsert;

import java.util.List;

@Dao
public abstract class LibraryDao {
    @Query("SELECT * FROM local_tracks WHERE imported = 1")
    public abstract List<LocalTrackEntity> imports();

    @Query("SELECT local_tracks.* FROM local_tracks JOIN favorites USING (trackKey) ORDER BY addedAt DESC")
    public abstract LiveData<List<LocalTrackEntity>> favorites();

    @Query("SELECT local_tracks.* FROM local_tracks JOIN listening_history USING (trackKey) ORDER BY playedAt DESC LIMIT 10")
    public abstract LiveData<List<LocalTrackEntity>> recent();

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    public abstract LiveData<List<PlaylistEntity>> playlists();

    @Upsert public abstract void importTrack(LocalTrackEntity track);
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract void ensureTrack(LocalTrackEntity track);
    @Upsert abstract void insertFavorite(FavoriteEntity favorite);
    @Upsert abstract void insertHistory(ListeningHistoryEntity history);

    @Query("DELETE FROM favorites WHERE trackKey = :key")
    abstract int removeFavorite(String key);

    @Transaction
    public void setFavorite(LocalTrackEntity track, boolean enabled, long now) {
        if (!enabled) {
            removeFavorite(track.trackKey);
            return;
        }
        ensureTrack(track);
        FavoriteEntity favorite = new FavoriteEntity();
        favorite.trackKey = track.trackKey;
        favorite.addedAt = now;
        insertFavorite(favorite);
    }

    @Transaction
    public void recordPlayback(LocalTrackEntity track, long now) {
        ensureTrack(track);
        ListeningHistoryEntity history = new ListeningHistoryEntity();
        history.trackKey = track.trackKey;
        history.playedAt = now;
        insertHistory(history);
    }
}
