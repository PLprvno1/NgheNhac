package com.example.nghenhac.playback.nativeaudio;

import org.junit.Test;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.Assert.*;

public final class SleepTimerTest {
    @Test public void usesMonotonicTimeAndReplacesPreviousDeadline() {
        var clock = new AtomicLong(1000);
        var timer = new SleepTimer(clock::get);
        timer.start(90 * 60_000);
        clock.addAndGet(90 * 60_000 - 23);
        assertEquals(23, timer.remaining());
        timer.start(60_000);
        assertEquals(60_000, timer.remaining());
        clock.addAndGet(60_001);
        assertTrue(timer.expired());
        timer.clear();
        assertFalse(timer.expired());
    }

    @Test public void endOfItemIsAnOccurrenceNotADeadline() {
        var clock = new AtomicLong(1000);
        var timer = new SleepTimer(clock::get);
        timer.start(60_000);
        timer.endOf("queue-entry-2");
        clock.addAndGet(90_000);
        assertFalse(timer.expired());
        assertEquals("queue-entry-2", timer.item());
        timer.clear();
        assertNull(timer.item());
    }
}
