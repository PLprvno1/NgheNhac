package com.example.nghenhac.playback.nativeaudio;

import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.OptIn;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.util.UnstableApi;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;
import com.example.nghenhac.playback.soundcloud.SoundCloudStream;

import java.util.UUID;

@OptIn(markerClass = UnstableApi.class)
public final class QueueMedia {
    private static final String URI = "nativeUri";
    // TASK15B.1 metadata provenance, persisted with the snapshot. Enrichment only replaces FALLBACK fields.
    static final String ORIGIN = "metadataOrigin", TRACK_ID = "soundcloudTrackId";
    private static final String FALLBACK_FIELDS = "fallbackFields", DOWNLOAD_ORIGIN = "downloadOrigin";
    private static final int FALLBACK_TITLE = 1, FALLBACK_ARTIST = 2;
    public static final String ORIGIN_FALLBACK = "fallback", ORIGIN_SEARCH = "search", ORIGIN_RESOLVER = "resolver";
    private static final String FIXTURE_HOST = "https://upload.wikimedia.org/wikipedia/commons/";
    static final String FIXTURE_USER_AGENT = "NgheNhac/1.0 (Android classroom audio study)";
    static final String NAVY_FIXTURE = FIXTURE_HOST + "f/fa/United_States_Navy_%28Anchors_Aweigh%29.mp3";
    static final String ACADEMY_FIXTURE = FIXTURE_HOST + "b/b5/%22Anchors_Aweigh%22_by_the_US_Naval_Academy_Band.mp3";
    static final String SHORT_TONE = "http://127.0.0.1:8765/short.mp3";
    static final String LONG_TONE = "http://127.0.0.1:8765/long.mp3";
    static final String AAC_FIXTURE = "http://127.0.0.1:8765/fixture.m4a";
    static final String OPUS_FIXTURE = "http://127.0.0.1:8765/fixture.webm";

    private QueueMedia() {}

    public static MediaItem fromTrack(MusicTrack track) {
        if (!track.capabilities.nativeQueue || track.sourceUri == null) return null;
        return create(UUID.randomUUID().toString(), track.sourceUri, track.title, track.artistOrChannel,
                track.album, track.artwork, track.durationMs, null, null, null,
                track.originKey == null ? null : track.originKey.storageKey());
    }

    static MediaItem create(String id, String source, CharSequence title, CharSequence artist, CharSequence album,
                            String artwork, Long duration) {
        return create(id, source, title, artist, album, artwork, duration, null, null);
    }

    static MediaItem create(String id, String source, CharSequence title, CharSequence artist, CharSequence album,
                            String artwork, Long duration, String origin, String trackId) {
        return create(id, source, title, artist, album, artwork, duration, origin, trackId, null, null);
    }

    static MediaItem create(String id, String source, CharSequence title, CharSequence artist, CharSequence album,
                            String artwork, Long duration, String origin, String trackId, Integer fields,
                            String downloadOrigin) {
        if (!isNative(source) || id == null || id.isEmpty()) return null;
        String uri = isLocal(source) ? source : SoundCloudIdentity.permalink(source);
        return build(id, uri, title, artist, album, artwork, duration, origin, trackId, fields, downloadOrigin);
    }

    /**
     * TASK15: native SoundCloud stream item. The URI is the public permalink (stable identity, safe to persist);
     * the player's ResolvingDataSource swaps it for a short-lived AAC HLS playlist at load time.
     */
    public static MediaItem soundCloud(String permalink, CharSequence title, CharSequence artist, String artwork,
                                       Long duration) {
        return soundCloud(permalink, title, artist, artwork, duration, ORIGIN_SEARCH, null);
    }

    /** @param origin where title/artist came from ({@link #ORIGIN_SEARCH} or {@link #ORIGIN_RESOLVER}). */
    public static MediaItem soundCloud(String permalink, CharSequence title, CharSequence artist, String artwork,
                                       Long duration, String origin, String trackId) {
        String link = SoundCloudIdentity.permalink(permalink);
        if (!isSoundCloudStream(link)) return null;
        // Source attribution (SoundCloud API terms: credit uploader + SoundCloud) travels with the item.
        return build(UUID.randomUUID().toString(), link, title, artist, "SoundCloud", artwork, duration,
                origin, trackId, null, null);
    }

    /** A public SoundCloud track permalink that this build can stream natively. */
    public static boolean isSoundCloudStream(String source) {
        return SoundCloudStream.available() && SoundCloudStream.trackPermalink(source) != null;
    }

    /** Anything the single native ExoPlayer may hold: local content or a supported native stream. */
    public static boolean isNative(String source) {
        return isLocal(source) || isSoundCloudStream(source);
    }

    static MediaItem streamingFixture(String source, String title, String artist) {
        return streamingFixture(source, title, artist, null, null);
    }

    static MediaItem streamingFixture(String source, String title, String artist, String mimeType, Long durationMs) {
        if (!isStreamingFixture(source)) throw new IllegalArgumentException("Unapproved audio fixture");
        return build(UUID.randomUUID().toString(), source, title, artist, null, null, durationMs)
                .buildUpon().setMimeType(mimeType).build();
    }

    static boolean isStreamingFixture(String source) {
        return BuildConfig.DEBUG && (NAVY_FIXTURE.equals(source) || ACADEMY_FIXTURE.equals(source)
                || SHORT_TONE.equals(source) || LONG_TONE.equals(source)
                || AAC_FIXTURE.equals(source) || OPUS_FIXTURE.equals(source));
    }

    private static MediaItem build(String id, String source, CharSequence title, CharSequence artist,
                                   CharSequence album, String artwork, Long duration) {
        return build(id, source, title, artist, album, artwork, duration, null, null, null, null);
    }

    private static MediaItem build(String id, String source, CharSequence title, CharSequence artist,
                                   CharSequence album, String artwork, Long duration, String origin, String trackId,
                                   Integer fields, String downloadOrigin) {
        Bundle extras = new Bundle();
        if (isNative(source)) extras.putString(URI, source);
        if (isSoundCloudStream(source)) {
            String slugTitle = SoundCloudIdentity.fallbackTitle(source);
            String slugArtist = SoundCloudIdentity.fallbackArtist(source);
            int fallback = fields == null ? 0 : fields & (FALLBACK_TITLE | FALLBACK_ARTIST);
            // Older snapshots used a single provenance value for both fields.
            if (fields == null && ORIGIN_FALLBACK.equals(origin)) {
                if (slugTitle.equals(title)) fallback |= FALLBACK_TITLE;
                if (slugArtist.equals(artist)) fallback |= FALLBACK_ARTIST;
            }
            if (blank(title)) { title = slugTitle; fallback |= FALLBACK_TITLE; }
            if (blank(artist)) { artist = slugArtist; fallback |= FALLBACK_ARTIST; }
            extras.putInt(FALLBACK_FIELDS, fallback);
            extras.putString(ORIGIN, fallback != 0 ? ORIGIN_FALLBACK : origin == null ? ORIGIN_SEARCH : origin);
            if (SoundCloudIdentity.urn(trackId) != null) extras.putString(TRACK_ID, trackId);
        } else if (isLocal(source)) {
            TrackKey key = SoundCloudIdentity.fromDownloadSource(downloadOrigin);
            if (key != null) extras.putString(DOWNLOAD_ORIGIN, key.storageKey());
        }
        MediaMetadata metadata = new MediaMetadata.Builder().setTitle(title).setArtist(artist)
                .setAlbumTitle(album).setArtworkUri(artwork == null ? null : Uri.parse(artwork))
                .setDurationMs(duration != null && duration >= 0 ? duration : null).setExtras(extras).build();
        var builder = new MediaItem.Builder().setMediaId(id).setUri(Uri.parse(source)).setMediaMetadata(metadata);
        if (isSoundCloudStream(source)) builder.setMimeType(MimeTypes.APPLICATION_M3U8).setCustomCacheKey(source);
        return builder.build();
    }

    static boolean isLocal(String source) {
        return source != null && "content".equals(Uri.parse(source).getScheme());
    }

    public static String uri(MediaItem item) {
        if (item == null) return null;
        if (item.localConfiguration != null) return item.localConfiguration.uri.toString();
        return item.mediaMetadata.extras == null ? null : item.mediaMetadata.extras.getString(URI);
    }

    /**
     * LOCAL library key only (favorites, lyrics, history, visualizer still operate on LOCAL tracks). Use
     * {@link #identity(MediaItem)} for the source-agnostic identity.
     */
    public static String trackKey(MediaItem item) {
        String source = uri(item);
        return isLocal(source) ? new TrackKey(MusicSource.LOCAL, source).storageKey() : null;
    }

    /** TASK15B.1: stable identity of any native item: LOCAL content URI or SOUNDCLOUD permalink; null otherwise. */
    public static TrackKey identity(MediaItem item) {
        String source = uri(item);
        if (isLocal(source)) return new TrackKey(MusicSource.LOCAL, source);
        return SoundCloudIdentity.key(source);
    }

    public static MusicTrack soundCloudTrack(MediaItem item) {
        if (!isSoundCloudStream(uri(item))) return null;
        var data = item.mediaMetadata;
        return SoundCloudIdentity.track(uri(item), data.title == null ? null : data.title.toString(),
                data.artist == null ? null : data.artist.toString(),
                data.artworkUri == null ? null : data.artworkUri.toString(), data.durationMs);
    }

    public static String metadataOrigin(MediaItem item) {
        return item == null || item.mediaMetadata.extras == null ? null : item.mediaMetadata.extras.getString(ORIGIN);
    }

    public static String soundCloudTrackId(MediaItem item) {
        return item == null || item.mediaMetadata.extras == null ? null : item.mediaMetadata.extras.getString(TRACK_ID);
    }

    public static TrackKey downloadOrigin(MediaItem item) {
        if (!isLocal(uri(item)) || item.mediaMetadata.extras == null) return null;
        return SoundCloudIdentity.fromDownloadSource(item.mediaMetadata.extras.getString(DOWNLOAD_ORIGIN));
    }

    static Integer fallbackFields(MediaItem item) {
        Bundle extras = item.mediaMetadata.extras;
        return extras != null && extras.containsKey(FALLBACK_FIELDS) ? extras.getInt(FALLBACK_FIELDS) : null;
    }

    /**
     * Fill a SoundCloud item from resolver metadata: missing fields always, title/artist only while they are the
     * permalink fallback. Search-provided text is never overwritten. Returns null when nothing changes.
     */
    static MediaItem enriched(MediaItem item, String title, String artist, String artwork, Long duration, String trackId) {
        if (item == null || !isSoundCloudStream(uri(item))) return null;
        var metadata = item.mediaMetadata;
        Integer fields = fallbackFields(item);
        int fallback = fields == null ? 0 : fields;
        String knownId = soundCloudTrackId(item);
        if (knownId != null && SoundCloudIdentity.urn(trackId) != null && !knownId.equals(trackId)) return null;
        var builder = metadata.buildUpon();
        Bundle extras = metadata.extras == null ? new Bundle() : new Bundle(metadata.extras);
        boolean changed = false;
        if (!blank(title) && ((fallback & FALLBACK_TITLE) != 0 || blank(metadata.title))) {
            builder.setTitle(title);
            fallback &= ~FALLBACK_TITLE;
            changed = true;
        }
        if (!blank(artist) && ((fallback & FALLBACK_ARTIST) != 0 || blank(metadata.artist))) {
            builder.setArtist(artist);
            fallback &= ~FALLBACK_ARTIST;
            changed = true;
        }
        if (artwork != null && metadata.artworkUri == null) {
            builder.setArtworkUri(Uri.parse(artwork));
            changed = true;
        }
        if (duration != null && duration > 0 && metadata.durationMs == null) {
            builder.setDurationMs(duration);
            changed = true;
        }
        if (SoundCloudIdentity.urn(trackId) != null && !trackId.equals(extras.getString(TRACK_ID))) {
            extras.putString(TRACK_ID, trackId);
            changed = true;
        }
        if (fields != null && fallback != fields) {
            extras.putInt(FALLBACK_FIELDS, fallback);
            if (fallback == 0) extras.putString(ORIGIN, ORIGIN_RESOLVER);
        }
        if (!changed) return null;
        return item.buildUpon().setMediaMetadata(builder.setExtras(extras).build()).build();
    }

    private static boolean blank(CharSequence value) {
        return value == null || value.toString().trim().isEmpty();
    }
}
