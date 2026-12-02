package com.example.nghenhac.playback.nativeaudio;

import androidx.media3.common.MediaItem;

public final class PlaybackState {
    public final MediaItem item;
    public final long positionMs, durationMs;
    public final boolean playing, willPlay, buffering, canSeek, hasPrevious, hasNext, error;
    public final boolean canSpeed, canSkip, interrupted;
    public final float speed;
    public final int errorMessage;
    public final int engineState;
    public final boolean ready,ended;

    PlaybackState(MediaItem item, long positionMs, long durationMs, boolean playing, boolean willPlay,
                  boolean buffering, boolean canSeek, boolean hasPrevious, boolean hasNext, int errorMessage,
                  float speed, boolean canSpeed, boolean canSkip, boolean interrupted,int engineState) {
        this.engineState=engineState;
        ready=engineState==androidx.media3.common.Player.STATE_READY;
        ended=engineState==androidx.media3.common.Player.STATE_ENDED;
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
        this.speed = speed;
        this.canSpeed = canSpeed;
        this.canSkip = canSkip;
        this.interrupted = interrupted;
        error = errorMessage != 0;
    }
}
