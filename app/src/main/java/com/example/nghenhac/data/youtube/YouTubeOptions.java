package com.example.nghenhac.data.youtube;

public final class YouTubeOptions {
    private final Kind kind;
    private final Order order;
    private final Length length;

    public YouTubeOptions(Kind kind, Order order, Length length) {
        this.kind = kind;
        this.order = order;
        this.length = length;
    }

    public Kind kind() { return kind; }
    public Order order() { return order; }
    public Length length() { return length; }

    @Override public boolean equals(Object other) {
        if (!(other instanceof YouTubeOptions)) return false;
        YouTubeOptions value = (YouTubeOptions) other;
        return kind == value.kind && order == value.order && length == value.length;
    }

    @Override public int hashCode() { return java.util.Objects.hash(kind, order, length); }

    public enum Kind {
        VIDEO("video"), CHANNEL("channel"), PLAYLIST("playlist");
        final String parameter;
        Kind(String parameter) { this.parameter = parameter; }
    }

    public enum Order {
        RELEVANCE("relevance"), DATE("date"), VIEWS("viewCount");
        final String parameter;
        Order(String parameter) { this.parameter = parameter; }
    }

    public enum Length {
        ANY("any"), SHORT("short"), MEDIUM("medium"), LONG("long");
        final String parameter;
        Length(String parameter) { this.parameter = parameter; }
    }

    public static final YouTubeOptions DEFAULT = new YouTubeOptions(Kind.VIDEO, Order.RELEVANCE, Length.ANY);
}
