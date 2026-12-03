package com.example.nghenhac.playback.soundcloud;

import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;

import java.util.Locale;

/**
 * TASK15B.1: stable identity of one public SoundCloud track.
 *
 * <p>The key is the canonical permalink (https, host soundcloud.com, lower-case "/user/slug", no query/fragment/
 * tracking). It is available in every profile before any network call, matches the existing persisted keys
 * ({@code SOUNDCLOUD:<permalink>} in downloads, Saved Links and the verified catalog) and never contains a signed
 * stream URL. The numeric track id / URN ({@code soundcloud:tracks:<id>}) is an attribute learnt from the resolver,
 * not the key, so Standard builds and offline restores keep the same identity.</p>
 *
 * <p>Different permalinks are different tracks: a re-upload or another recording is never merged by title.</p>
 */
public final class SoundCloudIdentity {
    public static final String SOURCE_PREFIX = "SOUNDCLOUD:";
    public static final String ORIGINAL_DOWNLOAD_PREFIX = "YTDLP_SOUNDCLOUD:";
    private static final String HOST = "https://soundcloud.com/";

    private SoundCloudIdentity() {}

    /** Normalised single-track permalink, or null (playlists/sets, profiles, private tokens, other hosts). */
    public static String permalink(String input) {
        String link = SoundCloudLink.canonical(input);
        if (link == null) return null;
        String path = link.substring(HOST.length());
        String[] parts = path.split("/");
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) return null;
        return HOST + path.toLowerCase(Locale.ROOT);
    }

    public static TrackKey key(String input) {
        String link = permalink(input);
        return link == null ? null : new TrackKey(MusicSource.SOUNDCLOUD, link);
    }

    public static MusicTrack track(String input, String title, String artist, String artwork, Long duration) {
        TrackKey key = key(input);
        if (key == null) return null;
        return new MusicTrack(key, title == null || title.isBlank() ? fallbackTitle(key.id) : title,
                artist == null || artist.isBlank() ? fallbackArtist(key.id) : artist,
                "SoundCloud", SoundCloudEmbedClient.isThumbnail(artwork) ? artwork : null,
                duration != null && duration > 0 ? duration : null, key.id, MusicTrack.Availability.UNKNOWN);
    }

    /** The SoundCloud track a completed download came from ("SOUNDCLOUD:" verified source or uploader original). */
    public static TrackKey fromDownloadSource(String sourceKey) {
        if (sourceKey == null) return null;
        if (sourceKey.startsWith(SOURCE_PREFIX)) return key(sourceKey.substring(SOURCE_PREFIX.length()));
        if (sourceKey.startsWith(ORIGINAL_DOWNLOAD_PREFIX)) return key(sourceKey.substring(ORIGINAL_DOWNLOAD_PREFIX.length()));
        return null;
    }

    /** Download-table keys that may hold a file for this track (verified source first, then uploader original). */
    public static String[] downloadKeys(TrackKey key) {
        if (key == null || key.source != MusicSource.SOUNDCLOUD) return new String[0];
        return new String[]{SOURCE_PREFIX + key.id, ORIGINAL_DOWNLOAD_PREFIX + key.id};
    }

    public static String urn(String trackId) {
        return trackId != null && trackId.matches("\\d{1,20}") ? "soundcloud:tracks:" + trackId : null;
    }

    /** Readable placeholder title from the permalink slug, used only until real metadata arrives. */
    public static String fallbackTitle(String permalink) {
        String link = permalink(permalink);
        return link == null ? null : humanize(link.substring(link.lastIndexOf('/') + 1));
    }

    /** Readable placeholder uploader from the permalink user segment. */
    public static String fallbackArtist(String permalink) {
        String link = permalink(permalink);
        if (link == null) return null;
        String path = link.substring(HOST.length());
        return humanize(path.substring(0, path.indexOf('/')));
    }

    static String humanize(String slug) {
        var words = slug.replace('_', '-').split("-+");
        var out = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.length() == 0 ? slug : out.toString();
    }
}
