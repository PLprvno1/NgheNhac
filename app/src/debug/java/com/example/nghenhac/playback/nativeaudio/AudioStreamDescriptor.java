package com.example.nghenhac.playback.nativeaudio;

record AudioStreamDescriptor(String contentId, String playbackUri, String mimeType, String container,
                             String codec, Integer nominalBitrateKbps, Long durationMs,
                             Delivery deliveryMethod, Boolean seekable, Long expiresAtEpochMs) {
    enum Delivery { PROGRESSIVE_HTTP }

    AudioStreamDescriptor(String contentId, String playbackUri, String mimeType, String container,
                          String codec, Integer nominalBitrateKbps, Long durationMs) {
        this(contentId, playbackUri, mimeType, container, codec, nominalBitrateKbps, durationMs,
                Delivery.PROGRESSIVE_HTTP, null, null);
    }

    // Playback addresses are deliberately omitted from diagnostics.
    @Override public String toString() {
        return contentId + " " + mimeType + " " + container + " " + codec
                + " nominalKbps=" + nominalBitrateKbps + " durationMs=" + durationMs;
    }
}
