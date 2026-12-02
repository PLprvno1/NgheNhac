package com.example.nghenhac.data.repository;

import android.net.Uri;
import androidx.lifecycle.LiveData;

import com.example.nghenhac.data.database.LibraryDao;
import com.example.nghenhac.data.database.LibraryRows;
import com.example.nghenhac.data.database.SavedLinkEntity;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.data.youtube.YouTubeSearch;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.soundcloud.SoundCloudLink;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public final class PersonalLibrary {
    private final LibraryDao dao;

    public PersonalLibrary(LibraryDao dao) { this.dao = dao; }

    public LiveData<List<LibraryRows.PlaylistSummary>> playlists() { return dao.playlistSummaries(); }
    public LiveData<LibraryRows.PlaylistDetail> playlist(long id) { return dao.playlistDetail(id); }
    public List<MusicTrack> coverTracks(long id) {
        return dao.playlistCoverTracks(id).stream().map(LocalMusicProvider::restored).collect(Collectors.toList());
    }
    public byte[] cover(long id) { return dao.playlistCover(id); }
    public boolean setCover(long id, byte[] jpeg) { return dao.setPlaylistCover(id, jpeg, now()); }

    public long create(String title, String description, List<MusicTrack> tracks) {
        return dao.createPlaylist(name(title), description(description), tracks.stream()
                .map(track -> LocalMusicProvider.stored(track, false)).collect(Collectors.toList()), now());
    }

    public boolean edit(long id, String title, String description) {
        return dao.editPlaylist(id, name(title), description(description), now());
    }

    public boolean delete(long id) { return dao.deletePlaylist(id) != 0; }

    public int add(List<Long> ids, List<MusicTrack> tracks) {
        return dao.addToPlaylists(ids, tracks.stream().map(track -> LocalMusicProvider.stored(track, false))
                .collect(Collectors.toList()), now());
    }

    public List<Long> membership(String key) { return dao.playlistMembership(key); }

    public boolean reorder(long id, List<String> expected, List<String> order) {
        return dao.reorderPlaylist(id, expected, order, now());
    }

    public boolean remove(long id, String entry) { return dao.removePlaylistEntry(id, entry, now()); }

    public LiveData<List<LibraryRows.History>> history() { return dao.history(); }
    public void removeHistory(String id, String key) { dao.removeHistory(id, key); }
    public void clearHistory() { dao.clearHistory(); }

    public LiveData<List<SavedLinkEntity>> links() { return dao.savedLinks(); }
    public SavedLinkEntity link(String source, String locator) {
        String canonical = "SOUNDCLOUD".equals(source) ? SoundCloudLink.canonical(locator) : locator;
        if (canonical == null) return null;
        var link = dao.savedLink(source, canonical);
        return link != null && active(link) ? link : null;
    }
    public void pruneLinks() { dao.pruneLinks(now()); }
    public void removeLink(String source, String locator) { dao.removeLink(source, locator); }

    public boolean saveLink(String source, String locator, String label) {
        SavedLinkEntity link = new SavedLinkEntity();
        link.source = source;
        link.savedAt = now();
        if ("YOUTUBE".equals(source) && YouTubeSearch.validVideoId(locator)) {
            link.locator = locator;
            link.kind = "VIDEO";
            link.expiresAt = link.savedAt + TimeUnit.DAYS.toMillis(30);
        } else if ("SOUNDCLOUD".equals(source)) {
            String canonical = SoundCloudLink.canonical(locator);
            if (canonical == null) return false;
            link.locator = canonical;
            link.kind = Uri.parse(canonical).getPathSegments().contains("sets") ? "PLAYLIST" : "TRACK";
        } else return false;
        link.label = label.trim();
        if (link.label.length() > 100) throw new IllegalArgumentException("Label");
        dao.pruneLinks(link.savedAt);
        dao.addLink(link);
        return true;
    }

    public static boolean active(SavedLinkEntity link) {
        return link.expiresAt == null || link.expiresAt > now();
    }

    private static String name(String value) {
        String title = value.trim();
        if (title.isEmpty() || title.length() > 100) throw new IllegalArgumentException("Playlist title");
        return title;
    }

    private static String description(String value) {
        if (value == null) return null;
        String detail = value.trim();
        if (detail.length() > 500) throw new IllegalArgumentException("Playlist description");
        return detail.isEmpty() ? null : detail;
    }

    private static long now() { return System.currentTimeMillis(); }
}
