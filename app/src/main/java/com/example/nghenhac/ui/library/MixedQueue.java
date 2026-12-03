package com.example.nghenhac.ui.library;

import androidx.media3.common.MediaItem;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.playback.soundcloud.SoundCloudStream;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

final class MixedQueue {
    record Result(List<MediaItem> items, int start, MusicTrack widget, boolean offline, boolean widgetOnly) {}

    private MixedQueue() {}

    static Result prepare(MusicApplication app, List<MusicTrack> source, int selected, boolean shuffle,
                          boolean online) {
        var items = new ArrayList<MediaItem>();
        int start = selected < 0 ? 0 : -1;
        boolean offline = false, widgetOnly = false;
        for (int i = 0; i < source.size(); i++) {
            MusicTrack track = source.get(i);
            MediaItem item = null;
            if (track.key.source == MusicSource.LOCAL && app.repository.isReadable(track)) {
                item = QueueMedia.fromTrack(track);
            } else if (track.key.source == MusicSource.SOUNDCLOUD) {
                MusicTrack download = app.downloads.downloadedSoundCloud(track.key);
                if (download != null) item = QueueMedia.fromTrack(download);
                else if (!online) offline |= selected < 0 || selected == i;
                else if (SoundCloudStream.available()) {
                    item = QueueMedia.soundCloud(track.key.id, track.title, track.artistOrChannel,
                            track.artwork, track.durationMs);
                } else {
                    if (i == selected) return new Result(List.of(), -1, track, false, true);
                    widgetOnly |= selected < 0;
                }
            }
            if (item == null) continue;
            if (i == selected) start = items.size();
            items.add(item);
        }
        if (shuffle && !items.isEmpty()) start = ThreadLocalRandom.current().nextInt(items.size());
        return new Result(List.copyOf(items), start, null, offline, widgetOnly);
    }
}
