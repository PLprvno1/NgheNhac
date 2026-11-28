package com.example.nghenhac.playback.nativeaudio;

import androidx.media3.common.MediaItem;

public final class PlaybackState {
    public final MediaItem item;
    public final long positionMs, durationMs;
    public final boolean playing, willPlay, buffering, canSeek, hasPrevious, hasNext, error;
    public final int errorMessage;

    PlaybackState(MediaItem item, long positionMs, long durationMs, boolean playing, boolean willPlay,
                  boolean buffering, boolean canSeek, boolean hasPrevious, boolean hasNext, int errorMessage) {
        this.item = item;
        this.positionMs = positionMs;
        this.durationMs = durationMs;
        this.playing = playing;
        this.willPlay = willPlay;
        this.buffering = buffering;
        this.canSeek = canSeek;
        this.hasPrevious = hasPrevious;
        this.hasNext = hasNext;
        this.errorMessage = errorMessage;
        error = errorMessage != 0;
    }
}
