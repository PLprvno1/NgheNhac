package com.example.nghenhac.domain.model;

import com.example.nghenhac.data.youtube.YouTubeOptions;

public final class SearchRequest {
    public final MusicSource source;
    public final String query, pageToken;
    public final boolean fixture;
    public final YouTubeOptions options;

    public SearchRequest(MusicSource source, String query, String pageToken, boolean fixture, YouTubeOptions options) {
        this.source = source;
        this.query = query;
        this.pageToken = pageToken;
        this.fixture = fixture;
        this.options = options;
    }
}
