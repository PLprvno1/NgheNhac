package com.example.nghenhac.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.nghenhac.BuildConfig;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

public final class SearchHistory {
    private static final String KEY = "terms";
    private static final int LIMIT = 20;
    private final SharedPreferences preferences;

    public SearchHistory(Context context) { this(context, "search_history"); }

    /** TASK 19A: one history file per account scope (Guest keeps "search_history"). */
    public SearchHistory(Context context, String storage) {
        preferences = context.getSharedPreferences(storage, Context.MODE_PRIVATE);
    }

    public List<String> terms() {
        List<String> terms = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(preferences.getString(KEY, "[]"));
            for (int i = 0; i < array.length() && terms.size() < LIMIT; i++) {
                String item = array.optString(i).trim();
                if (!item.isEmpty()) terms.add(item);
            }
        } catch (JSONException ignored) {
            // A malformed preferences value is replaced on the next edit.
        }
        return terms;
    }

    public void remember(String query) {
        String term = query.trim();
        if (term.isEmpty() || (!BuildConfig.YOUTUBE_API_KEY.isEmpty()
                && term.contains(BuildConfig.YOUTUBE_API_KEY))) return;
        List<String> terms = terms();
        terms.removeIf(term::equalsIgnoreCase);
        terms.add(0, term);
        write(terms.subList(0, Math.min(LIMIT, terms.size())));
    }

    public void remove(String term) {
        List<String> terms = terms();
        terms.removeIf(term::equalsIgnoreCase);
        write(terms);
    }

    public void clear() {
        preferences.edit().remove(KEY).apply();
    }

    private void write(List<String> terms) {
        preferences.edit().putString(KEY, new JSONArray(terms).toString()).apply();
    }
}
