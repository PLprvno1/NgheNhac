package com.example.nghenhac.data.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "listening_events", indices = {@Index("trackKey"), @Index("startedAt")},
        foreignKeys = @ForeignKey(entity = LocalTrackEntity.class, parentColumns = "trackKey",
                childColumns = "trackKey", onDelete = ForeignKey.CASCADE))
public class ListeningEventEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String trackKey = "";
    @NonNull public String queueId = "";
    public long startedAt;
    public long checkpointAt;
    public Long endedAt;
    public long listenedMs;
    public Long durationMs;
    public boolean completed;
    public boolean qualified;
    public String endReason;
}
