package com.example.nghenhac.data.local;

/** TASK16: per-file MediaStore facts not carried by MusicTrack. folder "" = unknown / imported document. */
public record LibraryFacts(String folder, long addedAt) {
    public static final LibraryFacts NONE = new LibraryFacts("", 0);
}
