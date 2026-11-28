package com.example.nghenhac.domain.model;

public final class PlaybackCapabilities {
    public final boolean nativeAudio, embeddedVideo, background, seek, nativeQueue, download;
    public final boolean openExternal, equalizer, visualizer, canPlay;

    PlaybackCapabilities(boolean nativeAudio, boolean embeddedVideo, boolean openExternal) {
        this.nativeAudio = nativeAudio;
        this.embeddedVideo = embeddedVideo;
        this.openExternal = openExternal;
        canPlay = nativeAudio || embeddedVideo;
        background = nativeAudio;
        seek = canPlay;
        nativeQueue = nativeAudio;
        download = false;
        equalizer = false;
        visualizer = false;
    }
}
