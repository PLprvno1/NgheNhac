package com.example.nghenhac.app;

import android.app.Application;
import android.content.Context;

import androidx.room.Room;

import com.example.nghenhac.data.database.MusicDatabase;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.data.repository.MusicRepository;
import com.example.nghenhac.data.repository.SearchHistory;
import com.example.nghenhac.data.youtube.YouTubeMusicProvider;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MusicApplication extends Application {
    public final ExecutorService libraryWorker = Executors.newSingleThreadExecutor();
    public final ExecutorService snapshotWorker = Executors.newSingleThreadExecutor();
    public MusicRepository repository;
    public YouTubeMusicProvider youtube;
    public SearchHistory searchHistory;
    public NativePlayback playback;

    @Override public void onCreate() {
        super.onCreate();
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                com.example.nghenhac.ui.settings.Appearance.mode(this));
        MusicDatabase database = Room.databaseBuilder(this, MusicDatabase.class, "nghenhac.db").build();
        youtube = new YouTubeMusicProvider(this);
        searchHistory = new SearchHistory(this);
        repository = new MusicRepository(youtube, new LocalMusicProvider(this),
                database.library());
        playback = new NativePlayback(this);
    }

    public static MusicApplication from(Context context) {
        return (MusicApplication) context.getApplicationContext();
    }
}
