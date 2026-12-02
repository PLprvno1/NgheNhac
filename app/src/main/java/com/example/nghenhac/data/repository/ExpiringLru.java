package com.example.nghenhac.data.repository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Small process-memory cache. Callers own request coalescing and the data retention policy. */
public final class ExpiringLru<K, V> {
    private record Entry<V>(V value, long expiresAt) {}

    private final int capacity;
    private final LongSupplier clock;
    private final Map<K, Entry<V>> entries = new LinkedHashMap<>(16, .75f, true);

    public ExpiringLru(int capacity, LongSupplier clock) {
        if (capacity < 1) throw new IllegalArgumentException("capacity");
        this.capacity = capacity;
        this.clock = clock;
    }

    public synchronized V get(K key) {
        Entry<V> entry = entries.get(key);
        if (entry == null) return null;
        if (entry.expiresAt <= clock.getAsLong()) {
            entries.remove(key);
            return null;
        }
        return entry.value;
    }

    public synchronized void put(K key, V value, long ttlMs) {
        long now = clock.getAsLong();
        entries.values().removeIf(entry -> entry.expiresAt <= now);
        entries.put(key, new Entry<>(value, now + ttlMs));
        if (entries.size() > capacity) entries.remove(entries.keySet().iterator().next());
    }
}
