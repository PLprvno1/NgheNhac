package com.example.nghenhac.data.youtube;

import android.content.Context;
import android.os.CancellationSignal;

import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.SearchPage;
import com.example.nghenhac.domain.model.SearchRequest;
import com.example.nghenhac.domain.model.TrackKey;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class YouTubeMusicProvider {
    private static final Pattern DURATION = Pattern.compile("P(?:(\\d+)D)?T?(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?");
    private final Context context;

    public YouTubeMusicProvider(Context context) {
        this.context = context.getApplicationContext();
    }

    public SearchPage search(SearchRequest request, CancellationSignal signal) throws IOException, JSONException {
        YouTubeSearch.Page response = request.fixture
                ? new YouTubeSearch.Page(YouTubeSearch.fixtures(context, request.query), null)
                : YouTubeSearch.search(context, request.query, request.pageToken, request.options, signal, request.refresh);
        return tracks(response, request.fixture);
    }

    public SearchPage featured(CancellationSignal signal) throws IOException, JSONException {
        return tracks(YouTubeSearch.featured(context, signal), false);
    }

    public YouTubeCollection.Page collections(String query, String token, YouTubeOptions options,
                                              CancellationSignal signal, boolean refresh) throws IOException, JSONException {
        return YouTubeSearch.collections(context, query, token, options, signal, refresh);
    }

    public YouTubeCollection collection(String id, YouTubeOptions.Kind kind,
                                        CancellationSignal signal) throws IOException, JSONException {
        return YouTubeSearch.collection(context, id, kind, signal);
    }

    public SearchPage playlistVideos(String id, String token, CancellationSignal signal)
            throws IOException, JSONException {
        return tracks(YouTubeSearch.playlistVideos(context, id, token, signal), false);
    }

    public SearchPage channelVideos(String id, String token, CancellationSignal signal)
            throws IOException, JSONException {
        return tracks(YouTubeSearch.channelVideos(context, id, token, signal), false);
    }

    private static SearchPage tracks(YouTubeSearch.Page response, boolean fixture) {
        List<MusicTrack> tracks = new ArrayList<>();
        for (YouTubeSearch.Video video : response.videos) {
            var availability = video.unavailable ? MusicTrack.Availability.UNAVAILABLE
                    : video.restrictedInMarket ? MusicTrack.Availability.REGION_BLOCKED
                    : Boolean.FALSE.equals(video.embeddable) ? MusicTrack.Availability.EMBED_DISABLED
                    : Boolean.TRUE.equals(video.embeddable) ? MusicTrack.Availability.AVAILABLE
                    : MusicTrack.Availability.UNKNOWN;
            tracks.add(new MusicTrack(new TrackKey(MusicSource.YOUTUBE, video.id), video.title, video.channel,
                    null, video.thumbnail.isEmpty() ? null : video.thumbnail, durationMs(video.duration),
                    fixture || video.unavailable ? null : "https://www.youtube.com/watch?v=" + video.id, availability));
        }
        return new SearchPage(tracks, response.nextToken == null || response.nextToken.isEmpty()
                ? null : response.nextToken, response.partialMetadata);
    }

    static Long durationMs(String iso) {
        Matcher match = DURATION.matcher(iso);
        if (!match.matches()) return null;
        long seconds = 0;
        long[] weights = {86400, 3600, 60, 1};
        try {
            for (int i = 0; i < weights.length; i++) {
                String component = match.group(i + 1);
                if (component != null) seconds += Integer.parseInt(component) * weights[i];
            }
        } catch (NumberFormatException ignored) {
            return null;
        }
        return seconds > 0 ? seconds * 1000 : null;
    }
}
