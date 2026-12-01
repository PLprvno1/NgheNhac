package com.example.nghenhac.data.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;

@Entity(tableName = "saved_links", primaryKeys = {"source", "locator"})
public class SavedLinkEntity {
    @NonNull public String source = "";
    @NonNull public String locator = "";
    @NonNull public String label = "";
    @NonNull public String kind = "";
    public long savedAt;
    public Long expiresAt;
}
