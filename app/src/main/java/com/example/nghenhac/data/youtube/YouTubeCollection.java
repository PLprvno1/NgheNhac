package com.example.nghenhac.data.youtube;

import java.util.List;

public final class YouTubeCollection {
    private final YouTubeOptions.Kind kind;
    private final String id;
    private final String title;
    private final String channel;
    private final String artwork;
    private final String description;
    private final String uploadsId;
    private final Integer videoCount;

    public YouTubeCollection(YouTubeOptions.Kind kind, String id, String title, String channel, String artwork, String description, String uploadsId, Integer videoCount) {
        this.kind = kind;
        this.id = id;
        this.title = title;
        this.channel = channel;
        this.artwork = artwork;
        this.description = description;
        this.uploadsId = uploadsId;
        this.videoCount = videoCount;
    }

    public YouTubeOptions.Kind kind() { return kind; }
    public String id() { return id; }
    public String title() { return title; }
    public String channel() { return channel; }
    public String artwork() { return artwork; }
    public String description() { return description; }
    public String uploadsId() { return uploadsId; }
    public Integer videoCount() { return videoCount; }

    public static final class Page {
        private final List<YouTubeCollection> items;
        private final String nextToken;

        public Page(List<YouTubeCollection> items, String nextToken) {
            this.items = items;
            this.nextToken = nextToken;
        }

        public List<YouTubeCollection> items() { return items; }
        public String nextToken() { return nextToken; }
    }

    public String url() {
        return kind == YouTubeOptions.Kind.CHANNEL ? "https://www.youtube.com/channel/" + id
                : "https://www.youtube.com/playlist?list=" + id;
    }
}
