package com.example.nghenhac.playback.nativeaudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public final class FixtureAudioResolverTest {
    private final FixtureAudioResolver resolver = new FixtureAudioResolver();

    @Test public void resolvesSupportedAudioContainers() {
        var aac = resolver.resolve(FixtureAudioResolver.AAC);
        assertEquals("audio/mp4", aac.mimeType());
        assertEquals("m4a", aac.container());
        assertEquals("mp4a.40.2", aac.codec());

        var opus = resolver.resolve(FixtureAudioResolver.OPUS);
        assertEquals("audio/webm", opus.mimeType());
        assertEquals("webm", opus.container());
        assertEquals("opus", opus.codec());
        assertFalse(opus.toString().contains(opus.playbackUri()));
    }

    @Test public void rejectsUnregisteredInput() {
        assertNull(resolver.resolve(null));
        assertNull(resolver.resolve("unregistered-id"));
        assertNull(resolver.resolve(QueueMedia.AAC_FIXTURE));
    }
}
