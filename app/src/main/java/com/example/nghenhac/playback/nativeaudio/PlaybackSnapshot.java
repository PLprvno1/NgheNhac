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

    PlaybackSnapshot(Context context){this(context,"native_playback");}
    PlaybackSnapshot(Context context,String storage){
        this.context=context.getApplicationContext();
        preferences=this.context.getSharedPreferences(storage,Context.MODE_PRIVATE);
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
                // Local content URIs and SoundCloud permalinks only: never a signed/expiring stream URL.
                if(!QueueMedia.isNative(QueueMedia.uri(item)))continue;
                var metadata = item.mediaMetadata;
                var downloadOrigin = QueueMedia.downloadOrigin(item);
                entries.put(new JSONObject().put("id", item.mediaId).put("uri", QueueMedia.uri(item))
                        .put("title", metadata.title).put("artist", metadata.artist).put("album", metadata.albumTitle)
                        .put("artwork", safeArtwork(metadata.artworkUri==null?null:metadata.artworkUri.toString())).put("duration", metadata.durationMs)
                        // TASK15B.1 (additive, version stays 1): provenance + SoundCloud track id, never a stream URL.
                        .put("origin", QueueMedia.metadataOrigin(item)).put("scTrackId", QueueMedia.soundCloudTrackId(item))
                        .put("fallbackFields", QueueMedia.fallbackFields(item))
                        .put("downloadOrigin", downloadOrigin == null ? null : downloadOrigin.storageKey()));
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
            if(entries.length()>5000)throw new JSONException("Queue exceeds snapshot limit");
            Map<String, Boolean> readable = new HashMap<>();
            HashSet<String> ids = new HashSet<>();
            for (int i = 0; i < entries.length(); i++) {
                try{
                JSONObject entry = entries.optJSONObject(i);
                if (entry == null) { skipped++; continue; }
                String source = entry.optString("uri");
                long duration = entry.optLong("duration", -1);
                MediaItem item = QueueMedia.create(entry.optString("id"), source, text(entry, "title"),
                        text(entry, "artist"), text(entry, "album"), safeArtwork(text(entry, "artwork")),
                        duration < 0 ? null : duration, text(entry, "origin"), text(entry, "scTrackId"),
                        entry.isNull("fallbackFields") ? null : entry.optInt("fallbackFields"),
                        text(entry, "downloadOrigin"));
                if (item == null || !ids.add(item.mediaId) || !readable.computeIfAbsent(source, this::readable)) {
                    skipped++;
                    continue;
                }
                saved.add(item);
                }catch(RuntimeException invalid){skipped++;}
            }
            JSONArray shuffled = value.optJSONArray("shuffled");
            if (shuffled != null) {
                var used=new HashSet<String>();
                for(int i=0;i<Math.min(shuffled.length(),5000);i++){
                    String id=shuffled.optString(i);
                    if(ids.contains(id) && used.add(id))order.add(id);
                }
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
        } catch (JSONException | RuntimeException error) {
            Log.w(TAG, "Ignored invalid local snapshot");
        }
        return new Data(saved, order, selected, position, shuffle, repeat, skipped);
    }

    private boolean readable(String source) {
        // A stream permalink is re-resolved lazily at playback time; no network access during restore.
        if (QueueMedia.isSoundCloudStream(source)) return true;
        try (var descriptor = context.getContentResolver().openAssetFileDescriptor(Uri.parse(source), "r")) {
            return descriptor != null;
        } catch (IOException | RuntimeException error) {
            return false;
        }
    }

    private long clampPosition(MediaItem item, long position) {
        if (position == 0) return 0;
        if (QueueMedia.isSoundCloudStream(QueueMedia.uri(item))) {
            Long duration = item.mediaMetadata.durationMs;
            return duration == null ? position : Math.min(position, Math.max(0, duration - 1));
        }
        try (var retriever = new MediaMetadataRetriever()) {
            retriever.setDataSource(context, Uri.parse(QueueMedia.uri(item)));
            long duration = Long.parseLong(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            return Math.min(position, Math.max(0, duration - 1));
        } catch (IOException | RuntimeException error) {
            Long duration = item.mediaMetadata.durationMs;
            return duration == null ? position : Math.min(position, Math.max(0, duration - 1));
        }
    }

    private String safeArtwork(String value){
        if(value==null)return null;
        try{
            Uri uri=Uri.parse(value);
            if("content".equals(uri.getScheme()) && uri.getQuery()==null)return value;
            if("https".equals(uri.getScheme()) && uri.getQuery()==null && uri.getUserInfo()==null
                    && ("i.ytimg.com".equals(uri.getHost()) || "i1.sndcdn.com".equals(uri.getHost())))return value;
            // TASK15B.1: every SoundCloud artwork host (i1..i9.sndcdn.com) and a download's app-private cover.
            if(com.example.nghenhac.playback.soundcloud.SoundCloudEmbedClient.isThumbnail(value))return value;
            if(com.example.nghenhac.data.download.DownloadArtwork.owns(context,value))return value;
        }catch(RuntimeException invalid){Log.w(TAG,"Ignored invalid snapshot artwork");}
        return null;
    }

    private static String text(JSONObject entry, String key) {
        return entry.isNull(key) ? null : entry.optString(key);
    }
}
