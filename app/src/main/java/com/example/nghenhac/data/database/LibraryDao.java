package com.example.nghenhac.data.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Upsert;

import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.UUID;

@Dao
public abstract class LibraryDao {
    @Query("SELECT * FROM local_tracks WHERE imported = 1")
    public abstract List<LocalTrackEntity> imports();

    @Query("SELECT * FROM local_tracks WHERE trackKey NOT LIKE 'SOUNDCLOUD:%'")
    public abstract List<LocalTrackEntity> storedTracks();

    @Query("SELECT local_tracks.* FROM local_tracks JOIN favorites USING (trackKey) ORDER BY addedAt DESC")
    public abstract LiveData<List<LocalTrackEntity>> favorites();
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE trackKey = :key)")
    public abstract boolean favoriteNow(String key);

    @Query("SELECT trackKey FROM favorites")
    public abstract List<String> favoriteKeys();

    // TASK 19A: profile counters of the open account (read-only, no schema change).
    @Query("SELECT COUNT(*) FROM favorites")
    public abstract int favoriteCount();

    @Query("SELECT COUNT(*) FROM playlists")
    public abstract int playlistCount();

    @Query("SELECT COALESCE(SUM(listenedMs), 0) FROM listening_events")
    public abstract long listenedTotal();

    @Query("SELECT local_tracks.* FROM local_tracks JOIN listening_history USING (trackKey) ORDER BY playedAt DESC LIMIT 10")
    public abstract LiveData<List<LocalTrackEntity>> recent();

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    public abstract LiveData<List<PlaylistEntity>> playlists();

    @Upsert public abstract void importTrack(LocalTrackEntity track);
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract void ensureTrack(LocalTrackEntity track);
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract void insertFavorite(FavoriteEntity favorite);
    @Upsert abstract void insertHistory(ListeningHistoryEntity history);

    @Query("DELETE FROM favorites WHERE trackKey = :key")
    abstract int removeFavorite(String key);

    @Query("DELETE FROM local_tracks WHERE trackKey = :key AND trackKey LIKE 'SOUNDCLOUD:%' "
            + "AND imported = 0 AND NOT EXISTS(SELECT 1 FROM favorites WHERE trackKey = :key) "
            + "AND NOT EXISTS(SELECT 1 FROM playlist_tracks WHERE trackKey = :key) "
            + "AND NOT EXISTS(SELECT 1 FROM listening_history WHERE trackKey = :key) "
            + "AND NOT EXISTS(SELECT 1 FROM listening_events WHERE trackKey = :key)")
    abstract void removeUnusedSoundCloudTrack(String key);

    /** TASK16: batch favourite – one transaction around the existing single-track logic. */
    @Transaction
    public void setFavorites(List<LocalTrackEntity> tracks, boolean enabled, long now) {
        for (LocalTrackEntity track : tracks) setFavorite(track, enabled, now);
    }

    @Transaction
    public void setFavorite(LocalTrackEntity track, boolean enabled, long now) {
        if (!enabled) {
            removeFavorite(track.trackKey);
            if (track.trackKey.startsWith("SOUNDCLOUD:")) removeUnusedSoundCloudTrack(track.trackKey);
            return;
        }
        ensureTrack(track);
        FavoriteEntity favorite = new FavoriteEntity();
        favorite.trackKey = track.trackKey;
        favorite.addedAt = now;
        insertFavorite(favorite);
    }

    @Transaction
    public void recordPlayback(LocalTrackEntity track, long now) {
        ensureTrack(track);
        ListeningHistoryEntity history = new ListeningHistoryEntity();
        history.trackKey = track.trackKey;
        history.playedAt = now;
        insertHistory(history);
    }

    @Query("SELECT playlists.*, (SELECT count(*) FROM playlist_tracks WHERE playlistId = playlists.id) AS trackCount FROM playlists ORDER BY COALESCE(updatedAt, createdAt) DESC, id DESC")
    public abstract LiveData<List<LibraryRows.PlaylistSummary>> playlistSummaries();

    @Transaction @Query("SELECT * FROM playlists WHERE id = :id")
    public abstract LiveData<LibraryRows.PlaylistDetail> playlistDetail(long id);

    @Query("SELECT * FROM playlists WHERE id = :id") abstract PlaylistEntity playlist(long id);
    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :id ORDER BY position")
    public abstract List<PlaylistTrackCrossRef> playlistEntries(long id);
    @Query("SELECT DISTINCT playlistId FROM playlist_tracks WHERE trackKey = :key")
    public abstract List<Long> playlistMembership(String key);
    @Query("SELECT local_tracks.* FROM playlist_tracks JOIN local_tracks USING(trackKey) WHERE playlistId = :id ORDER BY position LIMIT 24")
    public abstract List<LocalTrackEntity> playlistCoverTracks(long id);
    @Query("SELECT jpeg FROM playlist_covers WHERE playlistId = :id")
    public abstract byte[] playlistCover(long id);

    @Insert abstract long insertPlaylist(PlaylistEntity playlist);
    @Upsert abstract void updatePlaylist(PlaylistEntity playlist);
    @Insert abstract void insertEntries(List<PlaylistTrackCrossRef> entries);
    @Upsert abstract void updateCover(PlaylistCoverEntity cover);
    @Query("DELETE FROM playlist_covers WHERE playlistId = :id") abstract void deleteCover(long id);
    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id") abstract void clearEntries(long id);
    @Query("DELETE FROM playlists WHERE id = :id") abstract int deletePlaylistRow(long id);

    @Transaction
    public int deletePlaylist(long id) {
        var entries = playlistEntries(id);
        int deleted = deletePlaylistRow(id);
        for (var entry : entries) {
            if (entry.trackKey.startsWith("SOUNDCLOUD:")) removeUnusedSoundCloudTrack(entry.trackKey);
        }
        return deleted;
    }

    @Transaction
    public long createPlaylist(String name, String description, List<LocalTrackEntity> tracks, long now) {
        PlaylistEntity playlist = new PlaylistEntity();
        playlist.name = name;
        playlist.description = description;
        playlist.createdAt = now;
        long id = insertPlaylist(playlist);
        addToPlaylists(List.of(id), tracks, now);
        return id;
    }

    @Transaction
    public boolean editPlaylist(long id, String name, String description, long now) {
        var playlist = playlist(id);
        if (playlist == null) return false;
        playlist.name = name;
        playlist.description = description;
        playlist.updatedAt = now;
        updatePlaylist(playlist);
        return true;
    }

    @Transaction
    public boolean setPlaylistCover(long id, byte[] bytes, long now) {
        var playlist = playlist(id);
        if (playlist == null) return false;
        if (bytes == null) {
            deleteCover(id);
            playlist.coverRevision = null;
        } else {
            var cover = new PlaylistCoverEntity();
            cover.playlistId = id;
            cover.jpeg = bytes;
            updateCover(cover);
            playlist.coverRevision = Math.max(now, playlist.coverRevision == null ? now : playlist.coverRevision + 1);
        }
        playlist.updatedAt = now;
        updatePlaylist(playlist);
        return true;
    }

    @Transaction
    public int addToPlaylists(List<Long> ids, List<LocalTrackEntity> tracks, long now) {
        int count = 0;
        for (long id : new HashSet<>(ids)) {
            var playlist = playlist(id);
            if (playlist == null) continue;
            var entries = playlistEntries(id);
            var present = new HashSet<String>();
            int position = entries.isEmpty() ? 0 : entries.get(entries.size() - 1).position + 1;
            for (var entry : entries) present.add(entry.trackKey);
            var inserted = new ArrayList<PlaylistTrackCrossRef>();
            for (var track : tracks) {
                if (!present.add(track.trackKey)) continue;
                ensureTrack(track);
                var entry = new PlaylistTrackCrossRef();
                entry.entryId = UUID.randomUUID().toString();
                entry.playlistId = id;
                entry.position = position++;
                entry.trackKey = track.trackKey;
                entry.addedAt = now;
                inserted.add(entry);
            }
            if (!inserted.isEmpty()) {
                insertEntries(inserted);
                playlist.updatedAt = now;
                updatePlaylist(playlist);
                count += inserted.size();
            }
        }
        return count;
    }

    @Transaction
    public boolean reorderPlaylist(long id, List<String> expected, List<String> order, long now) {
        var playlist = playlist(id);
        var entries = playlistEntries(id);
        if (playlist == null || entries.size() != expected.size() || order.size() != expected.size()) return false;
        var rows = new HashMap<String, PlaylistTrackCrossRef>();
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            if (!entry.entryId.equals(expected.get(i))) return false;
            rows.put(entry.entryId, entry);
        }
        var reordered = new ArrayList<PlaylistTrackCrossRef>();
        for (String key : order) {
            var entry = rows.remove(key);
            if (entry == null) return false;
            reordered.add(entry);
        }
        replaceEntries(playlist, reordered, now);
        return true;
    }

    @Transaction
    public boolean removePlaylistEntry(long id, String entryId, long now) {
        var playlist = playlist(id);
        if (playlist == null) return false;
        var entries = new ArrayList<>(playlistEntries(id));
        for (int i = 0; i < entries.size(); i++) {
            if (!entries.get(i).entryId.equals(entryId)) continue;
            var entry = entries.remove(i);
            replaceEntries(playlist, entries, now);
            if (entry.trackKey.startsWith("SOUNDCLOUD:")) removeUnusedSoundCloudTrack(entry.trackKey);
            return true;
        }
        return false;
    }

    private void replaceEntries(PlaylistEntity playlist, List<PlaylistTrackCrossRef> entries, long now) {
        clearEntries(playlist.id);
        for (int i = 0; i < entries.size(); i++) entries.get(i).position = i;
        insertEntries(entries);
        playlist.updatedAt = now;
        updatePlaylist(playlist);
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract void insertListeningEvent(ListeningEventEntity event);
    @Query("UPDATE listening_events SET checkpointAt=:checkpoint, endedAt=:ended, listenedMs=:listened, durationMs=:duration, completed=:completed, qualified=:qualified, endReason=:reason WHERE id=:id")
    public abstract void updateListeningEvent(String id, long checkpoint, Long ended, long listened, Long duration,
                                              boolean completed, boolean qualified, String reason);
    @Query("UPDATE listening_events SET endedAt=checkpointAt, endReason='INTERRUPTED' WHERE endedAt IS NULL")
    public abstract void closeInterruptedEvents();

    @Transaction
    public void startListeningEvent(LocalTrackEntity track, ListeningEventEntity event) {
        recordPlayback(track, event.startedAt);
        insertListeningEvent(event);
    }

    @Query("SELECT e.id AS id, e.startedAt AS whenAt, e.listenedMs AS listened, " + HISTORY_TRACK
            + " FROM listening_events e JOIN local_tracks t USING(trackKey) UNION ALL "
            + "SELECT 'legacy:' || h.trackKey AS id, h.playedAt AS whenAt, NULL AS listened, " + HISTORY_TRACK
            + " FROM listening_history h JOIN local_tracks t USING(trackKey) "
            + "WHERE NOT EXISTS (SELECT 1 FROM listening_events e WHERE e.trackKey=h.trackKey) "
            + "ORDER BY whenAt DESC")
    public abstract LiveData<List<LibraryRows.History>> history();

    private static final String HISTORY_TRACK = "t.trackKey AS track_trackKey, t.uri AS track_uri, "
            + "t.title AS track_title, t.artist AS track_artist, t.album AS track_album, "
            + "t.artwork AS track_artwork, t.durationMs AS track_durationMs, t.imported AS track_imported";

    @Query("DELETE FROM listening_events WHERE id = :id") abstract void removeEvent(String id);
    @Query("SELECT MAX(startedAt) FROM listening_events WHERE trackKey = :key") abstract Long mostRecentEvent(String key);
    @Query("DELETE FROM listening_history WHERE trackKey = :key") abstract void removeRecent(String key);
    @Query("DELETE FROM listening_history") abstract void clearRecent();
    @Query("DELETE FROM listening_events") abstract void clearEvents();

    @Query("SELECT * FROM local_tracks WHERE trackKey LIKE 'SOUNDCLOUD:%'")
    public abstract List<LocalTrackEntity> soundCloudTracks();

    @Query("DELETE FROM local_tracks WHERE trackKey LIKE 'SOUNDCLOUD:%' AND imported = 0 "
            + "AND trackKey NOT IN (SELECT trackKey FROM favorites) "
            + "AND trackKey NOT IN (SELECT trackKey FROM playlist_tracks) "
            + "AND trackKey NOT IN (SELECT trackKey FROM listening_history) "
            + "AND trackKey NOT IN (SELECT trackKey FROM listening_events)")
    abstract void removeUnusedSoundCloudTracks();

    @Transaction public void removeHistory(String id, String key) {
        if (!id.startsWith("legacy:")) removeEvent(id);
        Long recent = mostRecentEvent(key);
        if (recent == null) { removeRecent(key); removeUnusedSoundCloudTrack(key); }
        else {
            var row = new ListeningHistoryEntity();
            row.trackKey = key;
            row.playedAt = recent;
            insertHistory(row);
        }
    }

    @Transaction public void clearHistory() { clearEvents(); clearRecent(); removeUnusedSoundCloudTracks(); }

    @Query("SELECT e.startedAt, e.trackKey, t.title, t.artist, t.artwork, t.uri, SUM(e.listenedMs) AS listenedMs, "
            + "SUM(CASE WHEN e.qualified = 1 THEN 1 ELSE 0 END) AS plays "
            + "FROM listening_events e JOIN local_tracks t USING(trackKey) "
            + "WHERE e.startedAt >= :from AND e.startedAt < :until AND e.listenedMs > 0 "
            + "AND (e.trackKey LIKE 'LOCAL:%' OR e.trackKey LIKE 'SOUNDCLOUD:%') "
            + "GROUP BY e.startedAt, e.trackKey ORDER BY e.startedAt, e.trackKey")
    public abstract List<LibraryRows.StatsRow> statsRows(long from, long until);

    @Query("SELECT * FROM saved_links ORDER BY savedAt DESC")
    public abstract LiveData<List<SavedLinkEntity>> savedLinks();
    @Query("SELECT * FROM saved_links WHERE source=:source AND locator=:locator LIMIT 1")
    public abstract SavedLinkEntity savedLink(String source, String locator);
    @Insert(onConflict = OnConflictStrategy.IGNORE) public abstract long addLink(SavedLinkEntity link);
    @Query("DELETE FROM saved_links WHERE source = :source AND locator = :locator")
    public abstract void removeLink(String source, String locator);
    @Query("DELETE FROM saved_links WHERE expiresAt IS NOT NULL AND expiresAt <= :now")
    public abstract void pruneLinks(long now);
}
