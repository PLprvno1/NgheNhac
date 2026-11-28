package com.example.nghenhac.domain.playback;

import com.example.nghenhac.domain.model.MusicTrack;

public final class PlaybackResolver {
    public enum Target { NATIVE, EMBEDDED, EXTERNAL }

    private PlaybackResolver() {}

    public static Target resolve(MusicTrack track) {
        if (track.capabilities.nativeAudio) return Target.NATIVE;
        return track.capabilities.embeddedVideo ? Target.EMBEDDED : Target.EXTERNAL;
    }
}
