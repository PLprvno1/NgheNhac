package com.example.nghenhac.data.database;

import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.List;

public final class LibraryRows {
    private LibraryRows() {}

    public static class PlaylistSummary {
        @Embedded public PlaylistEntity playlist;
        public int trackCount;
    }

    public static class PlaylistEntry {
        @Embedded public PlaylistTrackCrossRef entry;
        @Relation(parentColumn = "trackKey", entityColumn = "trackKey")
        public LocalTrackEntity track;
    }

    public static class PlaylistDetail {
        @Embedded public PlaylistEntity playlist;
        @Relation(parentColumn = "id", entityColumn = "playlistId", entity = PlaylistTrackCrossRef.class)
        public List<PlaylistEntry> entries;
    }

    public static class History {
        public String id;
        public long whenAt;
        public Long listened;
        @Embedded(prefix = "track_") public LocalTrackEntity track;
    }

    public static class StatsRow {
        public long startedAt, listenedMs, plays;
        public String trackKey, title, artist, artwork, uri;
    }
}
