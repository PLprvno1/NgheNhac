package com.example.nghenhac.playback.nativeaudio;

import com.example.nghenhac.data.database.ListeningEventEntity;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public final class ListeningTrackerTest {
    private final List<ListeningEventEntity> began = new ArrayList<>(), saved = new ArrayList<>();
    private long elapsed;
    private final ListeningTracker tracker = new ListeningTracker(new ListeningTracker.Store() {
        @Override public void begin(MusicTrack track, ListeningEventEntity event) { began.add(event); }
        @Override public void update(ListeningEventEntity event) { saved.add(event); }
    }, () -> elapsed, () -> 100_000 + elapsed);
    private final MusicTrack track = track(100_000);

    private static MusicTrack track(long duration) {
        var key = new TrackKey(MusicSource.LOCAL, "content://fixture/1");
        return new MusicTrack(key, "Fixture", "", null, null, duration, key.id, MusicTrack.Availability.AVAILABLE);
    }

    @Test public void countsOnlyMonotonicPlayingTimeAcrossPauseAndDiscontinuity() {
        observe(false);
        elapsed = 10_000;
        assertTrue(began.isEmpty());
        observe(true);
        elapsed = 15_000;
        observe(true); // A seek or speed update with playback still active.
        elapsed = 17_000;
        observe(false);
        elapsed = 90_000;
        observe(false); // Buffering or loss of focus.
        assertEquals(7_000, last().listenedMs);
        observe(true);
        elapsed = 93_000;
        tracker.checkpoint();
        assertEquals(10_000, last().listenedMs);
        assertFalse(last().qualified);
        assertEquals(1, began.size());
        tracker.close();
        assertEquals("SERVICE_STOP", last().endReason);
    }

    @Test public void repeatCreatesNewOccurrenceAndEosCompletesWithoutInventingAPlay() {
        var shortTrack = track(8_000);
        tracker.observe(shortTrack, "uuid", true, false, false, false, 2f);
        elapsed = 4_000;
        tracker.observe(shortTrack, "uuid", true, true, true, false, 2f);
        var repeated = last();
        assertEquals("REPEAT", repeated.endReason);
        assertTrue(repeated.completed);
        assertTrue(repeated.qualified);
        assertEquals(4_000, repeated.listenedMs);
        assertNotEquals(began.get(0).id, began.get(1).id);
        elapsed = 4_200;
        tracker.observe(shortTrack, "uuid", false, false, false, true, 2f);
        assertTrue(last().completed);
        assertFalse(last().qualified);
        assertEquals(200, last().listenedMs);
        assertEquals(2, began.size());
    }

    @Test public void automaticNextEndsPreviousAndStartsDifferentEntry() {
        observe(true);
        elapsed = 30_001;
        tracker.observe(track, "next", true, true, false, false, 1f);
        assertEquals("AUTO_NEXT", last().endReason);
        assertTrue(last().qualified);
        assertEquals(2, began.size());
        assertEquals("next", began.get(1).queueId);
    }

    @Test public void repeatedScreenObservationsAndBufferingNeverCreateDuplicateEvents(){
        observe(true);
        for(int i=1;i<=20;i++){elapsed=i*100;observe(true);}
        observe(false);elapsed=20000;observe(false);observe(false);
        assertEquals(1,began.size());assertEquals(2000,last().listenedMs);
        observe(true);elapsed=21000;tracker.checkpoint();
        assertEquals(1,began.size());assertEquals(3000,last().listenedMs);
        tracker.close();assertFalse(last().qualified);
    }

    private void observe(boolean playing) { tracker.observe(track, "uuid", playing, false, false, false, 1f); }
    private ListeningEventEntity last() { return saved.get(saved.size() - 1); }
}
