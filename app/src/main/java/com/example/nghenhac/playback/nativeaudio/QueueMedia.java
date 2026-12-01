package com.example.nghenhac.playback.nativeaudio;

import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.OptIn;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.util.UnstableApi;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.TrackKey;

import java.util.UUID;

@OptIn(markerClass = UnstableApi.class)
public final class QueueMedia {
    private static final String URI = "nativeUri";
    private static final String FIXTURE_HOST = "https://upload.wikimedia.org/wikipedia/commons/";
    static final String FIXTURE_USER_AGENT = "NgheNhac/1.0 (Android classroom audio study)";
    static final String NAVY_FIXTURE = FIXTURE_HOST + "f/fa/United_States_Navy_%28Anchors_Aweigh%29.mp3";
    static final String ACADEMY_FIXTURE = FIXTURE_HOST + "b/b5/%22Anchors_Aweigh%22_by_the_US_Naval_Academy_Band.mp3";
    static final String SHORT_TONE = "http://127.0.0.1:8765/short.mp3";
    static final String LONG_TONE = "http://127.0.0.1:8765/long.mp3";
    static final String AAC_FIXTURE = "http://127.0.0.1:8765/fixture.m4a";
    static final String OPUS_FIXTURE = "http://127.0.0.1:8765/fixture.webm";

    private QueueMedia() {}

    static MediaItem fromTrack(MusicTrack track) {
        if (!track.capabilities.nativeQueue || track.sourceUri == null) return null;
        return create(UUID.randomUUID().toString(), track.sourceUri, track.title, track.artistOrChannel,
                track.album, track.artwork, track.durationMs);
    }

    static MediaItem create(String id, String source, CharSequence title, CharSequence artist, CharSequence album,
                            String artwork, Long duration) {
        if (!isLocal(source) || id == null || id.isEmpty()) return null;
        return build(id, source, title, artist, album, artwork, duration);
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
        Bundle extras = new Bundle();
        if (isLocal(source)) extras.putString(URI, source);
        MediaMetadata metadata = new MediaMetadata.Builder().setTitle(title).setArtist(artist)
                .setAlbumTitle(album).setArtworkUri(artwork == null ? null : Uri.parse(artwork))
                .setDurationMs(duration != null && duration >= 0 ? duration : null).setExtras(extras).build();
        return new MediaItem.Builder().setMediaId(id).setUri(Uri.parse(source)).setMediaMetadata(metadata).build();
    }

    static boolean isLocal(String source) {
        return source != null && "content".equals(Uri.parse(source).getScheme());
    }

    public static String uri(MediaItem item) {
        if (item == null) return null;
        if (item.localConfiguration != null) return item.localConfiguration.uri.toString();
        return item.mediaMetadata.extras == null ? null : item.mediaMetadata.extras.getString(URI);
    }

    public static String trackKey(MediaItem item) {
        String source = uri(item);
        return isLocal(source) ? new TrackKey(MusicSource.LOCAL, source).storageKey() : null;
    }
}
