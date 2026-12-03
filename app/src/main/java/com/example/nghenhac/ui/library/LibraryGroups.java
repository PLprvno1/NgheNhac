package com.example.nghenhac.ui.library;

import com.example.nghenhac.data.local.LibraryFacts;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * TASK16: device-library grouping (Artist / Album / Folder) and sorting. Pure logic: only LOCAL tracks are grouped,
 * tracks are never merged (each keeps its own TrackKey) and SoundCloud metadata can never enter a device group.
 */
public final class LibraryGroups {
    public enum Kind { ARTIST, ALBUM, FOLDER }
    public enum SortKey { TITLE, ARTIST, ALBUM, DURATION, ADDED }


    /** key is stable for the group (used in navigation); name is what the user sees ("" = unknown). */
    public record Group(Kind kind, String key, String name, List<MusicTrack> tracks, long durationMs) {}

    private static final java.util.regex.Pattern SPACES = java.util.regex.Pattern.compile("\\s+"); // TASK 18B: compiled once
    private LibraryGroups() {}

    public static String key(Kind kind, MusicTrack track, LibraryFacts facts) {
        return switch (kind) {
            // Same spelling (case-insensitive, trimmed) = same artist; accents are NOT folded ("Đen" != "Den").
            case ARTIST -> identity(track.artistOrChannel);
            // Album = album name inside one folder: same-name albums elsewhere stay apart, compilations stay together.
            case ALBUM -> identity(track.album) + "\u0000" + (facts == null ? "" : facts.folder());
            case FOLDER -> facts == null ? "" : facts.folder();
        };
    }

    static String identity(String value) {
        return value == null ? "" : SPACES.matcher(value.trim()).replaceAll(" ").toLowerCase(Locale.ROOT);
    }

    public static List<Group> groups(Kind kind, List<MusicTrack> tracks, Function<MusicTrack, LibraryFacts> facts) {
        var map = new LinkedHashMap<String, List<MusicTrack>>();
        var names = new LinkedHashMap<String, String>();
        for (MusicTrack track : tracks) {
            if (track.key.source != MusicSource.LOCAL) continue;
            LibraryFacts fact = facts.apply(track);
            String key = key(kind, track, fact);
            map.computeIfAbsent(key, k -> new ArrayList<>()).add(track);
            names.putIfAbsent(key, switch (kind) {
                case ARTIST -> clean(track.artistOrChannel);
                case ALBUM -> clean(track.album);
                case FOLDER -> fact == null ? "" : fact.folder();
            });
        }
        var out = new ArrayList<Group>();
        for (Map.Entry<String, List<MusicTrack>> entry : map.entrySet()) {
            long total = 0;
            for (MusicTrack track : entry.getValue()) total += track.durationMs == null ? 0 : track.durationMs;
            out.add(new Group(kind, entry.getKey(), names.get(entry.getKey()), List.copyOf(entry.getValue()), total));
        }
        // Named groups alphabetically (Vietnamese-aware), the unknown group last.
        var normalized = LibraryText.memo();
        out.sort(Comparator.comparing((Group g) -> g.name().isEmpty())
                .thenComparing(g -> normalized.apply(g.name())).thenComparing(Group::key));
        return out;
    }

    private static String clean(String value) { return value == null ? "" : SPACES.matcher(value.trim()).replaceAll(" "); }

    public static Comparator<MusicTrack> comparator(SortKey key, boolean descending, Function<MusicTrack, LibraryFacts> facts) {
        // TASK 18B: a comparator serves one sort on one thread; memoise normalisation (n instead of n·log n calls).
        var normalized = LibraryText.memo();
        Comparator<MusicTrack> title = Comparator.comparing(track -> normalized.apply(track.title));
        Comparator<MusicTrack> primary = switch (key) {
            case TITLE -> descending ? title.reversed() : title;
            case ARTIST -> text(track -> track.artistOrChannel, descending, normalized);
            case ALBUM -> text(track -> track.album, descending, normalized);
            case DURATION -> Comparator.comparing(track -> track.durationMs, Comparator.nullsLast(order(descending)));
            case ADDED -> Comparator.comparing(track -> {
                LibraryFacts fact = facts.apply(track);
                return fact == null || fact.addedAt() <= 0 ? null : fact.addedAt();
            }, Comparator.nullsLast(order(descending)));
        };
        // Deterministic tie-break that never merges: title, then the unique TrackKey.
        return primary.thenComparing(title).thenComparing(track -> track.key.storageKey());
    }

    private static <T extends Comparable<? super T>> Comparator<T> order(boolean descending) {
        return descending ? Comparator.reverseOrder() : Comparator.naturalOrder();
    }

    /** Missing values sort last in both directions (blank artist/album/duration/date never floats to the top). */
    private static Comparator<MusicTrack> text(Function<MusicTrack, String> field, boolean descending,
                                               Function<String, String> normalized) {
        return Comparator.comparing(track -> {
            String value = normalized.apply(field.apply(track));
            return value.isEmpty() ? null : value;
        }, Comparator.nullsLast(order(descending)));
    }
}
