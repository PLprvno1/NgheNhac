package com.example.nghenhac.playback.soundcloud;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;

public final class SoundCloudLink {
    private static final List<String> HOSTS = Arrays.asList("soundcloud.com", "www.soundcloud.com", "m.soundcloud.com");
    private static final Pattern ITEM = Pattern.compile("/[a-zA-Z0-9_-]+/(?:sets/)?[a-zA-Z0-9_-]+/?");
    private static final List<String> RESERVED = Arrays.asList(
            "discover", "search", "charts", "you", "stream", "tags", "pages", "settings");
    private static final List<String> PROFILE_SECTIONS = Arrays.asList("sets", "tracks", "albums",
            "popular-tracks", "reposts", "likes", "followers", "following", "comments");
    private static final Pattern SHARED_URL = Pattern.compile("(?i)(?<![\\w:/])https://[^\\s<>\"]+");
    private static final Pattern TRACKING = Pattern.compile(
            "(?:si|ref|p|c|in|in_system_playlist|utm_source|utm_medium|utm_campaign|utm_content|utm_term)=[a-zA-Z0-9_.%+~:/-]*");
    private static final Pattern SHORT_PATH = Pattern.compile("/[a-zA-Z0-9]{1,80}/?");

    private SoundCloudLink() {}

    public static String canonical(String input) {
        if (input == null || input.length() > 1024) return null;
        try {
            URI uri = new URI(input.trim());
            String host = uri.getHost();
            String path = uri.getRawPath();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null
                    || !HOSTS.contains(host.toLowerCase(Locale.ROOT))
                    || uri.getPort() != -1 || uri.getRawUserInfo() != null
                    || !trackingOnly(uri.getRawQuery())
                    || path == null || !ITEM.matcher(path).matches()
                    || RESERVED.contains(path.split("/")[1].toLowerCase(Locale.ROOT))) return null;
            String[] segments = path.split("/");
            if (segments.length == 3 && PROFILE_SECTIONS.contains(segments[2].toLowerCase(Locale.ROOT))) return null;
            return "https://soundcloud.com" + (path.endsWith("/") ? path.substring(0, path.length() - 1) : path);
        } catch (URISyntaxException failure) {
            return null;
        }
    }

    public static String fromSharedText(CharSequence text) {
        if (text == null || text.length() > 8192) return null;
        var urls = SHARED_URL.matcher(text);
        String result = null;
        while (urls.find()) {
            String link = accepted(urls.group().replaceFirst("[),.;!?]+$", ""));
            if (link == null) continue;
            if (result != null && !result.equals(link)) return null;
            result = link;
        }
        return result;
    }

    static String accepted(String input) {
        String link = canonical(input);
        return link != null ? link : shortLink(input);
    }

    private static String shortLink(String input) {
        if (input == null || input.length() > 1024) return null;
        try {
            URI uri = new URI(input.trim());
            String path = uri.getRawPath();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !"on.soundcloud.com".equalsIgnoreCase(uri.getHost())
                    || uri.getPort() != -1 || uri.getRawUserInfo() != null || !trackingOnly(uri.getRawQuery())
                    || path == null || !SHORT_PATH.matcher(path).matches()) return null;
            return "https://on.soundcloud.com" + path;
        } catch (URISyntaxException failure) {
            return null;
        }
    }

    static String redirect(String from, String location) {
        if (location == null) return null;
        try {
            return accepted(new URI(from).resolve(new URI(location)).toString());
        } catch (URISyntaxException failure) {
            return null;
        }
    }

    static String resolve(String input) throws IOException {
        String link = accepted(input);
        for (int step = 0; step < 3 && link != null; step++) {
            String full = canonical(link);
            if (full != null) return full;
            var connection = (HttpsURLConnection) new URL(link).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(4500);
            connection.setReadTimeout(4500);
            try {
                int status = connection.getResponseCode();
                if (status != 301 && status != 302 && status != 303 && status != 307 && status != 308) return null;
                link = redirect(link, connection.getHeaderField("Location"));
            } finally {
                connection.disconnect();
            }
        }
        return canonical(link);
    }

    private static boolean trackingOnly(String query) {
        if (query == null) return true;
        for (String entry : query.split("&", -1)) {
            if (!TRACKING.matcher(entry).matches()) return false;
        }
        return true;
    }
}
