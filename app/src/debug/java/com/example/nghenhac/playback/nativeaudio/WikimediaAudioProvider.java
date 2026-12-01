package com.example.nghenhac.playback.nativeaudio;

import android.net.Uri;

import androidx.media3.common.MediaItem;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.net.ssl.HttpsURLConnection;

final class WikimediaAudioProvider {
    private static final String TITLE = "Anchors Aweigh";
    private static final String NAVY = "United States Navy Band";
    private static final String ACADEMY = "US Naval Academy Band";

    List<MediaItem> directFixtures() {
        return Arrays.asList(QueueMedia.streamingFixture(QueueMedia.NAVY_FIXTURE, TITLE, NAVY),
                QueueMedia.streamingFixture(QueueMedia.ACADEMY_FIXTURE, TITLE, ACADEMY));
    }

    List<MediaItem> search(String query) throws IOException, JSONException {
        Uri endpoint = Uri.parse("https://commons.wikimedia.org/w/api.php").buildUpon()
                .appendQueryParameter("action", "query")
                .appendQueryParameter("generator", "search")
                .appendQueryParameter("gsrsearch", "\"" + query.replace('"', ' ') + "\" filetype:audio")
                .appendQueryParameter("gsrnamespace", "6")
                .appendQueryParameter("gsrlimit", "50")
                .appendQueryParameter("prop", "imageinfo")
                .appendQueryParameter("iiprop", "url|mime")
                .appendQueryParameter("format", "json")
                .appendQueryParameter("formatversion", "2")
                .build();
        var connection = (HttpsURLConnection) new URL(endpoint.toString()).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("User-Agent", QueueMedia.FIXTURE_USER_AGENT);
        try {
            if (connection.getResponseCode() != 200) throw new IOException("Commons search failed");
            var json = new StringBuilder();
            try (var body = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                char[] buffer = new char[4096];
                for (int read; (read = body.read(buffer)) != -1; ) json.append(buffer, 0, read);
            }
            var response = new JSONObject(json.toString());
            if (response.has("error")) throw new IOException("Commons search failed");
            var result = response.optJSONObject("query");
            if (result == null) return Collections.emptyList();
            var pages = result.getJSONArray("pages");
            List<MediaItem> matches = new ArrayList<>();
            for (int i = 0; i < pages.length(); i++) {
                var page = pages.getJSONObject(i);
                var images = page.optJSONArray("imageinfo");
                if (images == null || images.length() == 0) continue;
                var file = images.getJSONObject(0);
                if (!"audio/mpeg".equals(file.optString("mime"))) continue;
                String uri = Uri.parse(file.getString("url")).buildUpon().clearQuery().fragment(null).build().toString();
                if (QueueMedia.NAVY_FIXTURE.equals(uri) || QueueMedia.ACADEMY_FIXTURE.equals(uri)) {
                    String artist = QueueMedia.NAVY_FIXTURE.equals(uri) ? NAVY : ACADEMY;
                    matches.add(QueueMedia.streamingFixture(uri, page.getString("title").substring("File:".length()), artist));
                }
            }
            return matches;
        } finally {
            connection.disconnect();
        }
    }
}
