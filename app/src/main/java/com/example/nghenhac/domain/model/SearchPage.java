package com.example.nghenhac.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SearchPage {
    public final List<MusicTrack> tracks;
    public final String nextToken;
    public final boolean partialMetadata;

    public SearchPage(List<MusicTrack> tracks, String nextToken, boolean partialMetadata) {
        this.tracks = Collections.unmodifiableList(new ArrayList<>(tracks));
        this.nextToken = nextToken;
        this.partialMetadata = partialMetadata;
    }
}
