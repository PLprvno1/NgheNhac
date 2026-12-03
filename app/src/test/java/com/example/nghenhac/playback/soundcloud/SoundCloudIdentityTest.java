package com.example.nghenhac.playback.soundcloud;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.domain.playback.PlaybackResolver;

import org.junit.Test;

/** TASK15B.1: one stable identity per public SoundCloud track; never merged across permalinks or sources. */
public class SoundCloudIdentityTest {
    private static final String HIRAETH = "https://soundcloud.com/scottbuckley/hiraeth-cc-by";

    @Test public void sameTrackSameIdentityAcrossLinkForms() {
        TrackKey key = SoundCloudIdentity.key(HIRAETH);
        assertEquals(new TrackKey(MusicSource.SOUNDCLOUD, HIRAETH), key);
        assertEquals("SOUNDCLOUD:" + HIRAETH, key.storageKey());
        for (String variant : new String[]{
                "https://soundcloud.com/scottbuckley/hiraeth-cc-by/",
                "https://www.soundcloud.com/scottbuckley/hiraeth-cc-by",
                "https://m.soundcloud.com/scottbuckley/hiraeth-cc-by",
                "https://soundcloud.com/ScottBuckley/Hiraeth-CC-BY",
                "https://soundcloud.com/scottbuckley/hiraeth-cc-by?si=abc123&utm_source=clipboard"}) {
            assertEquals(variant, key, SoundCloudIdentity.key(variant));
        }
    }

    @Test public void differentPermalinksAreDifferentTracks() {
        // A re-upload / other recording with the same title is a different identity.
        assertNotEquals(SoundCloudIdentity.key(HIRAETH),
                SoundCloudIdentity.key("https://soundcloud.com/someone-else/hiraeth-scott-buckley"));
        assertNotEquals(SoundCloudIdentity.key(HIRAETH), new TrackKey(MusicSource.LOCAL, HIRAETH));
        assertNotEquals(SoundCloudIdentity.key(HIRAETH), new TrackKey(MusicSource.YOUTUBE, "hiraeth-cc-by"));
    }

    @Test public void rejectsNonTrackAndForeignLinks() {
        assertNull(SoundCloudIdentity.key("https://soundcloud.com/scottbuckley/sets/library"));
        assertNull(SoundCloudIdentity.key("https://soundcloud.com/scottbuckley"));
        assertNull(SoundCloudIdentity.key("https://soundcloud.com/scottbuckley/tracks"));
        assertNull(SoundCloudIdentity.key("https://soundcloud.com/scottbuckley/hiraeth-cc-by?secret_token=s-xyz"));
        assertNull(SoundCloudIdentity.key("http://soundcloud.com/scottbuckley/hiraeth-cc-by"));
        assertNull(SoundCloudIdentity.key("https://playback.media-streaming.soundcloud.cloud/x/aac_160k/y/playlist.m3u8?expires=1"));
        assertNull(SoundCloudIdentity.key(null));
    }

    @Test public void downloadKeysLinkBackToTheSameIdentity() {
        TrackKey key = SoundCloudIdentity.key(HIRAETH);
        assertArrayEquals(new String[]{"SOUNDCLOUD:" + HIRAETH, "YTDLP_SOUNDCLOUD:" + HIRAETH},
                SoundCloudIdentity.downloadKeys(key));
        assertEquals(key, SoundCloudIdentity.fromDownloadSource("SOUNDCLOUD:" + HIRAETH));
        assertEquals(key, SoundCloudIdentity.fromDownloadSource("YTDLP_SOUNDCLOUD:" + HIRAETH));
        assertNull(SoundCloudIdentity.fromDownloadSource("YTDLP_YOUTUBE:fXvYHPByWLw"));
        assertNull(SoundCloudIdentity.fromDownloadSource("DIRECT:abc"));
        assertEquals(0, SoundCloudIdentity.downloadKeys(new TrackKey(MusicSource.LOCAL, "content://x/1")).length);
    }

    @Test public void urnAndFallbackMetadata() {
        assertEquals("soundcloud:tracks:838919956", SoundCloudIdentity.urn("838919956"));
        assertNull(SoundCloudIdentity.urn("abc"));
        assertNull(SoundCloudIdentity.urn(null));
        assertEquals("Hiraeth Cc By", SoundCloudIdentity.fallbackTitle(HIRAETH));
        assertEquals("Scottbuckley", SoundCloudIdentity.fallbackArtist(HIRAETH));
        assertEquals("Phoenix Cc By 1", SoundCloudIdentity.fallbackTitle("https://soundcloud.com/scottbuckley/phoenix-cc-by-1"));
    }

    @Test public void storageKeyRoundTrip() {
        for (TrackKey key : new TrackKey[]{SoundCloudIdentity.key(HIRAETH),
                new TrackKey(MusicSource.LOCAL, "content://media/external/audio/media/101"),
                new TrackKey(MusicSource.YOUTUBE, "fXvYHPByWLw")}) {
            assertEquals(key, TrackKey.parse(key.storageKey()));
        }
        assertNull(TrackKey.parse("YTDLP_SOUNDCLOUD:" + HIRAETH));
        assertNull(TrackKey.parse("LOCAL:"));
        assertNull(TrackKey.parse(null));
    }

    @Test public void soundCloudIdentityIsNeverRoutedToTheYouTubePlayer() {
        var track = new MusicTrack(SoundCloudIdentity.key(HIRAETH), "Hiraeth (CC-BY)", "Scott Buckley", null, null,
                346_244L, HIRAETH, MusicTrack.Availability.AVAILABLE);
        assertFalse(track.capabilities.embeddedVideo);
        assertFalse(track.capabilities.nativeAudio);
        assertTrue(track.capabilities.openExternal);
        assertEquals(PlaybackResolver.Target.EXTERNAL, PlaybackResolver.resolve(track));
        var youtube = new MusicTrack(new TrackKey(MusicSource.YOUTUBE, "fXvYHPByWLw"), "t", "c", null, null, null,
                null, MusicTrack.Availability.AVAILABLE);
        assertTrue(youtube.capabilities.embeddedVideo);
    }
}
