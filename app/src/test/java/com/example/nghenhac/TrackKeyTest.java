package com.example.nghenhac;

import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;

import org.junit.Test;
import static org.junit.Assert.*;

public class TrackKeyTest {
    @Test public void keysAreNamespacedAndProviderCapabilitiesRemainSeparate() {
        TrackKey youtube = new TrackKey(MusicSource.YOUTUBE, "same-id");
        TrackKey local = new TrackKey(MusicSource.LOCAL, "same-id");
        assertNotEquals(youtube, local);
        assertNotEquals(youtube.storageKey(), local.storageKey());
        var video = new MusicTrack(youtube, "Title", null, null, null, null, null, MusicTrack.Availability.UNKNOWN);
        assertTrue(video.capabilities.embeddedVideo);
        assertFalse(video.capabilities.nativeAudio);
        assertFalse(video.capabilities.background);
        assertFalse(video.capabilities.download);
        var audio = new MusicTrack(local, "Title", null, null, null, null, null, MusicTrack.Availability.AVAILABLE);
        assertTrue(audio.capabilities.background);
        assertTrue(audio.capabilities.nativeQueue);
    }
}
