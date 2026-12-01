package com.example.nghenhac.playback.soundcloud;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class SoundCloudLinkTest {
    @Test public void canonicalizesTrackAndPlaylist() {
        assertEquals("https://soundcloud.com/toilavu/lalung",
                SoundCloudLink.canonical(" https://m.soundcloud.com/toilavu/lalung/ "));
        assertEquals("https://soundcloud.com/project-life-88100663/sets/free-music",
                SoundCloudLink.canonical("https://www.soundcloud.com/project-life-88100663/sets/free-music"));
    }

    @Test public void rejectsUnsupportedOrAmbiguousLinks() {
        for (String link : new String[]{
                "https://soundcloud.com", "https://soundcloud.com/artist", "http://soundcloud.com/a/b",
                "https://soundcloud.com.example.org/a/b", "https://name@soundcloud.com/a/b",
                "https://soundcloud.com:443/a/b", "https://soundcloud.com/a/b?secret_token=example",
                "https://soundcloud.com/a/%2e%2e", "https://soundcloud.com/SEARCH/track"
        }) assertNull(link, SoundCloudLink.canonical(link));
    }

    @Test public void stripsOnlyKnownTrackingParameters() {
        assertEquals("https://soundcloud.com/toilavu/lalung",
                SoundCloudLink.canonical("https://soundcloud.com/toilavu/lalung?si=some-id&utm_source=clipboard"));
        assertNull(SoundCloudLink.canonical("https://soundcloud.com/toilavu/lalung?si=ok&secret_token=private"));
    }

    @Test public void readsPublicLinkFromSharedText() {
        assertEquals("https://soundcloud.com/toilavu/lalung",
                SoundCloudLink.fromSharedText("Lạ Lùng (https://soundcloud.com/toilavu/lalung?si=demo)."));
        assertNull(SoundCloudLink.fromSharedText("https://soundcloud.com/a/a https://soundcloud.com/b/b"));
        assertNull(SoundCloudLink.fromSharedText("https://example.org/?next=https://soundcloud.com/a/a"));
    }

    @Test public void restrictsShortRedirectsToPublicSoundCloud() {
        String source = "https://on.soundcloud.com/ABC123";
        assertEquals(source, SoundCloudLink.accepted(source + "?si=x"));
        assertEquals("https://soundcloud.com/toilavu/lalung",
                SoundCloudLink.redirect(source, "https://soundcloud.com/toilavu/lalung?utm_campaign=social"));
        assertNull(SoundCloudLink.redirect(source, "https://example.org/collect"));
        assertNull(SoundCloudLink.redirect(source, "https://soundcloud.com/toilavu"));
        assertNull(SoundCloudLink.redirect(source, "https://soundcloud.com/a/b/private"));
        assertNull(SoundCloudLink.redirect(source, "http://on.soundcloud.com/XYZ456"));
    }
}
