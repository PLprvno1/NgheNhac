package com.example.nghenhac.playback.nativeaudio;

final class AudioResolutionException extends Exception {
    enum Reason {
        NETWORK_ERROR, TIMEOUT, NO_AUDIO_STREAM, UNSUPPORTED_FORMAT,
        SOURCE_UNAVAILABLE, ACCESS_DENIED, EXPIRED_RESOURCE, PLAYBACK_ERROR
    }

    private final Reason reason;

    AudioResolutionException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    Reason reason() {
        return reason;
    }
}
