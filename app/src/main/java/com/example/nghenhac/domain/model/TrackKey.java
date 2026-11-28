package com.example.nghenhac.domain.model;

import java.util.Objects;

public final class TrackKey {
    public final MusicSource source;
    public final String id;

    public TrackKey(MusicSource source, String id) {
        this.source = Objects.requireNonNull(source);
        this.id = Objects.requireNonNull(id);
    }

    public String storageKey() {
        return source.name() + ":" + id;
    }

    @Override public boolean equals(Object other) {
        if (!(other instanceof TrackKey)) return false;
        TrackKey key = (TrackKey) other;
        return source == key.source && id.equals(key.id);
    }

    @Override public int hashCode() {
        return Objects.hash(source, id);
    }
}
