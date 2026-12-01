package com.example.nghenhac.playback.nativeaudio;

import androidx.annotation.WorkerThread;

import org.schabi.newpipe.extractor.stream.ContentAvailability;
import org.schabi.newpipe.extractor.stream.StreamInfo;

import java.net.URI;
import java.util.Objects;
import java.util.function.Predicate;

import static com.example.nghenhac.playback.nativeaudio.AudioResolutionException.Reason.*;

/** Maps a caller-supplied response. This probe has no transport or discovery client. */
final class NewPipeAudioResolver implements AudioResolver {
    private final StreamInfo info;
    private final Predicate<URI> allowedUri;
    private final Boolean seekable;
    private final Long expiresAtEpochMs;
    private final AudioStreamSelector selector = new AudioStreamSelector();

    NewPipeAudioResolver(StreamInfo info, Predicate<URI> allowedUri, Boolean seekable, Long expiresAtEpochMs) {
        this.info = info;
        this.allowedUri = Objects.requireNonNull(allowedUri);
        this.seekable = seekable;
        this.expiresAtEpochMs = expiresAtEpochMs;
    }

    @WorkerThread @Override public AudioResolutionResult resolve(String contentId) {
        if (contentId == null || contentId.isBlank() || info == null || !contentId.equals(info.getId())) {
            return failure(SOURCE_UNAVAILABLE);
        }
        var availability = info.getContentAvailability();
        if (availability == ContentAvailability.MEMBERSHIP || availability == ContentAvailability.PAID) {
            return failure(ACCESS_DENIED);
        }
        if (availability == ContentAvailability.UPCOMING) return failure(SOURCE_UNAVAILABLE);
        if (expiresAtEpochMs != null && expiresAtEpochMs <= System.currentTimeMillis()) {
            return failure(EXPIRED_RESOURCE);
        }

        try {
            var selected = selector.select(info.getAudioStreams(), allowedUri);
            var stream = selected.stream();
            var format = stream.getFormat();
            int bitrate = stream.getAverageBitrate();
            long seconds = info.getDuration();
            Long durationMs = seconds > 0 && seconds <= Long.MAX_VALUE / 1000 ? seconds * 1000 : null;
            return new AudioResolutionResult(new AudioStreamDescriptor(contentId, selected.uri().toString(),
                    format.getMimeType(), format.getSuffix(), stream.getCodec(),
                    bitrate > 0 ? bitrate : null, durationMs, AudioStreamDescriptor.Delivery.PROGRESSIVE_HTTP,
                    seekable, expiresAtEpochMs), null);
        } catch (AudioResolutionException failure) {
            return new AudioResolutionResult(null, failure);
        }
    }

    private static AudioResolutionResult failure(AudioResolutionException.Reason reason) {
        return new AudioResolutionResult(null, new AudioResolutionException(reason));
    }
}
