package com.example.nghenhac.data.repository;

import android.net.Uri;
import android.os.CancellationSignal;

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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class MusicRepository {
    private final YouTubeMusicProvider youtube;
    private final LocalMusicProvider local;
    private final LibraryDao dao;
    private final java.util.function.Supplier<List<MusicTrack>> downloaded;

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
        String term = localSearchText(request.query);
        List<MusicTrack> tracks = localTracks().stream().filter(track ->
                contains(track.title, term) || contains(track.artistOrChannel, term) || contains(track.album, term))
                .collect(Collectors.toList());
        return new SearchPage(tracks, null, false);
    }

    public List<MusicTrack> localTracks() {
        Map<TrackKey, MusicTrack> tracks = new LinkedHashMap<>();
        for (MusicTrack track : local.scan()) tracks.put(track.key, track);
        List<MusicTrack> owned = downloaded.get();
        for (MusicTrack track : owned) tracks.put(track.key, track);
        for (LocalTrackEntity row : dao.imports()) {
            Uri uri = Uri.parse(row.uri);
            if (local.isReadable(uri)) {
                MusicTrack track = LocalMusicProvider.restored(row);
                Uri alias = local.mediaAlias(uri);
                if (owned.stream().anyMatch(item -> item.sourceUri.equals(alias == null ? uri.toString() : alias.toString())
                        || local.sameFile(uri, Uri.parse(item.sourceUri)))) continue;
                if (alias != null) tracks.remove(new TrackKey(MusicSource.LOCAL, alias.toString()));
                // Some document providers cannot translate their URIs to MediaStore.
                // Compare file identity only for plausible duplicates, never by title alone.
                tracks.values().removeIf(other -> Objects.equals(other.title, track.title)
                        && !other.key.equals(track.key) && local.sameFile(uri, Uri.parse(other.sourceUri)));
                tracks.put(track.key, track);
            }
        }
        return new ArrayList<>(tracks.values());
    }

    public void importTrack(Uri uri) throws IOException {
        dao.importTrack(LocalMusicProvider.stored(local.importDocument(uri), true));
    }

    public int importFolder(Uri tree) throws IOException {
        return local.readTree(tree, track -> dao.importTrack(LocalMusicProvider.stored(track, true)));
    }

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

    private static final java.util.regex.Pattern ACCENTS=java.util.regex.Pattern.compile("\\p{M}+");
    private static String localSearchText(String value){
        if(value==null)return "";
        return ACCENTS.matcher(java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFD))
                .replaceAll("").toLowerCase(Locale.ROOT).replace('đ','d').trim();
    }

    private static boolean contains(String text, String query) {
        return query.isEmpty() || (text != null && localSearchText(text).contains(query));
    }
}
