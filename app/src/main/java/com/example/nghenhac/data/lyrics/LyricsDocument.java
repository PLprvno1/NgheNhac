package com.example.nghenhac.data.lyrics;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class LyricsDocument {
    public enum Format { LRC, TXT }
    public enum Source { FILE, PASTE }

    public static final class Line {
        public final Long timestampMs;
        public final String text;

        Line(Long timestampMs, String text) {
            this.timestampMs = timestampMs;
            this.text = text;
        }
    }

    public final Format format;
    public final Source source;
    public final List<Line> lines;
    public final Map<String, String> metadata;
    public final int fileOffsetMs, userOffsetMs;
    final String content;
    final long updatedAt;

    LyricsDocument(Format format, Source source, List<Line> lines, Map<String, String> metadata,
                   int fileOffsetMs, int userOffsetMs, String content, long updatedAt) {
        this.format = format;
        this.source = source;
        this.lines = Collections.unmodifiableList(lines);
        this.metadata = Collections.unmodifiableMap(metadata);
        this.fileOffsetMs = fileOffsetMs;
        this.userOffsetMs = userOffsetMs;
        this.content = content;
        this.updatedAt = updatedAt;
    }

    public boolean synced() { return format == Format.LRC; }

    public long playbackTime(int index) {
        return lines.get(index).timestampMs - fileOffsetMs + userOffsetMs;
    }

    public int activeLine(long positionMs) {
        if (!synced()) return -1;
        int low = 0, high = lines.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (playbackTime(middle) <= positionMs) low = middle + 1;
            else high = middle;
        }
        return low - 1;
    }

    LyricsDocument withOffset(int offset, long updatedAt) {
        return new LyricsDocument(format, source, lines, metadata, fileOffsetMs, offset, content, updatedAt);
    }
}
