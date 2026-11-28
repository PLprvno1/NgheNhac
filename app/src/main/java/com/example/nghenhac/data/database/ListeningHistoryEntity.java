package com.example.nghenhac.data.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "listening_history", indices = @Index("playedAt"),
        foreignKeys = @ForeignKey(entity = LocalTrackEntity.class, parentColumns = "trackKey",
                childColumns = "trackKey", onDelete = ForeignKey.CASCADE))
public class ListeningHistoryEntity {
    @PrimaryKey @NonNull public String trackKey = "";
    public long playedAt;
}
