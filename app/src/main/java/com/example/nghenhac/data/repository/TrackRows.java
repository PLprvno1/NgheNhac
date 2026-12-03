package com.example.nghenhac.data.repository;

import com.example.nghenhac.data.database.LocalTrackEntity;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;

public final class TrackRows {
    private TrackRows() {}

    static LocalTrackEntity stored(MusicTrack track) {
        if (track.key.source != MusicSource.SOUNDCLOUD) return LocalMusicProvider.stored(track, false);
        var publicTrack = SoundCloudIdentity.track(track.key.id, track.title, track.artistOrChannel,
                track.artwork, track.durationMs);
        if (publicTrack == null) throw new IllegalArgumentException("Expected a public SoundCloud track");
        var row = new LocalTrackEntity();
        row.trackKey = publicTrack.key.storageKey();
        row.uri = publicTrack.key.id;
        row.title = publicTrack.title;
        row.artist = publicTrack.artistOrChannel;
        row.album = publicTrack.album;
        row.artwork = publicTrack.artwork;
        row.durationMs = publicTrack.durationMs;
        return row;
    }

    public static MusicTrack restored(LocalTrackEntity row) {
        var key = TrackKey.parse(row.trackKey);
        if (key != null && key.source == MusicSource.SOUNDCLOUD) {
            return SoundCloudIdentity.track(key.id, row.title, row.artist, row.artwork, row.durationMs);
        }
        return LocalMusicProvider.restored(row);
    }
}
