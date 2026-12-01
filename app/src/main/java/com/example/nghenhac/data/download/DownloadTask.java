package com.example.nghenhac.data.download;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "download_tasks", indices = @Index(value = "sourceKey", unique = true))
public class DownloadTask {
    public static final String RESOLVING = "RESOLVING", QUEUED = "QUEUED", CONNECTING = "CONNECTING", DOWNLOADING = "DOWNLOADING",
            VALIDATING = "VALIDATING", VALIDATING_INPUT = "VALIDATING_INPUT", CONVERTING = "CONVERTING",
            VALIDATING_OUTPUT = "VALIDATING_OUTPUT", SAVING = "SAVING", COMPLETED = "COMPLETED",
            FAILED = "FAILED", CANCELLED = "CANCELLED";
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String sourceKey = "";
    @NonNull public String url = "";
    @NonNull public String title = "";
    @NonNull public String state = QUEUED;
    public String artist, album, localUri, trackKey, mime, failure;
    public long bytes, total, createdAt, completedAt, durationMs;
    public int attempts;

    public boolean pending() { return !terminal(state); }
    public static boolean terminal(String state) {
        return COMPLETED.equals(state) || FAILED.equals(state) || CANCELLED.equals(state);
    }
}

