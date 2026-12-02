package com.example.nghenhac.data.repository;

import android.net.Uri;
import android.os.CancellationSignal;
import android.os.SystemClock;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.nghenhac.data.database.LibraryDao;
import com.example.nghenhac.data.database.LocalTrackEntity;
import com.example.nghenhac.data.database.PlaylistEntity;
import com.example.nghenhac.data.database.ListeningEventEntity;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.data.youtube.YouTubeMusicProvider;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.SearchPage;
import com.example.nghenhac.domain.model.SearchRequest;
import com.example.nghenhac.domain.model.TrackKey;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class MusicRepository {
    private final YouTubeMusicProvider youtube;
    private final LocalMusicProvider local;
    private final LibraryDao dao;
    private final java.util.function.Supplier<List<MusicTrack>> downloaded;
    private final java.util.concurrent.atomic.AtomicLong localRevision = new java.util.concurrent.atomic.AtomicLong();
    private volatile SearchIndexSnapshot searchIndex;

    private record SearchIndexSnapshot(long revision, long expiresAt, LocalSearchIndex index) {}

    public MusicRepository(YouTubeMusicProvider youtube, LocalMusicProvider local, LibraryDao dao) {
        this(youtube, local, dao, java.util.Collections::emptyList);
    }

    public MusicRepository(YouTubeMusicProvider youtube, LocalMusicProvider local, LibraryDao dao,
                           java.util.function.Supplier<List<MusicTrack>> downloaded) {
        this.youtube = youtube;
        this.local = local;
        this.dao = dao;
        this.downloaded = downloaded;
    }

    public SearchPage search(SearchRequest request, CancellationSignal signal) throws IOException, JSONException {
        if (request.source == MusicSource.YOUTUBE) return youtube.search(request, signal);
        long start = SystemClock.elapsedRealtime();
        long revision = localRevision.get();
        SearchIndexSnapshot cached = searchIndex;
        boolean hit = !request.refresh && cached != null && cached.revision == revision && cached.expiresAt > start;
        LocalSearchIndex index = hit ? cached.index : new LocalSearchIndex(localTracks(signal));
        signal.throwIfCanceled();
        if (!hit && index.size() <= 20_000 && revision == localRevision.get()) {
            searchIndex = new SearchIndexSnapshot(revision, SystemClock.elapsedRealtime() + 15_000, index);
        }
        List<MusicTrack> tracks = index.find(request.query, signal);
        if (com.example.nghenhac.BuildConfig.DEBUG) android.util.Log.d("SearchPerf", "local cache "
                + (hit ? "hit" : "miss") + " elapsedMs=" + (SystemClock.elapsedRealtime() - start)
                + " rows=" + tracks.size());
        return new SearchPage(tracks, null, false);
    }

    public List<MusicTrack> localTracks() {
        return localTracks(null);
    }

    private List<MusicTrack> localTracks(CancellationSignal signal) {
        Map<TrackKey, MusicTrack> tracks = new LinkedHashMap<>();
        for (MusicTrack track : local.scan(signal)) tracks.put(track.key, track);
        List<MusicTrack> owned = downloaded.get();
        for (MusicTrack track : owned) tracks.put(track.key, track);
        List<LocalTrackEntity> stored = dao.storedTracks();
        for (LocalTrackEntity row : stored) {
            if (signal != null) signal.throwIfCanceled();
            var track = LocalMusicProvider.restored(row);
            var scanned = tracks.get(track.key);
            if (scanned != null) tracks.put(track.key, preferStored(track, scanned));
        }
        for (LocalTrackEntity row : stored) {
            if (signal != null) signal.throwIfCanceled();
            if (!row.imported) continue;
            Uri uri = Uri.parse(row.uri);
            if (local.isReadable(uri)) {
                MusicTrack track = LocalMusicProvider.restored(row);
                Uri alias = local.mediaAlias(uri);
                if (owned.stream().anyMatch(item -> item.sourceUri.equals(alias == null ? uri.toString() : alias.toString())
                        || local.sameFile(uri, Uri.parse(item.sourceUri)))) continue;
                if (alias != null) {
                    MusicTrack scanned = tracks.remove(new TrackKey(MusicSource.LOCAL, alias.toString()));
                    if (scanned != null) track = preferStored(track, scanned);
                }
                // Some document providers cannot translate their URIs to MediaStore.
                // Compare file identity only for plausible duplicates, never by title alone.
                MusicTrack imported = track;
                tracks.values().removeIf(other -> Objects.equals(other.title, imported.title)
                        && !other.key.equals(imported.key) && local.sameFile(uri, Uri.parse(other.sourceUri)));
                tracks.put(track.key, track);
            }
        }
        return new ArrayList<>(tracks.values());
    }

    private static MusicTrack preferStored(MusicTrack stored, MusicTrack fallback) {
        return new MusicTrack(stored.key, known(stored.title, fallback.title),
                known(stored.artistOrChannel, fallback.artistOrChannel), known(stored.album, fallback.album),
                known(stored.artwork, fallback.artwork), stored.durationMs != null && stored.durationMs > 0
                ? stored.durationMs : fallback.durationMs, stored.sourceUri, stored.availability);
    }

    private static String known(String value, String fallback) {
        return value == null || value.isBlank() || "<unknown>".equalsIgnoreCase(value.trim()) ? fallback : value;
    }

    public void importTrack(Uri uri) throws IOException {
        dao.importTrack(LocalMusicProvider.stored(local.importDocument(uri), true));
        invalidateLocalSearch();
    }

    public int importFolder(Uri tree) throws IOException {
        try {
            return local.readTree(tree, track -> dao.importTrack(LocalMusicProvider.stored(track, true)));
        } finally {
            invalidateLocalSearch();
        }
    }

    public void invalidateLocalSearch() { localRevision.incrementAndGet(); }

    public void setFavorite(MusicTrack track, boolean enabled) {
        dao.setFavorite(LocalMusicProvider.stored(track, false), enabled, System.currentTimeMillis());
    }

    public boolean favoriteNow(String key) { return dao.favoriteNow(key); }

    public void beginListening(MusicTrack track, ListeningEventEntity event) {
        dao.startListeningEvent(LocalMusicProvider.stored(track, false), event);
    }

    public void checkpointListening(ListeningEventEntity event) {
        dao.updateListeningEvent(event.id, event.checkpointAt, event.endedAt, event.listenedMs, event.durationMs,
                event.completed, event.qualified, event.endReason);
    }

    public void closeInterruptedListening() { dao.closeInterruptedEvents(); }

    public boolean isReadable(MusicTrack track) {
        return track.sourceUri != null && local.isReadable(Uri.parse(track.sourceUri));
    }

    public LiveData<List<MusicTrack>> favorites() {
        return Transformations.map(dao.favorites(), MusicRepository::restoreTracks);
    }

    public LiveData<List<MusicTrack>> recent() {
        return Transformations.map(dao.recent(), MusicRepository::restoreTracks);
    }

    public LiveData<List<PlaylistEntity>> playlists() {
        return dao.playlists();
    }

    private static List<MusicTrack> restoreTracks(List<LocalTrackEntity> rows) {
        return rows.stream().map(LocalMusicProvider::restored).collect(Collectors.toList());
    }

}
