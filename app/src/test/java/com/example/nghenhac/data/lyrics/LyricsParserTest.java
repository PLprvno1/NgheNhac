package com.example.nghenhac.data.lyrics;

import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.TrackKey;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.*;

public final class LyricsParserTest {
    private LyricsDocument parse(String text, int offset) throws IOException {
        return LyricsParser.parse(text, LyricsDocument.Format.LRC, LyricsDocument.Source.FILE, offset, 1);
    }

    @Test public void parsesBomVietnameseMetadataAndDifferentTimePrecisions() throws IOException {
        String text = "\uFEFF[ti:Tên bài]\r\n[ar:Ca sĩ]\r\n[al:Album]\n[au:Tác giả]\n[by:Người chép]\n"
                + "[99:89]Bỏ qua\n[u:x]\n[00:11.105]Tiếng Việt\n[00:05.50][00:01]Hai mốc\n"
                + "[00:05.500]Dòng cuối cùng thắng\n[00:16]\n\n";
        var file = new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
        var result = parse(LyricsParser.read(file), 0);
        assertEquals("Tên bài", result.metadata.get("ti"));
        assertEquals("Ca sĩ", result.metadata.get("ar"));
        assertEquals("Album", result.metadata.get("al"));
        assertEquals("Tác giả", result.metadata.get("au"));
        assertEquals("Người chép", result.metadata.get("by"));
        assertEquals(4, result.lines.size());
        assertEquals(1_000L, result.playbackTime(0));
        assertEquals("Hai mốc", result.lines.get(0).text);
        assertEquals(5_500L, result.playbackTime(1));
        assertEquals("Dòng cuối cùng thắng", result.lines.get(1).text);
        assertEquals(11_105L, result.playbackTime(2));
        assertEquals("Tiếng Việt", result.lines.get(2).text);
        assertEquals("", result.lines.get(3).text);
    }

    @Test public void usesLastHitForForwardAndBackwardSeekAndCombinesOffsets() throws IOException {
        var early = parse("[offset:+200]\n[00:01]A\n[00:02]B\n[00:03]C", 500);
        assertEquals(1300L, early.playbackTime(0));
        assertEquals(-1, early.activeLine(1299));
        assertEquals(2, early.activeLine(3300));
        assertEquals(0, early.activeLine(1300));
        var late = parse("[offset:-300]\n[offset:bad]\n[00:01]A", -500);
        assertEquals(800L, late.playbackTime(0));
        assertEquals(0, late.activeLine(800));
    }

    @Test public void plainTextKeepsContentWithoutSyntheticTimestamps() throws IOException {
        var result = LyricsParser.parse("\uFEFFMây qua\r\n\r\n[00:12]Nguyên văn",
                LyricsDocument.Format.TXT, LyricsDocument.Source.PASTE, 0, 1);
        assertFalse(result.synced());
        assertNull(result.lines.get(0).timestampMs);
        assertEquals(Arrays.asList("Mây qua", "", "[00:12]Nguyên văn"), Arrays.asList(
                result.lines.get(0).text, result.lines.get(1).text, result.lines.get(2).text));
        assertEquals(-1, result.activeLine(12_000));
    }

    @Test public void rejectsInvalidUtf8OversizedInputAndTimestampFreeLrc() {
        assertThrows(IOException.class, () -> LyricsParser.read(new ByteArrayInputStream(new byte[]{(byte) 0xC3})));
        assertThrows(IOException.class, () -> LyricsParser.read(
                new ByteArrayInputStream(new byte[LyricsParser.MAX_BYTES + 1])));
        assertThrows(IOException.class, () -> parse("[00:99]Không hợp lệ\n[00:10]", 0));
    }

    @Test public void storageSeparatesDifferentTracksEvenWithSameDisplayName() {
        String a = new TrackKey(MusicSource.LOCAL, "content://audio/one/song.mp3").storageKey();
        String b = new TrackKey(MusicSource.LOCAL, "content://audio/two/song.mp3").storageKey();
        assertNotEquals(LyricsRepository.fileName(a), LyricsRepository.fileName(b));
        assertEquals(LyricsRepository.fileName(a), LyricsRepository.fileName(a));
    }
}
