package com.example.nghenhac.ui.library;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.nghenhac.data.local.LibraryFacts;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** TASK16: device-library grouping and sorting (pure logic). */
public class LibraryGroupsTest {
    private static MusicTrack local(String id, String title, String artist, String album, Long duration) {
        String uri = "content://media/external/audio/media/" + id;
        return new MusicTrack(new TrackKey(MusicSource.LOCAL, uri), title, artist, album, null, duration, uri,
                MusicTrack.Availability.AVAILABLE);
    }

    private final MusicTrack a = local("1", "Bài Ca", "Đen", "Album X", 200_000L);
    private final MusicTrack b = local("2", "anh", "den", "Album X", 100_000L);       // same spelling, other case
    private final MusicTrack c = local("3", "Chill", "Den", "Album X", null);          // "Den" is NOT "Đen"
    private final MusicTrack d = local("4", "Dạo", null, null, 300_000L);              // unknown artist/album
    private final MusicTrack sc = SoundCloudIdentity.track("https://soundcloud.com/scottbuckley/hiraeth-cc-by",
            "Hiraeth (CC-BY)", "Scott Buckley", null, 346_244L);
    private final Map<String, LibraryFacts> facts = Map.of(
            a.sourceUri, new LibraryFacts("Music/Album X", 3_000),
            b.sourceUri, new LibraryFacts("Music/Album X", 1_000),
            c.sourceUri, new LibraryFacts("Download", 2_000));

    private LibraryFacts fact(MusicTrack track) { return facts.getOrDefault(track.sourceUri, LibraryFacts.NONE); }

    @Test public void artistsGroupCaseInsensitivelyButNeverFoldAccentsOrIncludeSoundCloud() {
        var groups = LibraryGroups.groups(LibraryGroups.Kind.ARTIST, List.of(a, b, c, d, sc), this::fact);
        // "den"(b) + "Den"(c) are one artist (case-insensitive); "Đen"(a) is a different artist; unknown last.
        assertEquals(List.of("den", "Đen", ""), groups.stream().map(LibraryGroups.Group::name).collect(Collectors.toList()));
        assertEquals(List.of(b, c), groups.get(0).tracks());
        assertEquals(List.of(a), groups.get(1).tracks());
        assertEquals(List.of(d), groups.get(2).tracks());
    }

    @Test public void albumsSplitBySameNameInDifferentFoldersAndFoldersUseMediaStorePath() {
        var albums = LibraryGroups.groups(LibraryGroups.Kind.ALBUM, List.of(a, b, c, d), this::fact);
        // Album X in Music/Album X (a, b) and Album X in Download (c) are two albums; unknown album last.
        assertEquals(3, albums.size());
        assertEquals(2, albums.stream().filter(g -> g.tracks().contains(a)).findFirst().get().tracks().size());
        assertEquals("", albums.get(albums.size() - 1).name());
        var folders = LibraryGroups.groups(LibraryGroups.Kind.FOLDER, List.of(a, b, c, d, sc), this::fact);
        assertEquals(List.of("Download", "Music/Album X", ""),
                folders.stream().map(LibraryGroups.Group::name).collect(Collectors.toList()));
        assertEquals(300_000L, folders.get(1).durationMs());
        assertTrue(folders.stream().noneMatch(g -> g.tracks().contains(sc)));
    }

    @Test public void sortingAscDescKeepsMissingValuesLastAndNeverDropsTracks() {
        List<MusicTrack> rows = new ArrayList<>(List.of(a, b, c, d));
        rows.sort(LibraryGroups.comparator(LibraryGroups.SortKey.DURATION, false, this::fact));
        assertEquals(List.of(b, a, d, c), rows);
        rows.sort(LibraryGroups.comparator(LibraryGroups.SortKey.DURATION, true, this::fact));
        assertEquals(List.of(d, a, b, c), rows); // unknown duration stays last
        rows.sort(LibraryGroups.comparator(LibraryGroups.SortKey.ADDED, true, this::fact));
        assertEquals(List.of(a, c, b, d), rows); // newest first, unknown date last
        rows.sort(LibraryGroups.comparator(LibraryGroups.SortKey.TITLE, false, this::fact));
        assertEquals(List.of(b, a, c, d), rows); // "anh" < "bai ca" < "chill" < "dao" (Vietnamese-normalised)
        rows.sort(LibraryGroups.comparator(LibraryGroups.SortKey.ALBUM, true, this::fact));
        assertEquals(d, rows.get(3)); // no album → last even when descending
        assertEquals(4, rows.size());
    }
}
