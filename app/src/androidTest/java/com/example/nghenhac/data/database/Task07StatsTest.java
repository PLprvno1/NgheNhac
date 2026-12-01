package com.example.nghenhac.data.database;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.ui.stats.ListeningStatistics;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.TimeZone;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class Task07StatsTest {
    @Test public void checkpointsQualifiedPlaysLegacyAndClearUseTheRealRoomQuery() {
        var database = Room.inMemoryDatabaseBuilder(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), MusicDatabase.class).build();
        try {
            var dao = database.library();
            var track = track("LOCAL:test");
            track.artist = "  Nghệ sĩ\u00a0Test  ";
            dao.recordPlayback(track("LOCAL:legacy"), 1700);
            dao.startListeningEvent(track, event("first", 1000));
            dao.updateListeningEvent("first", 31_000, null, 30_000, 60_000L, false, true, null);
            dao.startListeningEvent(track, event("repeat", 2000));
            dao.updateListeningEvent("repeat", 17_000, 17_000L, 15_000, 17_000L, true, true, "COMPLETED");
            dao.startListeningEvent(track, event("quick-skip", 3000));
            dao.updateListeningEvent("quick-skip", 8_000, 8_000L, 5_000, 60_000L, false, false, "SKIPPED");
            dao.startListeningEvent(track, event("zero", 4000));
            dao.startListeningEvent(track("OTHER:external"), event("external", 2000));
            dao.updateListeningEvent("external", 44_000, 44_000L, 40_000, 60_000L, false, true, "SKIPPED");

            var rows = dao.statsRows(1000, 4000);
            assertEquals(3, rows.size());
            assertEquals(50_000, rows.stream().mapToLong(row -> row.listenedMs).sum());
            assertEquals(2, rows.stream().mapToLong(row -> row.plays).sum());
            assertEquals(0, dao.statsRows(1001, 1500).size());
            var range = new ListeningStatistics.Range(ListeningStatistics.Period.ALL, 5000, TimeZone.getTimeZone("UTC"));
            var display = new ListeningStatistics(range, rows, ListeningStatistics.RankBy.PLAYS);
            assertEquals(50_000, display.overall.time);
            assertEquals("Nghệ sĩ Test", display.artists.get(0).name);

            dao.closeInterruptedEvents();
            try (var c = database.getOpenHelper().getReadableDatabase().query(
                    "SELECT endedAt, endReason FROM listening_events WHERE id='first'")) {
                assertTrue(c.moveToFirst());
                assertEquals(31_000L, c.getLong(0));
                assertEquals("INTERRUPTED", c.getString(1));
            }
            assertEquals(3, dao.statsRows(1000, 5000).size());
            dao.clearHistory();
            assertTrue(dao.statsRows(1000, 5000).isEmpty());
            try (var c = database.getOpenHelper().getReadableDatabase().query("SELECT COUNT(*) FROM local_tracks")) {
                assertTrue(c.moveToFirst());
                assertEquals(3, c.getInt(0));
            }
        } finally {
            database.close();
        }
    }

    private static LocalTrackEntity track(String key) {
        var track = new LocalTrackEntity();
        track.trackKey = key;
        track.title = key;
        track.uri = "content://task07/" + key;
        return track;
    }

    private static ListeningEventEntity event(String id, long start) {
        var event = new ListeningEventEntity();
        event.id = id;
        event.queueId = id;
        event.trackKey = id.equals("external") ? "OTHER:external" : "LOCAL:test";
        event.startedAt = start;
        event.checkpointAt = start;
        return event;
    }
}
