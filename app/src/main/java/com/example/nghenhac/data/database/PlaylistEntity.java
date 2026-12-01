package com.example.nghenhac.data.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "playlists")
public class PlaylistEntity {
    @PrimaryKey(autoGenerate = true) public long id;
    @NonNull public String name = "";
    public long createdAt;
    public String description;
    public Long updatedAt;
    public Long coverRevision;
}
