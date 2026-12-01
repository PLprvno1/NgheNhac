package com.example.nghenhac.data.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(tableName = "playlist_tracks", primaryKeys = {"playlistId", "position"},
        indices = {@Index("trackKey"), @Index(value = "entryId", unique = true)},
        foreignKeys = {
            @ForeignKey(entity = PlaylistEntity.class, parentColumns = "id",
                    childColumns = "playlistId", onDelete = ForeignKey.CASCADE),
            @ForeignKey(entity = LocalTrackEntity.class, parentColumns = "trackKey",
                    childColumns = "trackKey", onDelete = ForeignKey.CASCADE)
        })
public class PlaylistTrackCrossRef {
    public long playlistId;
    public int position;
    @NonNull public String trackKey = "";
    @ColumnInfo(defaultValue = "''") @NonNull public String entryId = "";
    public Long addedAt;
}
