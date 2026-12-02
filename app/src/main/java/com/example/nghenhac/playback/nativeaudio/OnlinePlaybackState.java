package com.example.nghenhac.playback.nativeaudio;

/** Observed foreground engine data, never a second engine or a claim of system controls. -1 = unknown. */
public record OnlinePlaybackState(PlaybackOwnership.Source source,long sessionId,String identity,String title,
        String artist,String artwork,long positionMs,long durationMs,Status status,boolean canSeek,boolean previous,boolean next) {
    public enum Status { LOADING, READY, PLAYING, PAUSED, ENDED, ERROR, UNAVAILABLE }
    public boolean systemControls(){return false;}
    public boolean background(){return false;}
}
