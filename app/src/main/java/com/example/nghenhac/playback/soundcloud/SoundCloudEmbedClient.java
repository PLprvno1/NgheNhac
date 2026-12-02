package com.example.nghenhac.playback.soundcloud;

import org.json.JSONException;
import org.json.JSONObject;
import android.text.Html;
import android.os.CancellationSignal;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import javax.net.ssl.HttpsURLConnection;

public final class SoundCloudEmbedClient {
    private static final Pattern PLAYER = Pattern.compile(
            "<iframe\\b[^>]*\\s+src\\s*=\\s*[\"'](https://w\\.soundcloud\\.com/player/\\?[^\"']+)[\"']",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern THUMBNAIL = Pattern.compile(
            "https://i[1-9]\\.sndcdn\\.com/[a-zA-Z0-9_-]+\\.(?:jpg|jpeg|png)");

    public record Embed(String title, String artist, String playerUrl, String thumbnail) {}

    public static boolean isThumbnail(String value) {
        return value != null && THUMBNAIL.matcher(value).matches();
    }

    static final class Unavailable extends IOException {
        Unavailable(int status) { super("oEmbed status " + status); }
    }

    public Embed load(String link) throws IOException, JSONException {
        return load(link, new CancellationSignal());
    }

    public Embed load(String link, CancellationSignal signal) throws IOException, JSONException {
        signal.throwIfCanceled();
        if (!link.equals(SoundCloudLink.canonical(link))) throw new IllegalArgumentException("Invalid public link");
        var url = new URL("https://soundcloud.com/oembed?format=json&url="
                + URLEncoder.encode(link, StandardCharsets.UTF_8.name()));
        var connection = (HttpsURLConnection) url.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(7000);
        connection.setReadTimeout(7000);
        connection.setUseCaches(false);
        connection.setRequestProperty("Accept", "application/json");
        signal.setOnCancelListener(connection::disconnect);
        try {
            signal.throwIfCanceled();
            int status = connection.getResponseCode();
            if (status == 400 || status == 401 || status == 403 || status == 404 || status == 410) {
                throw new Unavailable(status);
            }
            if (status != 200) throw new IOException("oEmbed status " + status);
            var json = new StringBuilder();
            try (var input = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                char[] buffer = new char[1024];
                for (int read; (read = input.read(buffer)) != -1;) {
                    if (json.length() + read > 32768) throw new IOException("Unexpected oEmbed size");
                    json.append(buffer, 0, read);
                }
            }
            var body = new JSONObject(json.toString());
            var player = PLAYER.matcher(body.optString("html"));
            if (!player.find()) throw new Unavailable(200);
            String thumbnail = body.optString("thumbnail_url");
            return new Embed(body.optString("title"), body.optString("author_name"),
                    Html.fromHtml(player.group(1), Html.FROM_HTML_MODE_LEGACY).toString(),
                    isThumbnail(thumbnail) ? thumbnail : null);
        } finally {
            signal.setOnCancelListener(null);
            connection.disconnect();
        }
    }
}
