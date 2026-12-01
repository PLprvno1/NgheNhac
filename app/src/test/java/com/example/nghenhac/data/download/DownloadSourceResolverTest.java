package com.example.nghenhac.data.download;

import org.junit.Test;

import static org.junit.Assert.*;

public final class DownloadSourceResolverTest {
    @Test public void normalizedStableFilesUseTheSameIdentity() {
        var first = DownloadSourceResolver.userFile(" HTTPS://EXAMPLE.ORG:443/audio/song.mp3 ");
        var second = DownloadSourceResolver.userFile("https://example.org/audio/song.mp3");
        assertEquals(first, second);
        assertTrue(first.key().startsWith("DIRECT:"));
        assertEquals("song", first.title());
        assertNotEquals(first.key(), DownloadSourceResolver.userFile("https://other.example/audio/song.mp3").key());
    }

    @Test public void rejectsEmbeddedOriginsAndUnstableOrCredentialBearingAddresses() {
        for (String input : new String[]{
                "https://www.youtube.com/watch", "https://youtu.be/demo", "https://x.googlevideo.com/play",
                "https://w.soundcloud.com/player", "https://media.sndcdn.com/media.mp3",
                "https://www.youtube.com./audio.mp3", "https://user@example.org/audio.mp3",
                "https://example.org/audio.mp3?signature=x", "http://example.org/audio.mp3", "https://example.org/"}) {
            assertThrows(IllegalArgumentException.class, () -> DownloadSourceResolver.validate(input));
        }
        assertEquals("https://upload.wikimedia.org/a%20b.mp3",
                DownloadSourceResolver.validate("https://upload.wikimedia.org/a%20b.mp3").toASCIIString());
    }
}

