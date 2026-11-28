package com.example.nghenhac.playback.nativeaudio;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.Log;

import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

final class PlaybackSnapshot {
    private static final String TAG = "NativePlayback";
    private final Context context;
    private final SharedPreferences preferences;

    PlaybackSnapshot(Context context) {
        this.context = context.getApplicationContext();
        preferences = this.context.getSharedPreferences("native_playback", Context.MODE_PRIVATE);
    }

    static final class Data {
        final List<MediaItem> items;
        final List<String> shuffled;
        final String selected;
        final long position;
        final boolean shuffle;
        final int repeat;
        final int skipped;

        Data(List<MediaItem> items, List<String> shuffled, String selected, long position,
             boolean shuffle, int repeat, int skipped) {
            this.items = items;
            this.shuffled = shuffled;
            this.selected = selected;
            this.position = position;
            this.shuffle = shuffle;
            this.repeat = repeat;
            this.skipped = skipped;
        }

        int currentIndex() {
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i).mediaId.equals(selected)) return i;
            }
            return 0;
        }
    }

    static Data capture(Player player) {
        List<MediaItem> items = new ArrayList<>(player.getMediaItemCount());
        for (int i = 0; i < player.getMediaItemCount(); i++) items.add(player.getMediaItemAt(i));
        MediaItem current = player.getCurrentMediaItem();
        return new Data(items, QueueEdit.ids(player, true), current == null ? null : current.mediaId,
                Math.max(0, player.getCurrentPosition()), player.getShuffleModeEnabled(), player.getRepeatMode(), 0);
    }

    void write(Data data) {
        try {
            JSONArray entries = new JSONArray();
            for (MediaItem item : data.items) {
                var metadata = item.mediaMetadata;
                entries.put(new JSONObject().put("id", item.mediaId).put("uri", QueueMedia.uri(item))
                        .put("title", metadata.title).put("artist", metadata.artist).put("album", metadata.albumTitle)
                        .put("artwork", metadata.artworkUri).put("duration", metadata.durationMs));
            }
            JSONObject value = new JSONObject().put("version", 1).put("items", entries)
                    .put("selected", data.selected).put("position", data.position)
                    .put("shuffle", data.shuffle).put("shuffled", new JSONArray(data.shuffled))
                    .put("repeat", data.repeat).put("savedAtMs", System.currentTimeMillis());
            if (!preferences.edit().putString("snapshot", value.toString()).commit()) {
                Log.w(TAG, "Could not save local snapshot");
            }
        } catch (JSONException error) {
            Log.w(TAG, "Could not encode local snapshot");
        }
    }

    Data read() {
        List<MediaItem> saved = new ArrayList<>();
        List<String> order = new ArrayList<>();
        String selected = null;
        long position = 0;
        boolean shuffle = false;
        int repeat = Player.REPEAT_MODE_OFF;
        int skipped = 0;
        try {
            JSONObject value = new JSONObject(preferences.getString("snapshot", "{}"));
            if (value.optInt("version") != 1) {
                return new Data(saved, order, selected, position, shuffle, repeat, skipped);
            }
            JSONArray entries = value.getJSONArray("items");
            Map<String, Boolean> readable = new HashMap<>();
            HashSet<String> ids = new HashSet<>();
            for (int i = 0; i < entries.length(); i++) {
                JSONObject entry = entries.optJSONObject(i);
                if (entry == null) { skipped++; continue; }
                String source = entry.optString("uri");
                long duration = entry.optLong("duration", -1);
                MediaItem item = QueueMedia.create(entry.optString("id"), source, text(entry, "title"),
                        text(entry, "artist"), text(entry, "album"), text(entry, "artwork"),
                        duration < 0 ? null : duration);
                if (item == null || !ids.add(item.mediaId) || !readable.computeIfAbsent(source, this::readable)) {
                    skipped++;
                    continue;
                }
                saved.add(item);
            }
            JSONArray shuffled = value.optJSONArray("shuffled");
            if (shuffled != null) {
                for (int i = 0; i < shuffled.length(); i++) order.add(shuffled.optString(i));
            }
            selected = text(value, "selected");
            shuffle = value.optBoolean("shuffle");
            int mode = value.optInt("repeat");
            if (mode == Player.REPEAT_MODE_ALL || mode == Player.REPEAT_MODE_ONE) repeat = mode;
            if (selected != null) {
                for (MediaItem item : saved) {
                    if (selected.equals(item.mediaId)) {
                        position = clampPosition(item, Math.max(0, value.optLong("position")));
                        break;
                    }
                }
            }
        } catch (JSONException | ClassCastException error) {
            Log.w(TAG, "Ignored invalid local snapshot");
        }
        return new Data(saved, order, selected, position, shuffle, repeat, skipped);
    }

    private boolean readable(String source) {
        try (var descriptor = context.getContentResolver().openAssetFileDescriptor(Uri.parse(source), "r")) {
            return descriptor != null;
        } catch (IOException | RuntimeException error) {
            return false;
        }
    }

    private long clampPosition(MediaItem item, long position) {
        if (position == 0) return 0;
        try (var retriever = new MediaMetadataRetriever()) {
            retriever.setDataSource(context, Uri.parse(QueueMedia.uri(item)));
            long duration = Long.parseLong(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            return Math.min(position, Math.max(0, duration - 1));
        } catch (IOException | RuntimeException error) {
            Long duration = item.mediaMetadata.durationMs;
            return duration == null ? position : Math.min(position, Math.max(0, duration - 1));
        }
    }

    private static String text(JSONObject entry, String key) {
        return entry.isNull(key) ? null : entry.optString(key);
    }
}
