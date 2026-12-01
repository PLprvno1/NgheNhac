package com.example.nghenhac.data.lyrics;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

public final class LyricsParser {
    public static final int MAX_BYTES = 256 * 1024;
    public static final int MAX_OFFSET = 60_000;
    private static final int MAX_LINES = 6000;
    private static final Pattern TAG = Pattern.compile("\\[([^\\[\\]\\r\\n]++)\\]");
    private static final Pattern TIME = Pattern.compile("([0-9]{1,5}):([0-5][0-9])(?:\\.([0-9]{2,3}))?");

    private LyricsParser() {}

    public static String read(InputStream input) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] block = new byte[4096];
        int count;
        while ((count = input.read(block)) != -1) {
            if (buffer.size() + count > MAX_BYTES) throw new IOException("Lyrics size");
            buffer.write(block, 0, count);
        }
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(buffer.toByteArray())).toString();
    }

    public static LyricsDocument parse(String content, LyricsDocument.Format format, LyricsDocument.Source source,
                                       int userOffsetMs, long updatedAt) throws IOException {
        if (content.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES || content.indexOf('\0') >= 0) {
            throw new IOException("Lyrics size or encoding");
        }
        String input = content.startsWith("\uFEFF") ? content.substring(1) : content;
        String[] rows = input.split("\\r\\n|\\n|\\r", -1);
        ArrayList<LyricsDocument.Line> lines = new ArrayList<>();
        TreeMap<Long, String> timestamps = new TreeMap<>();
        Map<String, String> metadata = new HashMap<>();
        int offset = 0;
        boolean hasText = false;
        for (String row : rows) {
            if (format == LyricsDocument.Format.TXT) {
                lines.add(new LyricsDocument.Line(null, row));
                hasText |= !row.trim().isEmpty();
            } else {
                var tags = TAG.matcher(row);
                int end = 0;
                ArrayList<Long> times = new ArrayList<>();
                while (tags.find() && row.substring(end, tags.start()).trim().isEmpty()) {
                    String tag = tags.group(1);
                    end = tags.end();
                    var time = TIME.matcher(tag);
                    if (time.matches()) {
                        String fraction = time.group(3);
                        long ms = fraction == null ? 0 : Integer.parseInt(fraction) * (fraction.length() == 2 ? 10 : 1);
                        times.add(Long.parseLong(time.group(1)) * 60_000 + Integer.parseInt(time.group(2)) * 1000L + ms);
                        continue;
                    }
                    int separator = tag.indexOf(':');
                    if (separator <= 0) continue;
                    String key = tag.substring(0, separator).toLowerCase(java.util.Locale.ROOT);
                    String value = tag.substring(separator + 1).trim();
                    switch (key) {
                        case "ti": case "ar": case "al": case "au": case "by":
                            metadata.put(key, value);
                            break;
                        case "offset":
                            try { offset = Integer.parseInt(value); }
                            catch (NumberFormatException ignored) { /* Keep the last valid offset. */ }
                            break;
                        default:
                            break;
                    }
                }
                String text = row.substring(end).trim();
                for (Long time : times) timestamps.put(time, text);
            }
            if (lines.size() + timestamps.size() > MAX_LINES) throw new IOException("Too many lyric lines");
        }
        if (format == LyricsDocument.Format.LRC) {
            for (var entry : timestamps.entrySet()) {
                lines.add(new LyricsDocument.Line(entry.getKey(), entry.getValue()));
                hasText |= !entry.getValue().isEmpty();
            }
        }
        if (!hasText) throw new IOException("No readable lyrics");
        return new LyricsDocument(format, source, lines, metadata, offset, userOffsetMs, content, updatedAt);
    }
}
