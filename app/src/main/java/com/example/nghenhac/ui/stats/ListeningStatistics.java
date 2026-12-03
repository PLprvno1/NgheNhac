package com.example.nghenhac.ui.stats;

import com.example.nghenhac.data.database.LibraryRows.StatsRow;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Pattern;

public final class ListeningStatistics {
    public enum Period { WEEK, MONTH, ALL, YEAR }
    public enum RankBy { PLAYS, TIME }
    private static final Pattern SPACES = Pattern.compile("[\\p{Z}\\s]+");

    public static final class Range {
        final long[] days;
        final TimeZone zone;
        public final long from, until;

        public Range(Period period, long now, TimeZone zone) {
            this.zone = zone;
            Calendar today = Calendar.getInstance(zone);
            today.setTimeInMillis(now);
            int length = period == Period.WEEK ? 7 : period == Period.YEAR ? today.get(Calendar.DAY_OF_YEAR) : 30;
            Calendar date = Calendar.getInstance(zone);
            date.setTimeInMillis(now);
            midnight(date);
            date.add(Calendar.DATE, -length + 1);
            midnight(date);
            days = new long[length];
            for (int i = 0; i < length; i++) {
                days[i] = date.getTimeInMillis();
                date.add(Calendar.DATE, 1);
                midnight(date);
            }
            from = period == Period.ALL ? Long.MIN_VALUE : days[0];
            until = period == Period.YEAR ? now + 1 : date.getTimeInMillis();
        }
    }

    public static final class Count {
        public long time, plays;
        void add(long time, long plays) { this.time += time; this.plays += plays; }
    }

    public static final class Rank {
        public final String id, name, artist, artwork, uri;
        public final Count count = new Count();

        Rank(String id, String name, String artist, String artwork, String uri) {
            this.id = id;
            this.name = name;
            this.artist = artist;
            this.artwork = artwork;
            this.uri = uri;
        }
    }

    public final Count overall = new Count();
    public final int trackCount, artistCount, daysActive;
    public final long[] days;
    public final Count[] daily;
    public final List<Rank> tracks, artists;

    public ListeningStatistics(Range range, List<StatsRow> rows, RankBy rankBy) {
        days = range.days;
        daily = new Count[days.length];
        for (int i = 0; i < daily.length; i++) daily[i] = new Count();
        var dayIndices = new HashMap<Long, Integer>();
        for (int i = 0; i < days.length; i++) dayIndices.put(days[i], i);
        var seenDays = new HashSet<Long>();
        var byTrack = new HashMap<String, Rank>();
        var byArtist = new HashMap<String, Rank>();
        Calendar day = Calendar.getInstance(range.zone);
        for (var row : rows) {
            if (row.startedAt < range.from || row.startedAt >= range.until || row.listenedMs <= 0
                    || !com.example.nghenhac.ui.personal.RecommendationEngine.supported(row.trackKey)) continue;
            day.setTimeInMillis(row.startedAt);
            midnight(day);
            long date = day.getTimeInMillis();
            seenDays.add(date);
            Integer index = dayIndices.get(date);
            if (index != null) daily[index].add(row.listenedMs, row.plays);
            overall.add(row.listenedMs, row.plays);
            byTrack.computeIfAbsent(row.trackKey, key -> new Rank(key, row.title, row.artist, row.artwork, row.uri))
                    .count.add(row.listenedMs, row.plays);
            String artist = row.artist == null ? "" : SPACES.matcher(row.artist).replaceAll(" ").trim();
            if (!artist.isEmpty()) {
                String key = artist.toLowerCase(Locale.ROOT);
                byArtist.computeIfAbsent(key, id -> new Rank(id, artist, null, null, null))
                        .count.add(row.listenedMs, row.plays);
            }
        }
        daysActive = seenDays.size();
        trackCount = (int) byTrack.values().stream().filter(rank -> rank.count.plays > 0).count();
        artistCount = (int) byArtist.values().stream().filter(rank -> rank.count.plays > 0).count();
        tracks = top(byTrack, rankBy);
        artists = top(byArtist, rankBy);
    }

    private static List<Rank> top(HashMap<String, Rank> source, RankBy mode) {
        List<Rank> ranks = new ArrayList<>();
        for (Rank rank : source.values()) if (mode == RankBy.TIME || rank.count.plays > 0) ranks.add(rank);
        Comparator<Rank> plays = Comparator.comparingLong(rank -> rank.count.plays);
        Comparator<Rank> time = Comparator.comparingLong(rank -> rank.count.time);
        Comparator<Rank> order = mode == RankBy.TIME ? time.reversed().thenComparing(plays.reversed())
                : plays.reversed().thenComparing(time.reversed());
        ranks.sort(order.thenComparing(rank -> rank.id));
        return ranks.subList(0, Math.min(5, ranks.size()));
    }

    private static void midnight(Calendar date) {
        date.set(Calendar.HOUR_OF_DAY, 0);
        date.set(Calendar.MINUTE, 0);
        date.set(Calendar.SECOND, 0);
        date.set(Calendar.MILLISECOND, 0);
    }
}
