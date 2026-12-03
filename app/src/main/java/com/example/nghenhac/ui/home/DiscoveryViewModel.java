package com.example.nghenhac.ui.home;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.OperationCanceledException;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient;
import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient.Result;
import com.example.nghenhac.ui.discovery.Topics;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Nội dung khám phá công khai. Home xoay theo ngày, mỗi chủ đề giữ cache riêng 24 giờ. */
public final class DiscoveryViewModel extends AndroidViewModel {
    static final class State {
        final List<Result> rows;
        final List<Topics> topics;
        final boolean loading;
        /** 0 or a string resource explaining why the list is old, empty or was not refreshed. */
        final int message;

        State(List<Result> rows, List<Topics> topics, boolean loading, int message) {
            this.rows = rows;
            this.topics = topics;
            this.loading = loading;
            this.message = message;
        }
    }

    private static final String PREFS = "home_discovery";
    private final MusicApplication app;
    private final SharedPreferences prefs;
    private final SharedPreferences budget;
    private final MusicMood mood;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private CancellationSignal active;

    public DiscoveryViewModel(@NonNull Application application, androidx.lifecycle.SavedStateHandle handle) {
        super(application);
        app = (MusicApplication) application;
        String name = handle.get(MusicMood.EXTRA);
        mood = name == null ? null : MusicMood.valueOf(name);
        budget = application.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs = mood == null ? budget : application.getSharedPreferences(PREFS + "_" + mood.name(), Context.MODE_PRIVATE);
    }

    LiveData<State> state() { return state; }

    /** Called when Home becomes visible: cache first, network only when the cache is not from today. */
    void start() {
        if (active != null) return;
        long now = System.currentTimeMillis();
        long today = day(now);
        List<Result> cached = cachedRows();
        long savedAt = prefs.getLong("savedAt", 0);
        boolean fresh = mood == null ? DailyDiscovery.fresh(savedAt, prefs.getLong("day", -1), now, today)
                : MusicMood.fresh(savedAt, now);
        if (fresh && !cached.isEmpty()) {
            if (mood != null && prefs.getBoolean("enrichPending", false)) {
                var signal = new CancellationSignal();
                active = signal;
                state.setValue(new State(cached, List.of(), true, 0));
                worker.execute(() -> enrich(signal, cached, List.of(), today, 0));
                return;
            }
            State current = state.getValue();
            if (current == null || current.rows.isEmpty()) {
                state.setValue(new State(cached, cachedTopics(), false, 0));
            }
            return;
        }
        if (!DailyDiscovery.autoRetryAllowed(budget.getLong("quotaAt", 0), now)) {
            state.setValue(new State(cached, cachedTopics(), false, cached.isEmpty()
                    ? R.string.sc_search_quota : R.string.home_discover_stale));
            return;
        }
        if (!DailyDiscovery.autoRetryAllowed(prefs.getLong("failedAt", 0), now)) {
            state.setValue(new State(cached, cachedTopics(), false, cached.isEmpty()
                    ? failureMessage(prefs.getString("failureCode", "")) : R.string.home_discover_stale));
            return;
        }
        fetch(today, 0, false);
    }

    /** Manual "Làm mới": next topic round, limited to 4 per day and one per 10 minutes. */
    void refresh() {
        if (active != null) return;
        long now = System.currentTimeMillis();
        long today = day(now);
        int count = budget.getLong("manualDay", -1) == today ? budget.getInt("manualCount", 0) : 0;
        State current = state.getValue();
        List<Result> rows = current == null ? cachedRows() : current.rows;
        List<Topics> topics = current == null ? cachedTopics() : current.topics;
        if (!DailyDiscovery.autoRetryAllowed(budget.getLong("quotaAt", 0), now)) {
            state.setValue(new State(rows, topics, false, R.string.sc_search_quota));
            return;
        }
        if (!DailyDiscovery.manualAllowed(budget.getLong("manualAt", 0), count, now)) {
            state.setValue(new State(rows, topics, false, count >= DailyDiscovery.MANUAL_PER_DAY
                    ? R.string.home_discover_limit : R.string.home_discover_wait));
            return;
        }
        budget.edit().putLong("manualAt", now).putLong("manualDay", today).putInt("manualCount", count + 1).apply();
        int round = prefs.getLong("day", -1) == today ? prefs.getInt("round", 0) + 1 : 1;
        fetch(today, round, true);
    }

    private void fetch(long today, int round, boolean manual) {
        CancellationSignal signal = new CancellationSignal();
        active = signal;
        List<Topics> topics = mood == null ? DailyDiscovery.topicsFor(today, round) : List.of();
        State current = state.getValue();
        List<Result> shown = current != null && !current.rows.isEmpty() ? current.rows : cachedRows();
        state.setValue(new State(shown, current != null && !current.rows.isEmpty() ? current.topics : cachedTopics(),
                true, 0));
        worker.execute(() -> {
            SoundCloudSearchClient client = app.soundCloudSearch;
            var pages = new ArrayList<List<Result>>();
            String failure = null;
            var used = new ArrayList<Topics>();
            try {
                var queries = new ArrayList<String>();
                if (mood == null) {
                    for (Topics topic : topics) queries.add(topic.query);
                } else queries.addAll(mood.queries);
                var candidates = new ArrayList<>(topics);
                for (int i = 0; i < queries.size(); i++) {
                    if (mood != null && i > 0 && !MusicMood.needsMore(pages)) break;
                    try {
                        var rows = new ArrayList<Result>();
                        String token = null;
                        do {
                            var page = client.page(queries.get(i), token, manual && token == null, signal);
                            rows.addAll(page.rows());
                            token = page.nextToken();
                        } while (token != null);
                        pages.add(rows);
                        if (mood == null) used.add(candidates.get(i));
                    } catch (SoundCloudSearchClient.Failure error) {
                        failure = error.code;
                        if ("QUOTA_EXCEEDED".equals(failure) || "FREE_PLAN_REQUIRED".equals(failure))
                            budget.edit().putLong("quotaAt", System.currentTimeMillis()).apply();
                        if (!"INVALID_RESULT".equals(error.code) && !"INVALID_QUERY".equals(error.code)
                                && !"PAGE_EXPIRED".equals(error.code)) break;
                    }
                    if (mood == null && i == topics.size() - 1
                            && DailyDiscovery.merge(pages, DailyDiscovery.SIZE).size() < DailyDiscovery.MIN_SIZE) {
                        for (Topics extra : DailyDiscovery.extraTopicsFor(today, round)) {
                            candidates.add(extra);
                            queries.add(extra.query);
                        }
                    }
                }
                List<Result> merged = DailyDiscovery.merge(pages, listLimit());
                if (merged.isEmpty()) {
                    String code = failure == null ? "INVALID_RESULT" : failure;
                    main.post(() -> failed(signal, code));
                    return;
                }
                com.example.nghenhac.playback.soundcloud.SoundCloudStream.get(app).prewarm();
                main.post(() -> loaded(signal, merged, used, today, round, true));
                enrich(signal, merged, used, today, round);
            } catch (OperationCanceledException ignored) {
                // Cleared by the ViewModel.
            }
        });
    }

    private void enrich(CancellationSignal signal, List<Result> rows, List<Topics> topics, long today, int round) {
        var enriched = new ArrayList<Result>(rows.size());
        for (int i = 0; i < rows.size(); i += 2) {
            if (signal.isCanceled()) return;
            enriched.addAll(app.soundCloudSearch.enrich(rows.subList(i, Math.min(rows.size(), i + 2)), signal));
        }
        main.post(() -> loaded(signal, enriched, topics, today, round, false));
    }

    private void loaded(CancellationSignal signal, List<Result> rows, List<Topics> topics, long today, int round,
                        boolean partial) {
        if (active != signal) return;
        if (!partial) active = null;
        save(rows, topics, today, round, partial);
        state.setValue(new State(rows, topics, partial, 0));
    }

    private void failed(CancellationSignal signal, String code) {
        if (active != signal) return;
        active = null;

        List<Result> cached = cachedRows();
        int message = cached.isEmpty() ? failureMessage(code) : R.string.home_discover_stale;
        prefs.edit().putLong("failedAt", System.currentTimeMillis()).putString("failureCode", code).apply();
        state.setValue(new State(cached, cachedTopics(), false, message));
    }

    private static int failureMessage(String code) {
        return switch (code) {
            case "QUOTA_EXCEEDED", "FREE_PLAN_REQUIRED" -> R.string.sc_search_quota;
            case "API_KEY_MISSING" -> R.string.sc_search_missing_key;
            case "INVALID_RESULT" -> R.string.sc_search_empty;
            case "TIMEOUT" -> R.string.sc_search_timeout;
            case "NETWORK_ERROR" -> R.string.sc_search_network;
            case "RATE_LIMITED" -> R.string.sc_search_rate_limit;
            case "API_KEY_INVALID" -> R.string.sc_search_invalid_key;
            default -> R.string.home_discover_empty;
        };
    }

    private void save(List<Result> rows, List<Topics> topics, long today, int round, boolean partial) {
        try {
            var array = new JSONArray();
            for (Result row : rows) {
                array.put(new JSONObject().put("p", row.permalink()).put("t", row.title())
                        .put("a", row.uploader()).put("w", row.artwork() == null ? "" : row.artwork()));
            }
            var names = new JSONArray();
            for (Topics topic : topics) names.put(topic.name());
            prefs.edit().putString("rows", array.toString()).putString("topics", names.toString())
                    .putBoolean("enrichPending", partial)
                    .putLong("savedAt", partial ? System.currentTimeMillis() : prefs.getLong("savedAt", 0))
                    .putLong("day", today).putInt("round", round)
                    .remove("failedAt").remove("failureCode").apply();
        } catch (JSONException ignored) {
            // Never happens for plain strings; the list simply is not cached.
        }
    }

    private List<Result> cachedRows() {
        try {
            var array = new JSONArray(prefs.getString("rows", "[]"));
            var rows = new ArrayList<Result>(array.length());
            for (int i = 0; i < array.length(); i++) {
                JSONObject row = array.getJSONObject(i);
                String artwork = row.optString("w", "");
                rows.add(new Result(row.getString("p"), row.optString("t", ""), row.optString("a", ""),
                        false, null, artwork.isEmpty() ? null : artwork));
            }
            // Re-validate: a cache written by an older build must not smuggle sets or bad links into the queue.
            return DailyDiscovery.merge(Collections.singletonList(rows), listLimit());
        } catch (JSONException broken) {
            return Collections.emptyList();
        }
    }

    private int listLimit() {
        return mood == null ? DailyDiscovery.SIZE : MusicMood.MAX;
    }

    private List<Topics> cachedTopics() {
        var out = new ArrayList<Topics>();
        try {
            var names = new JSONArray(prefs.getString("topics", "[]"));
            for (int i = 0; i < names.length(); i++) {
                try { out.add(Topics.valueOf(names.getString(i))); } catch (IllegalArgumentException ignored) { }
            }
        } catch (JSONException ignored) { }
        return out;
    }

    static long day(long now) {
        return Math.floorDiv(now + TimeZone.getDefault().getOffset(now), 86_400_000L);
    }

    @Override protected void onCleared() {
        if (active != null) active.cancel();
        active = null;
        worker.shutdownNow();
        super.onCleared();
    }
}
