package com.example.nghenhac.domain.model;

public final class MusicTrack {
    public enum Availability { AVAILABLE, UNKNOWN, EMBED_DISABLED, REGION_BLOCKED, UNAVAILABLE }

    public final TrackKey key;
    public final TrackKey originKey;
    public final String title, artistOrChannel, album, artwork, sourceUri;
    public final Long durationMs;
    public final Availability availability;
    public final PlaybackCapabilities capabilities;

    public MusicTrack(TrackKey key, String title, String artistOrChannel, String album, String artwork,
                      Long durationMs, String sourceUri, Availability availability) {
        this(key, title, artistOrChannel, album, artwork, durationMs, sourceUri, availability, null);
    }

    public MusicTrack(TrackKey key, String title, String artistOrChannel, String album, String artwork,
                      Long durationMs, String sourceUri, Availability availability, TrackKey originKey) {
        this.key = key;
        this.originKey = originKey;
        this.title = title;
        this.artistOrChannel = artistOrChannel;
        this.album = album;
        this.artwork = artwork;
        this.durationMs = durationMs;
        this.sourceUri = sourceUri;
        this.availability = availability;
        boolean local = key.source == MusicSource.LOCAL;
        // Embedded video is a YouTube capability only; a SOUNDCLOUD identity is never routed to the YouTube player.
        boolean youtube = key.source == MusicSource.YOUTUBE;
        this.capabilities = new PlaybackCapabilities(local, youtube && (availability == Availability.AVAILABLE
                || availability == Availability.UNKNOWN), !local);
    }
}
