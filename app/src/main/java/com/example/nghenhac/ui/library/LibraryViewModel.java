package com.example.nghenhac.ui.library;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.PlaylistEntity;
import com.example.nghenhac.domain.model.MusicTrack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class LibraryViewModel extends AndroidViewModel {
    public enum Sort { TITLE, ARTIST, DURATION }

    private final MusicApplication app;
    private final MutableLiveData<List<MusicTrack>> tracks = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private final LiveData<List<MusicTrack>> favorites, recent;
    private final LiveData<List<PlaylistEntity>> playlists;
    private volatile Sort sort = Sort.TITLE;
    private final java.util.concurrent.atomic.AtomicBoolean refreshing=new java.util.concurrent.atomic.AtomicBoolean();
    private final java.util.concurrent.atomic.AtomicBoolean refreshAgain=new java.util.concurrent.atomic.AtomicBoolean();
    private volatile long loadedAt;
    private final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
    public void refreshIfStale(){
        if(!refreshing.get() && (loadedAt==0 || android.os.SystemClock.elapsedRealtime()-loadedAt>8000))refresh();
    }

    public LibraryViewModel(@NonNull Application application) {
        super(application);
        app = (MusicApplication) application;
        favorites = app.repository.favorites();
        recent = app.repository.recent();
        playlists = app.repository.playlists();
    }

    public LiveData<List<MusicTrack>> tracks() { return tracks; }
    public LiveData<List<MusicTrack>> favorites() { return favorites; }
    public LiveData<List<MusicTrack>> recent() { return recent; }
    public LiveData<List<PlaylistEntity>> playlists() { return playlists; }
    public LiveData<Integer> message() { return message; }
    public void clearMessage() { message.setValue(null); }

    public void refresh() {
        if(!refreshing.compareAndSet(false,true)){refreshAgain.set(true);return;}
        Sort order=sort;
        app.libraryWorker.execute(()->{
            try{publish(order);}
            catch(RuntimeException failure){message.postValue(R.string.polish_library_error);}
            finally{
                refreshing.set(false);
                if(refreshAgain.getAndSet(false) || order!=sort)main.post(this::refresh);
            }
        });
    }

    public void sortBy(Sort order) {
        sort = order;
        refresh();
    }

    public void importTracks(List<Uri> uris) {
        if (uris.isEmpty()) return;
        Sort order = sort;
        app.libraryWorker.execute(() -> {
            int imported = 0;
            for (Uri uri : uris) {
                try {
                    app.repository.importTrack(uri);
                    imported++;
                } catch (IOException | SecurityException ignored) {
                    // Other selected documents still get imported.
                }
            }
            publish(order);
            message.postValue(imported == uris.size() ? R.string.library_imported : R.string.library_import_failed);
        });
    }

    public void setFavorite(MusicTrack track, boolean enabled) {
        app.libraryWorker.execute(() -> {
            app.repository.setFavorite(track, enabled);
            message.postValue(enabled ? R.string.favorite_added : R.string.favorite_removed);
        });
    }

    private void publish(Sort order) {
        List<MusicTrack> rows = new ArrayList<>(app.repository.localTracks());
        Comparator<MusicTrack> title = Comparator.comparing(track -> sortable(track.title),
                Comparator.nullsLast(Comparator.naturalOrder()));
        Comparator<MusicTrack> comparator;
        switch (order) {
            case ARTIST:
                comparator = Comparator.comparing(track -> sortable(track.artistOrChannel),
                        Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case DURATION:
                comparator = Comparator.comparing(track -> track.durationMs, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            default:
                comparator = title;
        }
        rows.sort(comparator.thenComparing(title));
        loadedAt=android.os.SystemClock.elapsedRealtime();
        if(order==sort)tracks.postValue(Collections.unmodifiableList(rows));
    }

    private static String sortable(String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }
}
