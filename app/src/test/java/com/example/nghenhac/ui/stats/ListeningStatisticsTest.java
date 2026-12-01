package com.example.nghenhac.ui.stats;

import com.example.nghenhac.data.database.LibraryRows.StatsRow;
import org.junit.Test;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import static org.junit.Assert.*;

public final class ListeningStatisticsTest {
    private final TimeZone zone = TimeZone.getTimeZone("America/New_York");

    @Test public void sevenDayBoundariesHonorDstAndKeepEventOnItsStartDay() {
        long now = at(2026, 3, 11, 17, 0);
        var week = new ListeningStatistics.Range(ListeningStatistics.Period.WEEK, now, zone);
        assertEquals(at(2026, 3, 5, 0, 0), week.from);
        assertEquals(at(2026, 3, 12, 0, 0), week.until);
        assertEquals(23 * 3_600_000L, week.days[4] - week.days[3]);
        var stats = new ListeningStatistics(week, List.of(
                row(week.from - 1, "LOCAL:before", "", 900_000, 7),
                row(week.from, "LOCAL:first", "Đen", 240_000, 1),
                row(at(2026, 3, 10, 23, 58), "LOCAL:cross", "Đen", 360_000, 1),
                row(week.until, "LOCAL:after", "", 900_000, 7)), ListeningStatistics.RankBy.PLAYS);
        assertEquals(600_000, stats.overall.time);
        assertEquals(360_000, stats.daily[5].time);
        assertEquals(0, stats.daily[6].time);
        assertEquals(2, stats.daysActive);
    }

    @Test public void periodCountsQualifiedAndGroupsArtistsWithoutFoldingAccents() {
        long now = at(2026, 3, 11, 11, 0);
        var month = new ListeningStatistics.Range(ListeningStatistics.Period.MONTH, now, zone);
        var all = new ListeningStatistics.Range(ListeningStatistics.Period.ALL, now, zone);
        var fixtures = List.of(row(now, "LOCAL:a", " Đen  Vâu ", 28_000, 1),
                row(now, "LOCAL:a", "Đen Vâu", 37_000, 1),
                row(now, "LOCAL:b", "đEN VÂU", 40_000, 1),
                row(now, "LOCAL:c", "Den Vau", 15_000, 0),
                row(now, "LOCAL:d", null, 42_000, 1),
                row(now, "YOUTUBE:foreign", null, 150_000, 1),
                row(month.from - 1, "LOCAL:e", " Den Vau ", 30_000, 1));
        var current = new ListeningStatistics(month, fixtures, ListeningStatistics.RankBy.PLAYS);
        assertEquals(4, current.overall.plays);
        assertEquals(3, current.trackCount);
        assertEquals(1, current.artistCount);
        assertEquals(1, current.artists.size());
        assertEquals("LOCAL:a", current.tracks.get(0).id);
        var lifetime = new ListeningStatistics(all, fixtures, ListeningStatistics.RankBy.TIME);
        assertEquals(5, lifetime.overall.plays);
        assertEquals(192_000, lifetime.overall.time);
        assertEquals(2, lifetime.artistCount);
        assertEquals(30, lifetime.days.length);
    }

    @Test public void wrappedCurrentYearStartsAtLocalJanOneAndStopsAtNow(){
        long now=at(2026,11,29,21,30);
        var year=new ListeningStatistics.Range(ListeningStatistics.Period.YEAR,now,zone);
        assertEquals(at(2026,1,1,0,0),year.from);assertEquals(now+1,year.until);
        var stats=new ListeningStatistics(year,List.of(
                row(year.from-1,"LOCAL:before","",5000,1),
                row(year.from,"LOCAL:a",null,17000,0),
                row(now,"LOCAL:b",null,31000,1),
                row(now+1,"LOCAL:future","Artist",5000,1)),ListeningStatistics.RankBy.PLAYS);
        assertEquals(48000,stats.overall.time);assertEquals(1,stats.overall.plays);
        assertEquals(0,stats.artists.size());assertEquals(2,stats.daysActive);
        assertEquals(1,stats.tracks.size());
    }

    private long at(int year, int month, int day, int hour, int minute) {
        Calendar date = Calendar.getInstance(zone);
        date.clear();
        date.set(year, month - 1, day, hour, minute);
        return date.getTimeInMillis();
    }

    private static StatsRow row(long time, String track, String artist, long listened, long plays) {
        var row = new StatsRow();
        row.startedAt = time;
        row.trackKey = track;
        row.title = track;
        row.artist = artist;
        row.listenedMs = listened;
        row.plays = plays;
        return row;
    }
}
