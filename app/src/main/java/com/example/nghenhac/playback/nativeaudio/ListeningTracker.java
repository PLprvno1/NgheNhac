package com.example.nghenhac.playback.nativeaudio;

import com.example.nghenhac.data.database.ListeningEventEntity;
import com.example.nghenhac.domain.model.MusicTrack;

import java.util.UUID;
import java.util.function.LongSupplier;

final class ListeningTracker {
    interface Store {
        void begin(MusicTrack track, ListeningEventEntity event);
        void update(ListeningEventEntity event);
    }

    private final Store store;
    private final LongSupplier elapsed, wall;
    private ListeningEventEntity current;
    private long since = -1;
    private double coveredMs;
    private float speed = 1f;

    ListeningTracker(Store store, LongSupplier elapsed, LongSupplier wall) {
        this.store = store;
        this.elapsed = elapsed;
        this.wall = wall;
    }

    void observe(MusicTrack track, String queueId, boolean playing, boolean completedTransition, boolean repeat,
                 boolean ended, float playbackSpeed) {
        long now = elapsed.getAsLong();
        if (current != null && (repeat || !current.queueId.equals(queueId))) {
            finish(now, completedTransition, repeat ? "REPEAT" : completedTransition ? "AUTO_NEXT" : "CHANGED");
        }
        if (current != null && ended) {
            finish(now, true, "ENDED");
            return;
        }
        if (current != null && track != null && track.durationMs != null) current.durationMs = track.durationMs;
        if (current != null && since != -1 && (!playing || speed != playbackSpeed)) {
            accumulate(now);
            if (!playing) {
                since = -1;
                store.update(snapshot(null, false));
            }
        }
        speed = playbackSpeed;
        if (!playing || track == null || queueId == null) return;
        if (current == null) {
            current = new ListeningEventEntity();
            coveredMs = 0;
            current.id = UUID.randomUUID().toString();
            current.trackKey = track.key.storageKey();
            current.queueId = queueId;
            current.startedAt = wall.getAsLong();
            current.durationMs = track.durationMs;
            store.begin(track, snapshot(null, false));
        }
        if (since == -1) since = now;
    }

    void checkpoint() {
        if (current == null || since == -1) return;
        accumulate(elapsed.getAsLong());
        store.update(snapshot(null, false));
    }

    void close() { if (current != null) finish(elapsed.getAsLong(), false, "SERVICE_STOP"); }

    private void finish(long now, boolean completed, String reason) {
        accumulate(now);
        store.update(snapshot(reason, completed));
        current = null;
        since = -1;
    }

    private void accumulate(long now) {
        if (since == -1) return;
        long delta = Math.max(0, now - since);
        current.listenedMs += delta;
        coveredMs += delta * (double) speed;
        since = now;
    }

    private ListeningEventEntity snapshot(String reason, boolean completed) {
        var entry = new ListeningEventEntity();
        entry.id = current.id;
        entry.trackKey = current.trackKey;
        entry.queueId = current.queueId;
        entry.startedAt = current.startedAt;
        entry.checkpointAt = Math.max(entry.startedAt, wall.getAsLong());
        entry.endedAt = reason == null ? null : entry.checkpointAt;
        entry.durationMs = current.durationMs;
        entry.listenedMs = current.listenedMs;
        entry.completed = completed;
        entry.qualified = entry.listenedMs >= 30_000 || (completed && entry.durationMs != null
                && entry.durationMs < 30_000 && coveredMs >= Math.max(1, entry.durationMs - 750));
        entry.endReason = reason;
        return entry;
    }
}
