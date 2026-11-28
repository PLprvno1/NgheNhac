package com.example.nghenhac.data.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(tableName = "favorites", foreignKeys = @ForeignKey(entity = LocalTrackEntity.class,
        parentColumns = "trackKey", childColumns = "trackKey", onDelete = ForeignKey.CASCADE))
public class FavoriteEntity {
    @PrimaryKey @NonNull public String trackKey = "";
    public long addedAt;
}
