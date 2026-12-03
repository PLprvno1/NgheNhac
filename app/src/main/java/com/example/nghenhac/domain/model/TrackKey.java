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

    /** Inverse of {@link #storageKey()} for the known namespaces; null for anything else (e.g. download-only keys). */
    public static TrackKey parse(String storageKey) {
        if (storageKey == null) return null;
        int colon = storageKey.indexOf(':');
        if (colon <= 0 || colon == storageKey.length() - 1) return null;
        String prefix = storageKey.substring(0, colon);
        for (MusicSource source : MusicSource.values()) {
            if (source.name().equals(prefix)) return new TrackKey(source, storageKey.substring(colon + 1));
        }
        return null;
    }

    @Override public String toString() { return storageKey(); }

    @Override public boolean equals(Object other) {
        if (!(other instanceof TrackKey)) return false;
        TrackKey key = (TrackKey) other;
        return source == key.source && id.equals(key.id);
    }

    @Override public int hashCode() {
        return Objects.hash(source, id);
    }
}
