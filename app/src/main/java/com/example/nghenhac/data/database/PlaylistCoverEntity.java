package com.example.nghenhac.data.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(tableName = "playlist_covers", foreignKeys = @ForeignKey(entity = PlaylistEntity.class,
        parentColumns = "id", childColumns = "playlistId", onDelete = ForeignKey.CASCADE))
public class PlaylistCoverEntity {
    @PrimaryKey public long playlistId;
    @NonNull public byte[] jpeg = new byte[0];
}
