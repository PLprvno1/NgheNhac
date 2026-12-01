package com.example.nghenhac.playback.soundcloud;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class SoundCloudCatalog {
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");

    record Entry(String url, String title, String artist, List<String> tags, String status) {
        boolean playlist() { return tags.contains("playlists"); }
    }

    private SoundCloudCatalog() {}

    static List<Entry> parse(String json) throws JSONException {
        var array = new JSONArray(json);
        var result = new ArrayList<Entry>();
        for (int i = 0; i < array.length(); i++) {
            var item = array.getJSONObject(i);
            String url = item.getString("url");
            if (!url.equals(SoundCloudLink.canonical(url))) throw new JSONException("Invalid catalog permalink");
            var rawTags = item.getJSONArray("tags");
            var tags = new ArrayList<String>();
            for (int tag = 0; tag < rawTags.length(); tag++) tags.add(rawTags.getString(tag));
            result.add(new Entry(url, item.getString("title"), item.getString("artist"), tags, item.getString("status")));
        }
        return result;
    }

    static boolean matches(String value, String query) {
        String normalized = normalize(value);
        for (String token : normalize(query).split(" ")) {
            if (!normalized.contains(token)) return false;
        }
        return true;
    }

    private static String normalize(String value) {
        String lower = value.toLowerCase(Locale.ROOT).replace('đ', 'd');
        String plain = MARKS.matcher(Normalizer.normalize(lower, Normalizer.Form.NFD)).replaceAll("");
        return SEPARATORS.matcher(plain).replaceAll(" ").trim();
    }
}
