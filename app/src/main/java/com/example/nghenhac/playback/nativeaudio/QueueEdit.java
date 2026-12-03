package com.example.nghenhac.playback.nativeaudio;

import android.os.Bundle;

import androidx.annotation.OptIn;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.ShuffleOrder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@OptIn(markerClass = UnstableApi.class)
final class QueueEdit {
    static final String COMMAND = "com.example.nghenhac.EDIT_QUEUE";
    static final String ACTION = "action", ID = "id", ANCHOR = "anchor", AFTER = "after", ITEM = "item";
    static final String READY = "ready", ADD = "add", NEXT = "next", REMOVE = "remove", MOVE = "move",
            CLEAR = "clear", SELECT = "select", SHUFFLE = "shuffle", REPEAT = "repeat";
    static final String SKIP_BY = "skipBy", DELTA = "deltaMs";

    private final ExoPlayer player;

    QueueEdit(ExoPlayer player) { this.player = player; }

    boolean apply(Bundle args, boolean streamingPoc) {
        String action = args.getString(ACTION, "");
        String id = args.getString(ID);
        switch (action) {
            case SKIP_BY:
                MediaItem current = player.getCurrentMediaItem();
                int delta = args.getInt(DELTA);
                if (streamingPoc || current == null || !current.mediaId.equals(id)
                        || Math.abs((long) delta) != PlaybackControls.SKIP_MS
                        || !player.isCurrentMediaItemSeekable()) return false;
                player.seekTo(PlaybackControls.skipPosition(player.getCurrentPosition(), player.getDuration(), delta));
                return true;
            case ADD:
            case NEXT:
                if (streamingPoc) return false;
                Bundle packed = args.getBundle(ITEM);
                return packed != null && insert(MediaItem.fromBundle(packed), NEXT.equals(action));
            case REMOVE: return remove(id);
            case MOVE: return move(id, args.getString(ANCHOR), args.getBoolean(AFTER));
            case CLEAR: return clearUpcoming();
            case SELECT:
                int index = indexOf(id);
                if (index < 0) return false;
                if (index != player.getCurrentMediaItemIndex() || player.getPlaybackState() == Player.STATE_ENDED) {
                    player.seekToDefaultPosition(index);
                }
                if (player.getPlaybackState() == Player.STATE_IDLE) player.prepare();
                player.play();
                return true;
            case SHUFFLE:
                player.setShuffleModeEnabled(!player.getShuffleModeEnabled());
                return true;
            case REPEAT:
                int mode = player.getRepeatMode();
                player.setRepeatMode(mode == Player.REPEAT_MODE_OFF ? Player.REPEAT_MODE_ALL
                        : mode == Player.REPEAT_MODE_ALL ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
                return true;
            default: return false;
        }
    }

    private boolean insert(MediaItem item, boolean next) {
        if (!QueueMedia.isNative(QueueMedia.uri(item)) || item.localConfiguration == null
                || indexOf(item.mediaId) >= 0) return false;
        var current = player.getCurrentMediaItem();
        if (current == null) {
            player.setMediaItem(item);
            player.prepare();
            // An empty queue accepts the first item paused.
            return true;
        }
        boolean shuffle = player.getShuffleModeEnabled();
        List<String> order = shuffle ? ids(player, true) : null;
        int physical = next && !shuffle ? player.getCurrentMediaItemIndex() + 1 : player.getMediaItemCount();
        player.addMediaItem(physical, item);
        if (shuffle) {
            order.add(next ? order.indexOf(current.mediaId) + 1 : order.size(), item.mediaId);
            applyOrder(player, order);
        }
        return true;
    }

    private boolean remove(String id) {
        int index = indexOf(id);
        if (index < 0 || index == player.getCurrentMediaItemIndex()) return false;
        player.removeMediaItem(index);
        return true;
    }

    private boolean move(String id, String anchor, boolean after) {
        List<String> order = ids(player, player.getShuffleModeEnabled());
        MediaItem current = player.getCurrentMediaItem();
        if (current == null || id == null || id.equals(anchor)) return false;
        int currentIndex = order.indexOf(current.mediaId);
        int from = order.indexOf(id);
        int target = order.indexOf(anchor);
        if (from < 0 || target < 0 || from <= currentIndex || target <= currentIndex) return false;
        order.remove(from);
        int to = order.indexOf(anchor) + (after ? 1 : 0);
        if (player.getShuffleModeEnabled()) {
            order.add(to, id);
            applyOrder(player, order);
        } else {
            player.moveMediaItem(from, to);
        }
        return true;
    }

    private boolean clearUpcoming() {
        List<Integer> order = QueueState.order(player.getCurrentTimeline(), player.getShuffleModeEnabled());
        int current = order.indexOf(player.getCurrentMediaItemIndex());
        if (current < 0 || current == order.size() - 1) return false;
        List<Integer> upcoming = new ArrayList<>(order.subList(current + 1, order.size()));
        upcoming.sort(java.util.Collections.reverseOrder());
        int end = upcoming.get(0) + 1;
        int start = end - 1;
        for (int i = 1; i < upcoming.size(); i++) {
            int index = upcoming.get(i);
            if (index != start - 1) {
                player.removeMediaItems(start, end);
                end = index + 1;
            }
            start = index;
        }
        player.removeMediaItems(start, end);
        return true;
    }

    private int indexOf(String id) {
        for (int i = 0; id != null && i < player.getMediaItemCount(); i++) {
            if (id.equals(player.getMediaItemAt(i).mediaId)) return i;
        }
        return C.INDEX_UNSET;
    }

    static List<String> ids(Player player, boolean shuffle) {
        List<String> ids = new ArrayList<>();
        for (int index : QueueState.order(player.getCurrentTimeline(), shuffle)) {
            ids.add(player.getMediaItemAt(index).mediaId);
        }
        return ids;
    }

    static void anchorShuffle(ExoPlayer player, String current) {
        List<String> order = ids(player, true);
        if (order.remove(current)) {
            order.add(0, current);
            applyOrder(player, order);
        }
    }

    static void applyOrder(ExoPlayer player, List<String> ids) {
        Map<String, Integer> indices = new HashMap<>();
        for (int index = 0; index < player.getMediaItemCount(); index++) {
            indices.put(player.getMediaItemAt(index).mediaId, index);
        }
        int[] order = new int[indices.size()];
        int next = 0;
        for (String id : ids) {
            Integer index = indices.remove(id);
            if (index != null) order[next++] = index;
        }
        for (int index = 0; index < player.getMediaItemCount(); index++) {
            if (indices.containsKey(player.getMediaItemAt(index).mediaId)) order[next++] = index;
        }
        if (next == player.getMediaItemCount()) {
            player.setShuffleOrder(new ShuffleOrder.DefaultShuffleOrder(order, ThreadLocalRandom.current().nextLong()));
        }
    }
}
