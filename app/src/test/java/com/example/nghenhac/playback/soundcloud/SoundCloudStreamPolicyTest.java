package com.example.nghenhac.playback.soundcloud;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** TASK15: pure policy of the native SoundCloud stream resolver (no network, no Android runtime). */
public class SoundCloudStreamPolicyTest {
    private static SoundCloudStream.Resolved resolved(long expiresAt) {
        var track = new SoundCloudStream.Track("https://soundcloud.com/a/b", "1", "t", "a", null, 1000L, "ALLOW");
        return new SoundCloudStream.Resolved(track, "https://playback.media-streaming.soundcloud.cloud/x/aac_160k/y/playlist.m3u8?expires=1",
                "hls_aac_160k", expiresAt, 0);
    }

    @Test public void onlyCanonicalSingleTrackPermalinks() {
        assertEquals("https://soundcloud.com/scottbuckley/hiraeth-cc-by",
                SoundCloudStream.trackPermalink("https://soundcloud.com/scottbuckley/hiraeth-cc-by"));
        assertNull(SoundCloudStream.trackPermalink("https://soundcloud.com/scottbuckley/sets/library"));
        assertNull(SoundCloudStream.trackPermalink("https://soundcloud.com/scottbuckley"));
        assertNull(SoundCloudStream.trackPermalink("https://m.soundcloud.com/scottbuckley/hiraeth-cc-by"));
        assertNull(SoundCloudStream.trackPermalink("http://soundcloud.com/scottbuckley/hiraeth-cc-by"));
        assertNull(SoundCloudStream.trackPermalink("https://soundcloud.com/scottbuckley/hiraeth-cc-by?secret_token=s-1"));
        assertNull(SoundCloudStream.trackPermalink("https://soundcloud.com/scottbuckley/tracks"));
        assertNull(SoundCloudStream.trackPermalink(null));
    }

    @Test public void mediaOriginAllowList() {
        assertTrue(SoundCloudStream.acceptedMedia("https://playback.media-streaming.soundcloud.cloud/a/aac_160k/b/playlist.m3u8?expires=1"));
        assertTrue(SoundCloudStream.acceptedMedia("https://cf-hls-media.sndcdn.com/playlist/x.m3u8"));
        assertFalse(SoundCloudStream.acceptedMedia("http://playback.media-streaming.soundcloud.cloud/a.m3u8"));
        assertFalse(SoundCloudStream.acceptedMedia("https://evil.example/playback.media-streaming.soundcloud.cloud"));
        assertFalse(SoundCloudStream.acceptedMedia("https://user@cf-hls-media.sndcdn.com/x.m3u8"));
        assertFalse(SoundCloudStream.acceptedMedia("https://cf-hls-media.sndcdn.com:8443/x.m3u8"));
        assertFalse(SoundCloudStream.acceptedMedia("https://sndcdn.com.evil.example/x.m3u8"));
    }

    @Test public void expiryMarginForcesReResolve() {
        long now = 1_000_000_000L;
        assertTrue(SoundCloudStream.fresh(resolved(now + SoundCloudStream.EXPIRY_MARGIN_MS + 60_000), now));
        assertFalse(SoundCloudStream.fresh(resolved(now + SoundCloudStream.EXPIRY_MARGIN_MS - 1), now));
        assertFalse(SoundCloudStream.fresh(resolved(now - 1), now));
        assertFalse(SoundCloudStream.fresh(null, now));
    }

    @Test public void permanentRefusalsAreNotRetried() {
        for (String code : new String[]{"BLOCKED", "PREVIEW_ONLY", "NOT_FOUND", "PRIVATE_TRACK_REJECTED", "NO_FULL_AAC_HLS"}) {
            assertTrue(code, new SoundCloudStream.StreamException(code).permanent());
        }
        for (String code : new String[]{"ACCESS_DENIED", "RATE_LIMITED", "NETWORK_TIMEOUT", "NETWORK_UNAVAILABLE",
                "EXTRACTOR_FAILED", "HTTP_500"}) {
            assertFalse(code, new SoundCloudStream.StreamException(code).permanent());
        }
    }

    @Test public void resolvedNeverPrintsSignedUrl() {
        assertFalse(resolved(1).toString().contains("media-streaming"));
    }
}
