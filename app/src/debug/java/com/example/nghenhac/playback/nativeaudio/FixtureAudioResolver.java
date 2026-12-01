package com.example.nghenhac.playback.nativeaudio;

import androidx.annotation.Nullable;

final class FixtureAudioResolver {
    static final String AAC = "fixture-aac";
    static final String OPUS = "fixture-opus";

    @Nullable AudioStreamDescriptor resolve(String contentId) {
        if (AAC.equals(contentId)) {
            return new AudioStreamDescriptor(AAC, QueueMedia.AAC_FIXTURE, "audio/mp4",
                    "m4a", "mp4a.40.2", 128, 36_000L);
        }
        if (OPUS.equals(contentId)) {
            return new AudioStreamDescriptor(OPUS, QueueMedia.OPUS_FIXTURE, "audio/webm",
                    "webm", "opus", 96, 150_000L);
        }
        return null;
    }
}
