package com.example.nghenhac.data.download;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Ranged YouTube download: Content-Range parsing and chunk size parity with yt-dlp. */
public class YouTubeChunkedDownloadTest {
    @Test public void parsesContentRange() {
        assertArrayEquals(new long[]{0, 10485759, 31457280}, AudioDownloadClient.contentRange("bytes 0-10485759/31457280"));
        assertArrayEquals(new long[]{10485760, 10485760, 10485761}, AudioDownloadClient.contentRange(" bytes 10485760-10485760/10485761 "));
    }

    @Test public void rejectsMalformedOrUnknownTotal() {
        assertNull(AudioDownloadClient.contentRange(null));
        assertNull(AudioDownloadClient.contentRange("bytes 0-99/*"));
        assertNull(AudioDownloadClient.contentRange("bytes 100-99/200"));
        assertNull(AudioDownloadClient.contentRange("bytes 0-200/200"));
        assertNull(AudioDownloadClient.contentRange("items 0-1/2"));
        assertNull(AudioDownloadClient.contentRange("bytes -1-5/10"));
    }

    @Test public void chunkMatchesYtDlp() {
        assertEquals(10L * 1024 * 1024, AudioDownloadClient.YOUTUBE_CHUNK);
    }
}
