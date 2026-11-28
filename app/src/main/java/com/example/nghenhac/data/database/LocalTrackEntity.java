package com.example.nghenhac.data.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_tracks")
public class LocalTrackEntity {
    @PrimaryKey @NonNull public String trackKey = "";
    @NonNull public String uri = "";
    @NonNull public String title = "";
    public String artist;
    public String album;
    public String artwork;
    public Long durationMs;
    public boolean imported;
}
