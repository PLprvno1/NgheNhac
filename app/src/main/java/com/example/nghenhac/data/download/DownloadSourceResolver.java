package com.example.nghenhac.data.download;

import android.content.Context;

import com.example.nghenhac.R;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DownloadSourceResolver {
    public enum Capability { CHECKING, AVAILABLE, UNAVAILABLE, UNSUPPORTED, AUTHORIZATION_REQUIRED, ALREADY_DOWNLOADED }
    public record Source(String key, String title, String url, String format, String artist,
                         String rights, String attribution, String sha1) {
        public Source(String key, String title, String url) {
            this(key, title, url, "", "", "", "", "");
        }
        public boolean local() { return key.startsWith("FILE:"); }
    }

    private final java.util.concurrent.ConcurrentHashMap<String,String> albums=new java.util.concurrent.ConcurrentHashMap<>();
    public String album(String key){String value=albums.get(key);return value==null || value.isEmpty()?null:value;}
    private final List<Source> catalog;
    private final java.util.concurrent.ConcurrentHashMap<String,java.util.Map<String,String>> directHeaders=new java.util.concurrent.ConcurrentHashMap<>();
    public java.util.Map<String,String> headers(String key){return directHeaders.getOrDefault(key,java.util.Collections.emptyMap());}
    private final java.util.Map<String,String> licenseSources=new java.util.HashMap<>();
    private final java.util.Map<String,String> providers=new java.util.HashMap<>();
    private final java.util.Map<String,String> artworks=new java.util.HashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String,Source> resolved = new java.util.concurrent.ConcurrentHashMap<>();

    public DownloadSourceResolver(Context context) {
        var entries = new ArrayList<Source>();
        try (var stream = context.getResources().openRawResource(R.raw.download_sources)) {
            var bytes = new java.io.ByteArrayOutputStream();
            byte[] block = new byte[4096];
            for (int count; (count = stream.read(block)) != -1;) bytes.write(block, 0, count);
            var items = new JSONArray(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            for (int i = 0; i < items.length(); i++) {
                var item = items.getJSONObject(i);
                String key = item.getString("key");
                if (!key.startsWith("YOUTUBE:") && !key.startsWith("SOUNDCLOUD:") && !key.startsWith("LICENSED:")) continue;
                licenseSources.put(key,item.optString("licenseSource"));
                providers.put(key,item.optString("provider"));
                String art=item.optString("artwork");
                if(com.example.nghenhac.playback.soundcloud.SoundCloudEmbedClient.isThumbnail(art))artworks.put(key,art);
                entries.add(new Source(key, item.getString("title"), validate(item.getString("url")).toASCIIString(),
                        item.optString("format"), item.optString("artist"), item.optString("rights"),
                        item.optString("attribution"), item.optString("sha1")));
            }
        } catch (IOException | JSONException | IllegalArgumentException failure) {
            entries.clear();licenseSources.clear();providers.clear();artworks.clear();
        }
        catalog = java.util.Collections.unmodifiableList(entries);
    }

    public Source resolve(String key) {
        Source known=catalog.stream().filter(source -> source.key().equals(key)).findFirst().orElse(null);
        return known!=null?known:resolved.get(key);
    }

    public Source resolveYouTube(com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest request) {
        Source source=resolve(request.sourceKey());
        if(source==null || !"CC0 1.0".equals(source.rights()) || !source.sha1().matches("[a-f0-9]{40}")
                || licenseSource(source.key()).isEmpty())return null;
        return source;
    }
    public String licenseSource(String key){return licenseSources.getOrDefault(key,"");}

    /** TASK15A: "ARTIST_OFFICIAL" (artist's own download) or "" (independent licensed archive). */
    public String provider(String key){return providers.getOrDefault(key,"");}
    /** Verified public SoundCloud artwork (https://iN.sndcdn.com/...) recorded with the mapping, or null. */
    public String artwork(String key){return artworks.get(key);}

    /**
     * TASK15A download capability for a SoundCloud track: only a curated, verified mapping to an independently
     * licensed file (artist's own download or licensed archive) with rights, licence page and pinned SHA-1.
     * Never derived from SoundCloud streaming access (public / ALLOW / HTTP 200 is not a download right).
     */
    public Source soundCloudVerified(String permalink){
        if(permalink==null)return null;
        Source source=catalog.stream().filter(s->s.key().equals("SOUNDCLOUD:"+permalink)).findFirst().orElse(null);
        if(source==null || source.rights().isEmpty() || !source.sha1().matches("[a-f0-9]{40}")
                || licenseSource(source.key()).isEmpty())return null;
        return source;
    }

    public Source registerYouTubeDirect(com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor descriptor){
        var source=descriptor.source();resolved.put(source.key(),source);directHeaders.put(source.key(),descriptor.headers());albums.put(source.key(),descriptor.album());return source;
    }

    public Source registerSoundCloudDirect(com.example.nghenhac.data.download.resolver.SoundCloudDirectDescriptor descriptor){
        var source=descriptor.source();resolved.put(source.key(),source);directHeaders.put(source.key(),descriptor.headers());albums.put(source.key(),descriptor.album());return source;
    }

    public Source registerResolved(com.example.nghenhac.data.download.resolver.ResolvedAudioSource descriptor) {
        Source source=descriptor.source();
        resolved.put(source.key(),source);
        return source;
    }

    public Source sample() { return resolve("LICENSED:bwv846"); }
    public List<Source> catalog() { return catalog; }

    public static boolean supportsConversion(String name) { return AudioConverter.supportsName(name); }

    public static Source localFile(android.net.Uri uri, String name) {
        if (uri == null || !"content".equals(uri.getScheme())) throw new IllegalArgumentException();
        String safe = name == null || name.trim().isEmpty() ? "Audio" : name.trim();
        int dot = safe.lastIndexOf('.');
        String extension = dot < 0 ? "" : safe.substring(dot + 1).toUpperCase(Locale.ROOT);
        return new Source("FILE:" + digest(uri.toString()), dot > 0 ? safe.substring(0, dot) : safe,
                uri.toString(), extension, "", "", "", "");
    }

    public Source independentFile(String input) {
        Source direct = userFile(input);
        return catalog.stream().filter(source -> source.url().equals(direct.url())).findFirst().orElse(direct);
    }

    public static Source userFile(String input) {
        URI uri = validate(input.trim());
        String path = uri.getPath();
        String name = path.substring(path.lastIndexOf('/') + 1).trim();
        int dot = name.lastIndexOf('.');
        String format = dot > 0 ? name.substring(dot + 1).toUpperCase(Locale.ROOT) : "";
        if (name.toLowerCase(Locale.ROOT).endsWith(".mp3")) name = name.substring(0, name.length() - 4);
        String title = name.isEmpty() ? uri.getHost() : name.substring(0, Math.min(name.length(), 100));
        String address = uri.toASCIIString();
        return new Source("DIRECT:" + digest(address), title, address, format, "", "", "", "");
    }

    // Mirrors source_url's single-address checks. Deliberately accepts only stable, independent file URLs.
    public static URI validate(String address) {
        try {
            URI uri = new URI(address).normalize();
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443) || uri.getRawPath().isEmpty()
                    || uri.getRawPath().equals("/")) throw new IllegalArgumentException();
            host = host.toLowerCase(Locale.ROOT);
            while (host.endsWith(".")) host = host.substring(0, host.length() - 1);
            for (String blocked : new String[]{"youtube.com", "youtu.be", "youtube-nocookie.com",
                    "googlevideo.com", "ytimg.com", "soundcloud.com", "sndcdn.com", "soundcloud.app.goo.gl"}) {
                if (host.equals(blocked) || host.endsWith("." + blocked)) throw new IllegalArgumentException();
            }
            return new URI("https://" + host + uri.getRawPath());
        } catch (URISyntaxException failure) {
            throw new IllegalArgumentException();
        }
    }

    private static String digest(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            var result = new StringBuilder(bytes.length * 2);
            for (byte next : bytes) {
                result.append(Character.forDigit((next >> 4) & 15, 16)).append(Character.forDigit(next & 15, 16));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}

