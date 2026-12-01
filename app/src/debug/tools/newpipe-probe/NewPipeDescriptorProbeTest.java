package com.example.nghenhac.playback.nativeaudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.services.youtube.ItagItem;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.util.List;

public final class NewPipeDescriptorProbeTest {
    private static final String OFFLINE_ID = "synthetic";
    private static final String OFFLINE_ADDRESS = "https://example.invalid/fixture";

    @Test public void distinguishesAudioModelsFromVideoAndMapsMetadata() throws Exception {
        var info = new StreamInfo(0, OFFLINE_ADDRESS, OFFLINE_ADDRESS, StreamType.VIDEO_STREAM,
                OFFLINE_ID, "Synthetic metadata", 0);
        info.setDuration(36);
        AudioStream aac = audio(140, MediaFormat.M4A, "mp4a.40.2", 128);
        AudioStream opus = audio(251, MediaFormat.WEBMA_OPUS, "opus", 96);
        info.setAudioStreams(List.of(aac, opus));
        info.setVideoStreams(List.of(new VideoStream.Builder().setId("fixture-video")
                .setContent(OFFLINE_ADDRESS, true).setMediaFormat(MediaFormat.MPEG_4)
                .setIsVideoOnly(false).setResolution("360p").build()));

        assertEquals(1, info.getVideoStreams().size());
        assertEquals(2, info.getAudioStreams().size());
        assertMetadata(describe(info, aac), "audio/mp4", "m4a", "mp4a.40.2", 128);
        assertMetadata(describe(info, opus), "audio/webm", "webm", "opus", 96);
    }

    @Test public void distinguishesInlineManifestFromProgressiveAddress() {
        var manifest = new AudioStream.Builder().setId("fixture-manifest")
                .setContent("<MPD/>", false).setDeliveryMethod(DeliveryMethod.DASH)
                .setMediaFormat(MediaFormat.M4A).build();
        assertFalse(manifest.isUrl());
        assertEquals(DeliveryMethod.DASH, manifest.getDeliveryMethod());
    }

    private static AudioStream audio(int id, MediaFormat format, String codec, int bitrate) throws Exception {
        ItagItem itag = ItagItem.getItag(id);
        itag.setCodec(codec);
        return new AudioStream.Builder().setId("fixture-" + id)
                .setContent(OFFLINE_ADDRESS, true).setDeliveryMethod(DeliveryMethod.PROGRESSIVE_HTTP)
                .setMediaFormat(format).setItagItem(itag).setAverageBitrate(bitrate).build();
    }

    private static AudioStreamDescriptor describe(StreamInfo info, AudioStream audio) {
        assertTrue(audio.isUrl());
        assertEquals(DeliveryMethod.PROGRESSIVE_HTTP, audio.getDeliveryMethod());
        MediaFormat format = audio.getFormat();
        return new AudioStreamDescriptor(info.getId(), audio.getContent(), format.getMimeType(),
                format.getSuffix(), audio.getCodec(), audio.getAverageBitrate(), info.getDuration() * 1000);
    }

    private static void assertMetadata(AudioStreamDescriptor descriptor, String mime, String suffix,
                                       String codec, int bitrate) {
        assertEquals(mime, descriptor.mimeType());
        assertEquals(suffix, descriptor.container());
        assertEquals(codec, descriptor.codec());
        assertEquals(Integer.valueOf(bitrate), descriptor.nominalBitrateKbps());
        assertEquals(Long.valueOf(36_000), descriptor.durationMs());
        assertFalse(descriptor.toString().contains(OFFLINE_ADDRESS));
    }
}
