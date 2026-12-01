package com.example.nghenhac.playback.nativeaudio;

import org.junit.Test;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.services.youtube.ItagItem;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.ContentAvailability;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.util.List;

import static com.example.nghenhac.playback.nativeaudio.AudioResolutionException.Reason.*;
import static org.junit.Assert.*;

public final class NewPipeAudioResolverTest {
    private static final String ID = "offline-selection-test";
    private static final String ORIGIN = "https://approved.example.invalid";
    private static final String AAC = ORIGIN + "/aac?sample=hidden";
    private static final String OPUS = ORIGIN + "/opus";

    @Test public void prefersAacOverOpusAndMp3() throws Exception {
        var info = info(audio(MediaFormat.MP3, ORIGIN + "/mp3", true, DeliveryMethod.PROGRESSIVE_HTTP),
                opus(), aac());
        var descriptor = resolver(info, true, Long.MAX_VALUE).resolve(ID).descriptor();
        assertEquals(AAC, descriptor.playbackUri());
        assertEquals("audio/mp4", descriptor.mimeType());
        assertEquals("mp4a.40.2", descriptor.codec());
        assertEquals("m4a", descriptor.container());
        assertEquals(Integer.valueOf(128), descriptor.nominalBitrateKbps());
        assertEquals(Long.valueOf(42_000), descriptor.durationMs());
        assertEquals(AudioStreamDescriptor.Delivery.PROGRESSIVE_HTTP, descriptor.deliveryMethod());
        assertEquals(Boolean.TRUE, descriptor.seekable());
        assertEquals(Long.valueOf(Long.MAX_VALUE), descriptor.expiresAtEpochMs());
        assertFalse(descriptor.toString().contains(AAC));
    }

    @Test public void choosesAuthorizedOpusWhenAacIsOutsideApproval() throws Exception {
        var info = info(aac(), opus());
        var resolver = new NewPipeAudioResolver(info, u -> OPUS.equals(u.toString()), null, null);
        var descriptor = resolver.resolve(ID).descriptor();
        assertEquals("audio/webm", descriptor.mimeType());
        assertEquals("opus", descriptor.codec());
        assertNull(descriptor.seekable());
        assertNull(descriptor.expiresAtEpochMs());
    }

    @Test public void rejectsAdaptiveAndInlineContentBeforeCheckingNetworkAddress() {
        var info = info(audio(MediaFormat.MP3, "<MPD/>", false, DeliveryMethod.DASH),
                audio(MediaFormat.MP3, ORIGIN + "/variant", true, DeliveryMethod.HLS));
        var resolver = new NewPipeAudioResolver(info, uri -> {
            throw new AssertionError("Adaptive content must not reach the URI rule");
        }, null, null);
        assertEquals(UNSUPPORTED_FORMAT, resolver.resolve(ID).error().reason());
    }

    @Test public void rejectsVideoOnlyInputAndInsecureMedia() {
        var videoOnly = info();
        videoOnly.setVideoOnlyStreams(List.of(new VideoStream.Builder().setId("video")
                .setContent(ORIGIN + "/video", true).setMediaFormat(MediaFormat.MPEG_4)
                .setIsVideoOnly(true).setResolution("360p").build()));
        assertEquals(NO_AUDIO_STREAM, resolver(videoOnly, null, null).resolve(ID).error().reason());
        var insecure = info(audio(MediaFormat.MP3, "http://approved.example.invalid/audio", true,
                DeliveryMethod.PROGRESSIVE_HTTP));
        assertEquals(UNSUPPORTED_FORMAT, resolver(insecure, null, null).resolve(ID).error().reason());
    }

    @Test public void rejectsDifferentIdAndExpiredResource() throws Exception {
        var info = info(aac());
        assertEquals(SOURCE_UNAVAILABLE, resolver(info, null, null).resolve("different-entry").error().reason());
        assertEquals(EXPIRED_RESOURCE, resolver(info, null, 1L).resolve(ID).error().reason());
    }

    @Test public void rejectsPaidContentAndUnapprovedUris() throws Exception {
        var info = info(aac());
        var denied = new NewPipeAudioResolver(info, uri -> false, null, null);
        assertEquals(ACCESS_DENIED, denied.resolve(ID).error().reason());
        info.setContentAvailability(ContentAvailability.PAID);
        assertEquals(ACCESS_DENIED, resolver(info, null, null).resolve(ID).error().reason());
    }

    private static NewPipeAudioResolver resolver(StreamInfo info, Boolean seekable, Long expiry) {
        return new NewPipeAudioResolver(info, u -> "approved.example.invalid".equals(u.getHost()), seekable, expiry);
    }

    private static StreamInfo info(AudioStream... audio) {
        var info = new StreamInfo(0, ORIGIN, ORIGIN, StreamType.VIDEO_STREAM, ID, "Offline metadata", 0);
        info.setDuration(42);
        info.setAudioStreams(List.of(audio));
        info.setContentAvailability(ContentAvailability.AVAILABLE);
        return info;
    }

    private static AudioStream aac() throws Exception {
        ItagItem itag = ItagItem.getItag(140);
        itag.setCodec("mp4a.40.2");
        return new AudioStream.Builder().setId("aac").setContent(AAC, true)
                .setMediaFormat(MediaFormat.M4A).setItagItem(itag).setAverageBitrate(128).build();
    }

    private static AudioStream opus() throws Exception {
        ItagItem itag = ItagItem.getItag(251);
        itag.setCodec("opus");
        return new AudioStream.Builder().setId("opus").setContent(OPUS, true)
                .setMediaFormat(MediaFormat.WEBMA_OPUS).setItagItem(itag).build();
    }

    private static AudioStream audio(MediaFormat format, String content, boolean isUrl, DeliveryMethod method) {
        return new AudioStream.Builder().setId("candidate")
                .setContent(content, isUrl).setMediaFormat(format).setDeliveryMethod(method).build();
    }
}
