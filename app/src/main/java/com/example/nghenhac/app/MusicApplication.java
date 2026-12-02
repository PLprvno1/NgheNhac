package com.example.nghenhac.app;

import android.app.Application;
import android.content.Context;

import androidx.room.Room;

import com.example.nghenhac.data.database.MusicDatabase;
import com.example.nghenhac.data.download.DownloadRepository;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.data.repository.MusicRepository;
import com.example.nghenhac.data.repository.SearchHistory;
import com.example.nghenhac.data.repository.PersonalLibrary;
import com.example.nghenhac.data.youtube.YouTubeMusicProvider;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.PlaybackTools;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MusicApplication extends Application {
    public final ExecutorService libraryWorker = Executors.newSingleThreadExecutor();
    public final ExecutorService snapshotWorker = Executors.newSingleThreadExecutor();
    public MusicRepository repository;
    public PersonalLibrary personal;
    public YouTubeMusicProvider youtube;
    public final com.example.nghenhac.data.soundcloud.SoundCloudSearchClient soundCloudSearch =
            new com.example.nghenhac.data.soundcloud.SoundCloudSearchClient();
    public SearchHistory searchHistory;
    public NativePlayback playback;
    public MusicDatabase database;
    public DownloadRepository downloads;
    public final PlaybackTools playbackTools = new PlaybackTools();

    @Override public void onCreate() {
        super.onCreate();
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                com.example.nghenhac.ui.settings.Appearance.mode(this));
        database = Room.databaseBuilder(this, MusicDatabase.class, "nghenhac.db")
                .addMigrations(MusicDatabase.MIGRATION_1_2, MusicDatabase.MIGRATION_2_3).build();
        downloads = new DownloadRepository(this, database.downloads());
        youtube = new YouTubeMusicProvider(this);
        searchHistory = new SearchHistory(this);
        repository = new MusicRepository(youtube, new LocalMusicProvider(this),
                database.library(), downloads::localTracks);
        personal = new PersonalLibrary(database.library());
        libraryWorker.execute(personal::pruneLinks);
        playback = new NativePlayback(this);
    }

    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        if(level>=TRIM_MEMORY_RUNNING_LOW)com.example.nghenhac.ui.Ui.clearArtworkCache();
    }

    public static MusicApplication from(Context context) {
        return (MusicApplication) context.getApplicationContext();
    }
}
