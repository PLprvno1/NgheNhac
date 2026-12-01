package com.example.nghenhac.playback.nativeaudio;

import java.util.function.LongSupplier;

final class SleepTimer {
    private final LongSupplier clock;
    private long deadline;
    private String item;

    SleepTimer(LongSupplier clock) { this.clock = clock; }

    void start(long durationMs) { deadline = clock.getAsLong() + durationMs; item = null; }
    void endOf(String mediaId) { item = mediaId; deadline = 0; }
    void clear() { deadline = 0; item = null; }
    boolean timed() { return deadline != 0; }
    boolean expired() { return timed() && remaining() == 0; }
    long remaining() { return Math.max(0, deadline - clock.getAsLong()); }
    String item() { return item; }
}
