package com.example.nghenhac.account;

import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.WorkerThread;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.nghenhac.data.database.MusicDatabase;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * TASK 19A: copy Guest data into the signed-in account on request. Guest rows are only read, never changed or
 * removed. Everything is merged by identity so running the import again adds nothing twice:
 * favorites / saved links / local_tracks by primary key, listening events by their UUID, history keeps the latest
 * playedAt, and each Guest playlist is remembered (prefs mapping) so a re-import only appends missing tracks.
 */
public final class GuestImport {
    public record Result(int favorites, int playlists, int links, int events) {
        public boolean empty() { return favorites == 0 && playlists == 0 && links == 0 && events == 0; }
    }

    private final MusicDatabase guest, account;
    private final SharedPreferences mapping;
    private final String guestSuffix;

    public GuestImport(MusicDatabase guest, MusicDatabase account, SharedPreferences mapping, String guestSuffix) {
        if (guest == account) throw new IllegalArgumentException("Guest cannot import into itself");
        this.guest = guest;
        this.account = account;
        this.mapping = mapping;
        this.guestSuffix = guestSuffix;
    }

    // commit(): runs on a worker thread; the playlist mapping must be durable before the result is reported.
    @android.annotation.SuppressLint("ApplySharedPref")
    @WorkerThread public Result run() {
        SupportSQLiteDatabase from = guest.getOpenHelper().getReadableDatabase();
        SupportSQLiteDatabase to = account.getOpenHelper().getWritableDatabase();
        var favorites = rows(from, "SELECT * FROM favorites");
        var links = rows(from, "SELECT * FROM saved_links");
        var events = rows(from, "SELECT * FROM listening_events");
        var history = rows(from, "SELECT * FROM listening_history");
        var playlists = rows(from, "SELECT * FROM playlists ORDER BY id");
        var entries = rows(from, "SELECT * FROM playlist_tracks ORDER BY playlistId, position");
        Set<String> keys = new LinkedHashSet<>();
        for (var list : List.of(favorites, events, history, entries)) for (var row : list) keys.add(row.getAsString("trackKey"));
        var tracks = new ArrayList<ContentValues>();
        for (String key : keys) tracks.addAll(rows(from, "SELECT * FROM local_tracks WHERE trackKey = ?", key));

        int[] counts = new int[4];
        var newMappings = new ArrayList<String[]>();
        account.runInTransaction(() -> {
            for (var row : tracks) to.insert("local_tracks", SQLiteDatabase.CONFLICT_IGNORE, row);
            for (var row : favorites) if (to.insert("favorites", SQLiteDatabase.CONFLICT_IGNORE, row) != -1) counts[0]++;
            for (var row : links) if (to.insert("saved_links", SQLiteDatabase.CONFLICT_IGNORE, row) != -1) counts[2]++;
            for (var row : events) if (to.insert("listening_events", SQLiteDatabase.CONFLICT_IGNORE, row) != -1) counts[3]++;
            for (var row : history) {
                if (to.insert("listening_history", SQLiteDatabase.CONFLICT_IGNORE, row) == -1) {
                    to.execSQL("UPDATE listening_history SET playedAt = MAX(playedAt, ?) WHERE trackKey = ?",
                            new Object[]{row.getAsLong("playedAt"), row.getAsString("trackKey")});
                }
            }
            for (var playlist : playlists) {
                long guestId = playlist.getAsLong("id");
                String mark = "p" + guestId + ":" + playlist.getAsLong("createdAt");
                long target = mapping.getLong(mark, -1);
                if (target != -1 && !exists(to, target)) target = -1;
                boolean created = target == -1;
                if (created) {
                    var copy = new ContentValues(playlist);
                    copy.remove("id");
                    copy.put("name", freeName(to, playlist.getAsString("name")));
                    copy.put("updatedAt", System.currentTimeMillis());
                    target = to.insert("playlists", SQLiteDatabase.CONFLICT_ABORT, copy);
                    newMappings.add(new String[]{mark, String.valueOf(target)});
                    counts[1]++;
                }
                Set<String> present = new HashSet<>();
                int position = 0;
                try (Cursor c = to.query("SELECT trackKey, position FROM playlist_tracks WHERE playlistId = ?", new Object[]{target})) {
                    while (c.moveToNext()) { present.add(c.getString(0)); position = Math.max(position, c.getInt(1) + 1); }
                }
                for (var entry : entries) {
                    if (entry.getAsLong("playlistId") != guestId) continue;
                    // A new copy keeps the Guest order exactly (repeats included); a merge only appends missing songs.
                    if (!present.add(entry.getAsString("trackKey")) && !created) continue;
                    var copy = new ContentValues(entry);
                    copy.put("playlistId", target);
                    copy.put("position", position++);
                    copy.put("entryId", UUID.randomUUID().toString());
                    to.insert("playlist_tracks", SQLiteDatabase.CONFLICT_ABORT, copy);
                }
                if (created) {
                    for (var cover : rows(from, "SELECT * FROM playlist_covers WHERE playlistId = ?", guestId)) {
                        cover.put("playlistId", target);
                        to.insert("playlist_covers", SQLiteDatabase.CONFLICT_REPLACE, cover);
                    }
                }
            }
        });
        var edit = mapping.edit();
        for (String[] pair : newMappings) edit.putLong(pair[0], Long.parseLong(pair[1]));
        edit.commit();
        return new Result(counts[0], counts[1], counts[2], counts[3]);
    }

    private static boolean exists(SupportSQLiteDatabase db, long id) {
        try (Cursor c = db.query("SELECT 1 FROM playlists WHERE id = ?", new Object[]{id})) { return c.moveToFirst(); }
    }

    private String freeName(SupportSQLiteDatabase db, String name) {
        String candidate = name;
        for (int i = 2; taken(db, candidate); i++) candidate = name + " " + guestSuffix + (i > 2 ? " " + (i - 1) : "");
        return candidate;
    }

    private static boolean taken(SupportSQLiteDatabase db, String name) {
        try (Cursor c = db.query("SELECT 1 FROM playlists WHERE name = ?", new Object[]{name})) { return c.moveToFirst(); }
    }

    private static List<ContentValues> rows(SupportSQLiteDatabase db, String sql, Object... args) {
        var out = new ArrayList<ContentValues>();
        try (Cursor c = db.query(sql, args)) {
            while (c.moveToNext()) {
                var row = new ContentValues();
                for (int i = 0; i < c.getColumnCount(); i++) {
                    String name = c.getColumnName(i);
                    switch (c.getType(i)) {
                        case Cursor.FIELD_TYPE_NULL -> row.putNull(name);
                        case Cursor.FIELD_TYPE_INTEGER -> row.put(name, c.getLong(i));
                        case Cursor.FIELD_TYPE_FLOAT -> row.put(name, c.getDouble(i));
                        case Cursor.FIELD_TYPE_BLOB -> row.put(name, c.getBlob(i));
                        default -> row.put(name, c.getString(i));
                    }
                }
                out.add(row);
            }
        }
        return out;
    }
}
