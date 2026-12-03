package com.example.nghenhac.playback.soundcloud;

import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;
import androidx.media3.common.MediaItem;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.player.AudioPlayerActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

/**
 * TASK15 hybrid entry: (local-first is decided by the caller) → native AAC HLS through the single
 * AudioPlaybackService → on refusal, an explicit, user-chosen foreground Widget fallback. Never starts a hidden
 * Widget on its own.
 */
public final class SoundCloudNativeLauncher {
    public record Entry(String permalink, String title, String artist, String artwork) {}

    private static final WeakHashMap<AppCompatActivity, Runnable> pending = new WeakHashMap<>();

    private SoundCloudNativeLauncher() {}

    public static boolean available() { return SoundCloudStream.available(); }

    public static void cancel(AppCompatActivity activity) {
        Runnable previous = pending.remove(activity);
        if (previous != null) previous.run();
    }

    /** @return false when this build cannot stream SoundCloud natively (caller keeps the Widget path). */
    public static boolean play(AppCompatActivity activity, List<Entry> entries, int start, Runnable widgetFallback) {
        if (!available() || entries == null || start < 0 || start >= entries.size()) return false;
        List<Entry> queue = new ArrayList<>();
        int selected = -1;
        for (int i = 0; i < entries.size(); i++) {
            Entry raw = entries.get(i);
            // TASK15B.1: one identity per track (normalised permalink), so links differing only in case or
            // tracking parameters are the same queue entry; different permalinks stay different tracks.
            String link = raw == null ? null : SoundCloudIdentity.permalink(raw.permalink());
            if (link == null || SoundCloudStream.trackPermalink(link) == null) continue;
            Entry entry = new Entry(link, raw.title(), raw.artist(), raw.artwork());
            if (queue.stream().anyMatch(other -> other.permalink().equals(entry.permalink()))) {
                if (i == start) selected = indexOf(queue, entry.permalink());
                continue;
            }
            if (i == start) selected = queue.size();
            queue.add(entry);
        }
        if (selected < 0) return false;
        cancel(activity);
        Toast.makeText(activity, R.string.soundcloud_stream_preparing, Toast.LENGTH_SHORT).show();
        final int index = selected;
        Entry chosen = queue.get(index);
        Runnable[] self = new Runnable[1];
        self[0] = SoundCloudStream.get(activity).preflight(chosen.permalink(), resolved -> {
            if (pending.get(activity) != self[0]) return;
            pending.remove(activity);
            if (activity.isFinishing() || activity.isDestroyed()) return;
            List<MediaItem> items = new ArrayList<>(queue.size());
            int startIndex = -1;
            for (int i = 0; i < queue.size(); i++) {
                Entry entry = queue.get(i);
                boolean current = i == index;
                var track = current ? resolved.track() : null;
                MediaItem item = QueueMedia.soundCloud(entry.permalink(),
                        prefer(entry.title(), track == null ? null : track.title()),
                        prefer(entry.artist(), track == null ? null : track.artist()),
                        prefer(entry.artwork(), track == null ? null : track.artwork()),
                        track == null ? null : track.durationMs(),
                        track == null ? QueueMedia.ORIGIN_SEARCH : QueueMedia.ORIGIN_RESOLVER,
                        track == null ? null : track.id());
                if (item == null) continue;
                if (current) startIndex = items.size();
                items.add(item);
            }
            var app = MusicApplication.from(activity);
            if (startIndex < 0 || !app.playback.playNativeItems(items, startIndex)) {
                Toast.makeText(activity, R.string.soundcloud_stream_unavailable, Toast.LENGTH_LONG).show();
                return;
            }
            Log.i("SoundCloudStream", "native queue started items=" + items.size() + " start=" + startIndex);
            if (activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) {
                activity.startActivity(new Intent(activity, AudioPlayerActivity.class));
            }
        }, code -> {
            if (pending.get(activity) != self[0]) return;
            pending.remove(activity);
            if (activity.isFinishing() || activity.isDestroyed()) return;
            refused(activity, code, () -> play(activity, entries, start, widgetFallback), widgetFallback);
        });
        pending.put(activity, self[0]);
        return true;
    }

    private static int indexOf(List<Entry> queue, String permalink) {
        for (int i = 0; i < queue.size(); i++) if (queue.get(i).permalink().equals(permalink)) return i;
        return -1;
    }

    private static String prefer(String first, String fallback) {
        return first == null || first.trim().isEmpty() ? fallback : first;
    }

    static int message(String code) {
        if (code == null) return R.string.soundcloud_stream_unavailable;
        switch (code) {
            case "PREVIEW_ONLY": return R.string.soundcloud_stream_preview;
            case "BLOCKED": return R.string.soundcloud_stream_blocked;
            case "RATE_LIMITED": return R.string.soundcloud_stream_rate_limited;
            case "ACCESS_DENIED": return R.string.soundcloud_stream_access_denied;
            case "NETWORK_TIMEOUT": case "NETWORK_UNAVAILABLE": case "EXTRACTOR_FAILED":
                return R.string.soundcloud_stream_network;
            default: return R.string.soundcloud_stream_unavailable;
        }
    }

    private static void refused(AppCompatActivity activity, String code, Runnable retry, Runnable widget) {
        Log.i("SoundCloudStream", "native refused code=" + code);
        boolean transientFailure = !SoundCloudStream.isPermanent(code);
        var dialog = new MaterialAlertDialogBuilder(activity).setTitle(R.string.soundcloud_stream_failed_title)
                .setMessage(message(code)).setNegativeButton(R.string.cancel_action, null);
        if (transientFailure) dialog.setPositiveButton(R.string.soundcloud_stream_retry, (d, w) -> retry.run());
        if (widget != null && !"BLOCKED".equals(code)) {
            dialog.setNeutralButton(R.string.soundcloud_stream_open_widget, (d, w) -> widget.run());
        }
        dialog.show();
    }
}
