package com.example.nghenhac.playback.nativeaudio;

import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.Timeline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class QueueState {
    public final List<MediaItem> ordered;
    public final int current;
    public final boolean shuffle;
    public final int repeat;

    QueueState(List<MediaItem> ordered, int current, boolean shuffle, int repeat) {
        this.ordered = Collections.unmodifiableList(ordered);
        this.current = current;
        this.shuffle = shuffle;
        this.repeat = repeat;
    }

    static QueueState read(Player player) {
        var timeline = player.getCurrentTimeline();
        boolean shuffle = player.getShuffleModeEnabled();
        String selected = player.getCurrentMediaItem() == null ? null : player.getCurrentMediaItem().mediaId;
        int current = C.INDEX_UNSET;
        List<MediaItem> items = new ArrayList<>(timeline.getWindowCount());
        Timeline.Window window = new Timeline.Window();
        for (int index : order(timeline, shuffle)) {
            MediaItem item = timeline.getWindow(index, window).mediaItem;
            if (item.mediaId.equals(selected)) current = items.size();
            items.add(item);
        }
        return new QueueState(items, current, shuffle, player.getRepeatMode());
    }

    static List<Integer> order(Timeline timeline, boolean shuffle) {
        List<Integer> order = new ArrayList<>(timeline.getWindowCount());
        int index = timeline.getFirstWindowIndex(shuffle);
        while (index != C.INDEX_UNSET && order.size() < timeline.getWindowCount()) {
            order.add(index);
            index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, shuffle);
        }
        return order;
    }
}
