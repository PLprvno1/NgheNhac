package com.example.nghenhac.data.youtube;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.SystemClock;
import android.text.Html;
import android.text.TextUtils;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.InterruptedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import javax.net.ssl.HttpsURLConnection;

public final class YouTubeSearch {
    static final String MARKET = "VN";
    private static final YouTubeSession SESSION = new YouTubeSession();
    private static final Map<String, AtomicInteger> REQUESTS = new ConcurrentHashMap<>();

    private YouTubeSearch() {}

    static final class Page {
        final List<Video> videos;
        final String nextToken;
        boolean partialMetadata;

        Page(List<Video> videos, String nextToken) {
            this.videos = videos;
            this.nextToken = nextToken;
        }
    }

    static final class Video {
        final String id;
        final String title;
        final String channel;
        final String thumbnail;
        String duration = "";
        Boolean embeddable;
        boolean restrictedInMarket;
        boolean unavailable;

        Video(String id, String title, String channel, String thumbnail) {
            this.id = id;
            this.title = title;
            this.channel = channel;
            this.thumbnail = thumbnail;
        }
    }

    public static boolean validVideoId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]{11}");
    }

    static Page search(Context context, String query, String pageToken, YouTubeOptions options,
                       CancellationSignal cancellation, boolean refresh)
            throws IOException, JSONException {
        String fingerprint = signingFingerprint(context);
        Uri.Builder uri = searchUri(query, pageToken, options)
                .appendQueryParameter("videoCategoryId", "10")
                .appendQueryParameter("videoEmbeddable", "true")
                .appendQueryParameter("videoSyndicated", "true")
                .appendQueryParameter("regionCode", MARKET)
                .appendQueryParameter("videoDuration", options.length().parameter);
        JSONObject response = request("search", uri.build(), context, fingerprint, cancellation, refresh);
        Page page = new Page(parse(response), response.optString("nextPageToken", ""));
        if (!page.videos.isEmpty()) {
            try {
                enrich(page, context, fingerprint, cancellation, false, refresh);
            } catch (IOException | JSONException e) {
                if (cancellation.isCanceled()) {
                    throw e;
                }
                page.partialMetadata = true;
                if (BuildConfig.DEBUG) {
                    Log.i("MusicPoc", "YouTube videos.list: metadata unavailable");
                }
            }
        }
        if (BuildConfig.DEBUG) {
            Log.i("MusicPoc", "YouTube search parsed results=" + page.videos.size());
        }
        return page;
    }

    static Page featured(Context context, CancellationSignal signal) throws IOException, JSONException {
        JSONObject response = request("videos", endpoint("videos")
                .appendQueryParameter("part", "snippet,contentDetails,status")
                .appendQueryParameter("chart", "mostPopular")
                .appendQueryParameter("regionCode", MARKET)
                .appendQueryParameter("videoCategoryId", "10")
                .appendQueryParameter("maxResults", "8").build(), context, signingFingerprint(context), signal);
        List<Video> videos = new ArrayList<>();
        JSONArray items = response.getJSONArray("items");
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            JSONObject snippet = item.getJSONObject("snippet");
            String id = item.optString("id");
            if (validVideoId(id) && "10".equals(snippet.optString("categoryId"))) {
                Video video = video(id, snippet, false);
                applyMetadata(video, item);
                videos.add(video);
            }
        }
        if (BuildConfig.DEBUG) Log.i("MusicPoc", "YouTube featured parsed music results=" + videos.size());
        return new Page(videos, null);
    }

    static YouTubeCollection.Page collections(Context context, String query, String token, YouTubeOptions options,
                                                CancellationSignal signal, boolean refresh) throws IOException, JSONException {
        JSONObject response = request("search", searchUri(query, token, options).build(), context,
                signingFingerprint(context), signal, refresh);
        JSONArray items = response.getJSONArray("items");
        List<YouTubeCollection> collections = new ArrayList<>();
        var kind = options.kind();
        String key = kind == YouTubeOptions.Kind.CHANNEL ? "channelId" : "playlistId";
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            String id = item.getJSONObject("id").optString(key);
            if (validCollectionId(id)) collections.add(collection(id, kind, item, true));
        }
        return new YouTubeCollection.Page(collections, token(response));
    }

    static YouTubeCollection collection(Context context, String id, YouTubeOptions.Kind kind,
                                         CancellationSignal signal) throws IOException, JSONException {
        if (!validCollectionId(id) || kind == YouTubeOptions.Kind.VIDEO) throw new IOException("Invalid ID");
        String resource = kind == YouTubeOptions.Kind.CHANNEL ? "channels" : "playlists";
        JSONArray items = request(resource, endpoint(resource).appendQueryParameter("part", "snippet,contentDetails")
                        .appendQueryParameter("id", id).build(), context, signingFingerprint(context), signal)
                .getJSONArray("items");
        if (items.length() == 0) throw new YouTubeApiError(404, "collectionNotFound");
        return collection(id, kind, items.getJSONObject(0), false);
    }

    static Page playlistVideos(Context context, String id, String pageToken, CancellationSignal signal)
            throws IOException, JSONException {
        String fingerprint = signingFingerprint(context);
        Uri.Builder uri = endpoint("playlistItems")
                .appendQueryParameter("part", "snippet,contentDetails")
                .appendQueryParameter("playlistId", id)
                .appendQueryParameter("maxResults", "12");
        if (pageToken != null) uri.appendQueryParameter("pageToken", pageToken);
        JSONObject response = request("playlistItems", uri.build(), context, fingerprint, signal);
        JSONArray items = response.getJSONArray("items");
        List<Video> videos = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            String videoId = item.getJSONObject("contentDetails").optString("videoId");
            if (validVideoId(videoId)) videos.add(video(videoId, item.getJSONObject("snippet"), false));
        }
        Page page = new Page(videos, token(response));
        if (!videos.isEmpty()) enrich(page, context, fingerprint, signal, true, false);
        return page;
    }

    static Page channelVideos(Context context, String id, String pageToken, CancellationSignal cancellation)
            throws IOException, JSONException {
        String fingerprint = signingFingerprint(context);
        Uri.Builder uri = endpoint("search").appendQueryParameter("part", "snippet")
                .appendQueryParameter("type", "video").appendQueryParameter("channelId", id)
                .appendQueryParameter("order", "date").appendQueryParameter("regionCode", MARKET)
                .appendQueryParameter("maxResults", "10");
        if (pageToken != null) uri.appendQueryParameter("pageToken", pageToken);
        JSONObject response = request("search", uri.build(), context, fingerprint, cancellation);
        Page page = new Page(parse(response), token(response));
        if (!page.videos.isEmpty()) enrich(page, context, fingerprint, cancellation, true, false);
        return page;
    }

    private static Uri.Builder searchUri(String query, String token, YouTubeOptions options) {
        Uri.Builder uri = endpoint("search").appendQueryParameter("part", "snippet")
                .appendQueryParameter("type", options.kind().parameter)
                .appendQueryParameter("order", options.order().parameter)
                .appendQueryParameter("fields", "nextPageToken,items(id,snippet(title,channelTitle,thumbnails(medium,default,high)))")
                .appendQueryParameter("maxResults", "10")
                .appendQueryParameter("q", query);
        if (token != null) uri.appendQueryParameter("pageToken", token);
        return uri;
    }

    private static String token(JSONObject response) {
        String token = response.optString("nextPageToken");
        return token.isEmpty() ? null : token;
    }

    private static boolean validCollectionId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]{1,100}");
    }

    private static YouTubeCollection collection(String id, YouTubeOptions.Kind kind, JSONObject item,
                                                 boolean fromSearch) throws JSONException {
        JSONObject snippet = item.getJSONObject("snippet");
        JSONObject details = item.optJSONObject("contentDetails");
        JSONObject related = details == null ? null : details.optJSONObject("relatedPlaylists");
        String uploads = related == null ? "" : related.optString("uploads");
        int count = details == null ? -1 : details.optInt("itemCount", -1);
        return new YouTubeCollection(kind, id, title(snippet, "title", fromSearch),
                title(snippet, "channelTitle", fromSearch), thumbnail(snippet),
                title(snippet, "description", fromSearch), validCollectionId(uploads) ? uploads : null,
                count < 0 ? null : count);
    }

    private static void enrich(Page page, Context context, String fingerprint, CancellationSignal cancellation,
                               boolean markMissing, boolean refresh)
            throws IOException, JSONException {
        Map<String, List<Video>> byId = new java.util.LinkedHashMap<>();
        for (Video video : page.videos) {
            byId.computeIfAbsent(video.id, id -> new ArrayList<>()).add(video);
        }
        Uri uri = endpoint("videos")
                .appendQueryParameter("part", "contentDetails,status")
                .appendQueryParameter("id", TextUtils.join(",", byId.keySet()))
                .appendQueryParameter("fields", "items(id,contentDetails(duration,regionRestriction),status/embeddable)")
                .build();
        JSONArray items = request("videos", uri, context, fingerprint, cancellation, refresh).getJSONArray("items");
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.getJSONObject(index);
            List<Video> matches = byId.remove(item.optString("id"));
            if (matches == null) continue;
            for (Video video : matches) {
                applyMetadata(video, item);
                page.partialMetadata |= video.duration.isEmpty() || video.embeddable == null;
            }
        }
        if (markMissing) byId.values().forEach(matches -> matches.forEach(video -> video.unavailable = true));
        page.partialMetadata |= !byId.isEmpty();
    }

    private static void applyMetadata(Video video, JSONObject item) throws JSONException {
        JSONObject details = item.optJSONObject("contentDetails");
        if (details != null) {
            video.duration = details.optString("duration");
            JSONObject region = details.optJSONObject("regionRestriction");
            if (region != null) {
                JSONArray allowed = region.optJSONArray("allowed");
                video.restrictedInMarket = (allowed != null && !containsMarket(allowed))
                        || containsMarket(region.optJSONArray("blocked"));
            }
        }
        JSONObject status = item.optJSONObject("status");
        if (status != null && status.opt("embeddable") instanceof Boolean) {
            video.embeddable = status.getBoolean("embeddable");
        }
    }

    private static boolean containsMarket(JSONArray markets) {
        if (markets != null) {
            for (int i = 0; i < markets.length(); i++) {
                if (MARKET.equals(markets.optString(i))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Uri.Builder endpoint(String resource) {
        return Uri.parse("https://www.googleapis.com/youtube/v3").buildUpon().appendPath(resource);
    }

    private static JSONObject request(String resource, Uri uri, Context context, String fingerprint,
                                      CancellationSignal cancellation) throws IOException, JSONException {
        return request(resource, uri, context, fingerprint, cancellation, false);
    }

    private static JSONObject request(String resource, Uri uri, Context context, String fingerprint,
                                      CancellationSignal cancellation, boolean refresh) throws IOException, JSONException {
        YouTubeFailure.checkCredentials(context);
        JSONObject response = SESSION.get(uri.toString(), resource, cancellation, refresh,
                () -> fetch(resource, uri, context, fingerprint, cancellation));
        YouTubeFailure.checkCredentials(context);
        return response;
    }

    public static void clearSession() { SESSION.clear(); }

    private static JSONObject fetch(String resource, Uri uri, Context context, String fingerprint,
                                    CancellationSignal cancellation) throws IOException, JSONException {
        if (cancellation.isCanceled()) {
            throw new InterruptedIOException();
        }
        YouTubeFailure.checkNetwork(context);
        HttpsURLConnection connection = (HttpsURLConnection) new URL(uri.toString()).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setInstanceFollowRedirects(false);
        connection.setUseCaches(false);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("x-goog-api-key", BuildConfig.YOUTUBE_API_KEY);
        connection.setRequestProperty("X-Android-Package", context.getPackageName());
        connection.setRequestProperty("X-Android-Cert", fingerprint);
        cancellation.setOnCancelListener(connection::disconnect);
        long started = SystemClock.elapsedRealtime();
        int code = -1;
        String reason = "no_response";
        try {
            if (cancellation.isCanceled()) {
                throw new InterruptedIOException();
            }
            int count = REQUESTS.computeIfAbsent(resource, key -> new AtomicInteger()).incrementAndGet();
            if (BuildConfig.DEBUG) Log.i("MusicPoc", "YouTube " + resource + ".list: request #" + count);
            code = connection.getResponseCode();
            if (code != 200) {
                reason = errorReason(connection);
                throw new YouTubeApiError(code, reason);
            }
            reason = "OK";
            return new JSONObject(read(connection.getInputStream()));
        } finally {
            connection.disconnect();
            cancellation.setOnCancelListener(null);
            if (BuildConfig.DEBUG) {
                Log.i("MusicPoc", "YouTube " + resource + ".list: HTTP " + code + " " + reason
                        + " elapsedMs=" + (SystemClock.elapsedRealtime() - started));
            }
        }
    }

    private static String errorReason(HttpsURLConnection connection) {
        try {
            InputStream stream = connection.getErrorStream();
            if (stream != null) {
                JSONObject error = new JSONObject(read(stream)).getJSONObject("error");
                JSONArray details = error.optJSONArray("details");
                if (details != null) {
                    for (int i = 0; i < details.length(); i++) {
                        JSONObject detail = details.optJSONObject(i);
                        if (detail != null && "type.googleapis.com/google.rpc.ErrorInfo".equals(detail.optString("@type"))) {
                            String reason = detail.optString("reason");
                            if (isSafeReason(reason)) {
                                return reason;
                            }
                        }
                    }
                }
                JSONArray errors = error.optJSONArray("errors");
                JSONObject first = errors == null ? null : errors.optJSONObject(0);
                String reason = first == null ? error.optString("status") : first.optString("reason");
                if (isSafeReason(reason)) {
                    return reason;
                }
            }
        } catch (IOException | JSONException ignored) {
            // The HTTP status is sufficient when the response has no structured error.
        }
        return "REQUEST_FAILED";
    }

    private static boolean isSafeReason(String reason) {
        return reason.matches("[A-Za-z_]{1,64}");
    }

    @SuppressWarnings("deprecation")
    private static String signingFingerprint(Context context) throws IOException {
        try {
            boolean modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P;
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(),
                    modern ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES);
            Signature[] signatures = modern
                    ? (info.signingInfo == null ? null : info.signingInfo.getApkContentsSigners())
                    : info.signatures;
            if (signatures == null || signatures.length != 1) {
                throw new IOException(context.getString(R.string.signing_error));
            }
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(signatures[0].toByteArray());
            StringBuilder hex = new StringBuilder();
            for (byte value : digest) {
                hex.append(String.format(Locale.ROOT, "%02X", value & 0xff));
            }
            return hex.toString();
        } catch (PackageManager.NameNotFoundException | NoSuchAlgorithmException e) {
            throw new IOException(context.getString(R.string.signing_error));
        }
    }

    static List<Video> fixtures(Context context, String query) throws IOException, JSONException {
        List<Video> videos = parse(new JSONObject(read(context.getAssets().open("youtube-fixture.json"))));
        String match = query.toLowerCase(Locale.ROOT);
        videos.removeIf(video -> !video.title.toLowerCase(Locale.ROOT).contains(match)
                && !video.channel.toLowerCase(Locale.ROOT).contains(match));
        return videos;
    }

    private static List<Video> parse(JSONObject response) throws JSONException {
        JSONArray items = response.getJSONArray("items");
        List<Video> videos = new ArrayList<>();
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.getJSONObject(index);
            String id = item.getJSONObject("id").optString("videoId");
            if (!validVideoId(id)) {
                continue;
            }
            JSONObject snippet = item.getJSONObject("snippet");
            videos.add(video(id, snippet, true));
        }
        return videos;
    }

    private static Video video(String id, JSONObject snippet, boolean fromSearch) {
        String channel = title(snippet, "videoOwnerChannelTitle", fromSearch);
        return new Video(id, title(snippet, "title", fromSearch),
                channel.isEmpty() ? title(snippet, "channelTitle", fromSearch) : channel, thumbnail(snippet));
    }

    private static String thumbnail(JSONObject snippet) {
        JSONObject thumbnails = snippet.optJSONObject("thumbnails");
        if (thumbnails == null) return "";
        for (String size : new String[]{"medium", "default", "high"}) {
            JSONObject thumbnail = thumbnails.optJSONObject(size);
            if (thumbnail != null) return thumbnail.optString("url");
        }
        return "";
    }

    private static String title(JSONObject snippet, String field, boolean fromSearch) {
        String value = snippet.optString(field);
        return fromSearch ? Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString() : value;
    }

    public static String read(InputStream stream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder buffer = new StringBuilder();
            char[] chars = new char[4096];
            int count;
            while ((count = reader.read(chars)) != -1) {
                buffer.append(chars, 0, count);
            }
            return buffer.toString();
        }
    }
}
