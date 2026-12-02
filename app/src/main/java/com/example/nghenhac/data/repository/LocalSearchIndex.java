package com.example.nghenhac.data.repository;

import android.os.CancellationSignal;

import com.example.nghenhac.domain.model.MusicTrack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class LocalSearchIndex {
    private record Entry(MusicTrack track, String title, String artist, String album) {
        int match(String query, String[] words) {
            if (query.isEmpty() || title.equals(query)) return 0;
            if (title.startsWith(query)) return 1;
            if (title.contains(query)) return 2;
            if (artist.contains(query) || album.contains(query)) return 3;
            for (String word : words) {
                if (!title.contains(word) && !artist.contains(word) && !album.contains(word)) return -1;
            }
            return 4;
        }
    }

    private record Match(Entry entry, int rank) {}
    private final List<Entry> entries;

    LocalSearchIndex(List<MusicTrack> tracks) {
        entries = new ArrayList<>(tracks.size());
        for (MusicTrack track : tracks) {
            entries.add(new Entry(track, SearchText.local(track.title), SearchText.local(track.artistOrChannel),
                    SearchText.local(track.album)));
        }
    }

    int size() { return entries.size(); }

    List<MusicTrack> find(String text, CancellationSignal signal) {
        String query = SearchText.local(text);
        String[] words = query.split(" ");
        List<Match> matches = new ArrayList<>();
        for (Entry entry : entries) {
            signal.throwIfCanceled();
            int rank = entry.match(query, words);
            if (rank >= 0) matches.add(new Match(entry, rank));
        }
        matches.sort(Comparator.comparingInt(Match::rank).thenComparing(match -> match.entry.title));
        List<MusicTrack> results = new ArrayList<>(matches.size());
        for (Match match : matches) results.add(match.entry.track);
        return results;
    }
}
