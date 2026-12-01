package com.example.nghenhac.playback.nativeaudio;

record AudioResolutionResult(AudioStreamDescriptor descriptor, AudioResolutionException error) {
    AudioResolutionResult {
        if ((descriptor == null) == (error == null)) {
            throw new IllegalArgumentException("Exactly one resolution outcome is required");
        }
    }
}
