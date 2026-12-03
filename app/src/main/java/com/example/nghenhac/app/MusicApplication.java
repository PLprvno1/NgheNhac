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
    // TASK 19A: per-account components are swapped together by AccountSession (volatile: read by worker threads).
    public volatile MusicRepository repository;
    public volatile PersonalLibrary personal;
    public YouTubeMusicProvider youtube;
    public final com.example.nghenhac.data.soundcloud.SoundCloudSearchClient soundCloudSearch =
            new com.example.nghenhac.data.soundcloud.SoundCloudSearchClient();
    public volatile SearchHistory searchHistory;
    public NativePlayback playback;
    /** Personal database of the open account scope (Guest: the original nghenhac.db). */
    public volatile MusicDatabase database;
    /** The original nghenhac.db: Guest data plus device-level shared state (downloads, SAF imports). */
    public MusicDatabase sharedDatabase;
    public com.example.nghenhac.account.AccountSession account;
    private LocalMusicProvider localMusic;
    private final java.util.Map<String, MusicDatabase> accountDatabases = new java.util.concurrent.ConcurrentHashMap<>();
    public DownloadRepository downloads;
    public final PlaybackTools playbackTools = new PlaybackTools();

    @Override public void onCreate() {
        super.onCreate();
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                com.example.nghenhac.ui.settings.Appearance.mode(this));
        sharedDatabase = open("nghenhac.db");
        downloads = new DownloadRepository(this, sharedDatabase.downloads());
        youtube = new YouTubeMusicProvider(this);
        localMusic = new LocalMusicProvider(this);
        account = new com.example.nghenhac.account.AccountSession(this, this::openScope,
                com.example.nghenhac.account.FirebaseAccounts::signedInUid);
        openScope(account.scope());
        com.example.nghenhac.account.AccountGate.install(this);
        playback = new NativePlayback(this);
    }

    private MusicDatabase open(String name) {
        return Room.databaseBuilder(this, MusicDatabase.class, name)
                .addMigrations(MusicDatabase.MIGRATION_1_2, MusicDatabase.MIGRATION_2_3).build();
    }

    /**
     * TASK 19A: open one account scope. Account databases are created on first use with the same v3 schema and are
     * kept open afterwards (never closed under a worker that may still hold the previous reference).
     */
    private void openScope(com.example.nghenhac.account.AccountScope scope) {
        MusicDatabase next = scope.guest() ? sharedDatabase
                : accountDatabases.computeIfAbsent(scope.databaseName(), this::open);
        database = next;
        repository = new MusicRepository(youtube, localMusic, next.library(), sharedDatabase.library(),
                downloads::localTracks);
        personal = new PersonalLibrary(next.library());
        searchHistory = new SearchHistory(this, scope.prefs("search_history"));
        PersonalLibrary links = personal;
        libraryWorker.execute(links::pruneLinks);
    }

    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        if(level>=TRIM_MEMORY_RUNNING_LOW)com.example.nghenhac.ui.Ui.clearArtworkCache();
    }

    public static MusicApplication from(Context context) {
        return (MusicApplication) context.getApplicationContext();
    }
}
