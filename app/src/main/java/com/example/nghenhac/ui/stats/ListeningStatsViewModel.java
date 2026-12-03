package com.example.nghenhac.ui.stats;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.room.InvalidationTracker;

import com.example.nghenhac.app.MusicApplication;

import java.util.Set;
import java.util.TimeZone;

public final class ListeningStatsViewModel extends AndroidViewModel {
    private final MusicApplication app;
    private final com.example.nghenhac.data.database.MusicDatabase database;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final MutableLiveData<ListeningStatistics> data = new MutableLiveData<>();
    private final MutableLiveData<Boolean> error = new MutableLiveData<>(false);
    private ListeningStatistics.Period period = ListeningStatistics.Period.WEEK;
    private ListeningStatistics.RankBy rankBy = ListeningStatistics.RankBy.PLAYS;
    private int request;
    private boolean visible, cleared;

    private final InvalidationTracker.Observer observer = new InvalidationTracker.Observer("listening_events", "local_tracks") {
        @Override public void onInvalidated(@NonNull Set<String> tables) {
            main.post(() -> { if (visible && !cleared) refresh(); });
        }
    };

    public ListeningStatsViewModel(@NonNull Application application) {
        super(application);
        app = (MusicApplication) application;
        database = app.database; // TASK 19A: same database for add/remove
        app.libraryWorker.execute(() -> database.getInvalidationTracker().addObserver(observer));
    }

    ListeningStatistics.Period period() { return period; }
    ListeningStatistics.RankBy rankBy() { return rankBy; }
    LiveData<ListeningStatistics> data() { return data; }
    LiveData<Boolean> error() { return error; }

    void visible(boolean value) {
        visible = value;
        if (value) refresh();
    }

    void select(ListeningStatistics.Period value) { period = value; refresh(); }
    void sort(ListeningStatistics.RankBy value) { rankBy = value; refresh(); }

    private void refresh() {
        int expected = ++request;
        var range = new ListeningStatistics.Range(period, System.currentTimeMillis(), TimeZone.getDefault());
        var ranking = rankBy;
        app.libraryWorker.execute(() -> {
            try {
                var rows = app.database.library().statsRows(range.from, range.until);
                var result = new ListeningStatistics(range, rows, ranking);
                main.post(() -> {
                    if (cleared || expected != request) return;
                    error.setValue(false);
                    data.setValue(result);
                });
            } catch (RuntimeException failure) {
                main.post(() -> { if (!cleared && expected == request) error.setValue(true); });
            }
        });
    }

    @Override protected void onCleared() {
        cleared = true;
        app.libraryWorker.execute(() -> database.getInvalidationTracker().removeObserver(observer));
    }
}
