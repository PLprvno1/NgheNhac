package com.example.nghenhac.playback.nativeaudio;

import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.function.Predicate;

import static com.example.nghenhac.playback.nativeaudio.AudioResolutionException.Reason.*;

final class AudioStreamSelector {
    record Selection(AudioStream stream, URI uri) {}

    Selection select(List<AudioStream> streams, Predicate<URI> allowedUri) throws AudioResolutionException {
        if (streams == null || streams.isEmpty()) throw new AudioResolutionException(NO_AUDIO_STREAM);
        Selection best = null;
        int bestPriority = Integer.MAX_VALUE;
        boolean denied = false;
        for (AudioStream stream : streams) {
            if (stream == null || !stream.isUrl()
                    || stream.getDeliveryMethod() != DeliveryMethod.PROGRESSIVE_HTTP) continue;
            int priority = priority(stream.getFormat(), stream.getCodec());
            if (priority >= bestPriority) continue;
            URI uri = parseHttps(stream.getContent());
            if (uri == null) continue;
            if (!allowedUri.test(uri)) {
                denied = true;
                continue;
            }
            best = new Selection(stream, uri);
            bestPriority = priority;
        }
        if (best != null) return best;
        throw new AudioResolutionException(denied ? ACCESS_DENIED : UNSUPPORTED_FORMAT);
    }

    private static int priority(MediaFormat format, String codec) {
        if (format == MediaFormat.M4A && "mp4a.40.2".equalsIgnoreCase(codec)) return 0;
        if ((format == MediaFormat.WEBMA || format == MediaFormat.WEBMA_OPUS)
                && "opus".equalsIgnoreCase(codec)) return 1;
        if (format == MediaFormat.MP3) return 2;
        return Integer.MAX_VALUE;
    }

    private static URI parseHttps(String address) {
        try {
            URI uri = new URI(address);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getUserInfo() == null && uri.getFragment() == null ? uri : null;
        } catch (URISyntaxException ignored) {
            return null;
        }
    }
}
