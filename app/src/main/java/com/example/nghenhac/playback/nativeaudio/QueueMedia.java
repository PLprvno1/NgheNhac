package com.example.nghenhac.playback.nativeaudio;

import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.OptIn;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.util.UnstableApi;

import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.TrackKey;

import java.util.UUID;

@OptIn(markerClass = UnstableApi.class)
public final class QueueMedia {
    private static final String URI = "nativeUri";

    private QueueMedia() {}

    static MediaItem fromTrack(MusicTrack track) {
        if (!track.capabilities.nativeQueue || track.sourceUri == null) return null;
        return create(UUID.randomUUID().toString(), track.sourceUri, track.title, track.artistOrChannel,
                track.album, track.artwork, track.durationMs);
    }

    static MediaItem create(String id, String source, CharSequence title, CharSequence artist, CharSequence album,
                            String artwork, Long duration) {
        if (!isLocal(source) || id == null || id.isEmpty()) return null;
        Bundle extras = new Bundle();
        extras.putString(URI, source);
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
        return source == null ? null : new TrackKey(MusicSource.LOCAL, source).storageKey();
    }
}
