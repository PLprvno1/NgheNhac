package com.example.nghenhac.ui.download;

import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.DownloadSourceResolver;
import com.example.nghenhac.data.download.DownloadTask;
import com.example.nghenhac.data.download.resolver.PythonMediaResolver;
import com.example.nghenhac.data.download.resolver.SoundCloudDirectDescriptor;
import com.example.nghenhac.data.download.resolver.SoundCloudDownloadRequest;
import com.example.nghenhac.playback.soundcloud.SoundCloudLink;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * TASK15A: one download entry for a SoundCloud track (Search, Saved Links, Full Player). Download capability is
 * decided independently of playback capability:
 * <ol>
 *   <li>already downloaded / in progress (either identity key) → offline player / Download Manager;</li>
 *   <li>verified mapping to an independently licensed file (artist's own download, licensed archive);</li>
 *   <li>Demo only: uploader-enabled SoundCloud original through the existing download-only resolver;</li>
 *   <li>otherwise an explicit, specific refusal. Streaming access is never treated as a download right.</li>
 * </ol>
 */
public final class SoundCloudDownloadAction {
    private static final WeakHashMap<AppCompatActivity, Object> pending = new WeakHashMap<>();

    private SoundCloudDownloadAction() {}

    public static void start(AppCompatActivity host, String permalink) {
        String link = SoundCloudLink.canonical(permalink);
        if (link == null) return;
        if (link.substring("https://soundcloud.com/".length()).split("/").length != 2) {
            refuse(host, R.string.sc_dl_playlist);
            return;
        }
        var app = MusicApplication.from(host);
        Object token = new Object();
        pending.put(host, token);
        var checking = new MaterialAlertDialogBuilder(host).setMessage(R.string.sc_dl_checking)
                .setNegativeButton(R.string.cancel_action, (d, w) -> pending.remove(host)).show();
        String mappedKey = "SOUNDCLOUD:" + link;
        String directKey = SoundCloudDownloadRequest.DIRECT_PREFIX + link;
        existing(app, mappedKey, directKey, task -> {
            if (stale(host, token)) return;
            DownloadSourceResolver.Source verified = app.downloads.resolver.soundCloudVerified(link);
            if (task != null && DownloadTask.COMPLETED.equals(task.state)) {
                checking.dismiss();
                pending.remove(host);
                new MaterialAlertDialogBuilder(host).setTitle(R.string.sc_dl_already_title)
                        .setMessage(R.string.sc_dl_already_message).setNegativeButton(R.string.cancel_action, null)
                        .setPositiveButton(R.string.sc_dl_open_offline,
                                (d, w) -> OfflineMusicActivity.open(host, task.trackKey, false)).show();
                return;
            }
            if (task != null && task.pending()) {
                checking.dismiss();
                pending.remove(host);
                Toast.makeText(host, R.string.sc_dl_in_progress, Toast.LENGTH_LONG).show();
                DownloadManagerActivity.open(host);
                return;
            }
            if (verified != null) {
                checking.dismiss();
                pending.remove(host);
                if (task != null && DownloadTask.FAILED.equals(task.state))
                    Toast.makeText(host, R.string.sc_dl_failed_retry, Toast.LENGTH_SHORT).show();
                DownloadUi.confirm(host, verified, () -> !host.isFinishing() && !host.isDestroyed());
                return;
            }
            if (BuildConfig.DEBUG && BuildConfig.SOUNDCLOUD_DIRECT_RESOLVER_ENABLED) {
                original(host, app, link, token, checking);
                return;
            }
            checking.dismiss();
            pending.remove(host);
            refuse(host, R.string.sc_dl_no_verified_source);
        });
    }

    private static void existing(MusicApplication app, String first, String second, Consumer<DownloadTask> done) {
        app.downloads.resolve(first, task -> {
            if (task != null && (DownloadTask.COMPLETED.equals(task.state) || task.pending())) done.accept(task);
            else app.downloads.resolve(second, other -> done.accept(other != null
                    && (DownloadTask.COMPLETED.equals(other.state) || other.pending()) ? other : task != null ? task : other));
        });
    }

    /** Uploader-enabled original through the existing download-only Python resolver (no stream fallback). */
    private static void original(AppCompatActivity host, MusicApplication app, String link, Object token,
                                 AlertDialog checking) {
        var request = new SoundCloudDownloadRequest(link, System.nanoTime());
        new PythonMediaResolver(host).soundcloudDirect(request, () -> !stale(host, token), result -> {
            checking.dismiss();
            pending.remove(host);
            if ("CANDIDATE".equals(result.optString("status"))) {
                try {
                    var source = app.downloads.resolver.registerSoundCloudDirect(SoundCloudDirectDescriptor.parse(request, result));
                    DownloadUi.confirm(host, source, () -> !host.isFinishing() && !host.isDestroyed());
                    return;
                } catch (Exception invalid) {
                    android.util.Log.i("Task15A", "SC_DESCRIPTOR_REJECTED " + invalid.getClass().getSimpleName());
                }
            }
            String code = result.optString("code");
            android.util.Log.i("Task15A", "SC_DOWNLOAD_REFUSED code=" + code);
            refuse(host, message(code));
        });
    }

    static int message(String code) {
        if (code == null) return R.string.sc_dl_no_verified_source;
        switch (code) {
            case "ORIGINAL_REQUIRES_AUTH": return R.string.sc_download_requires_auth;
            case "UPLOADER_DOWNLOAD_DISABLED": return R.string.sc_download_disabled;
            case "DOWNLOAD_LIMIT_REACHED": return R.string.sc_download_limit;
            case "NETWORK_TIMEOUT": case "TIMEOUT": case "EXTRACTOR_FAILED": case "BUSY":
                return R.string.sc_dl_check_failed;
            default: return R.string.sc_dl_no_verified_source;
        }
    }

    private static boolean stale(AppCompatActivity host, Object token) {
        return pending.get(host) != token || host.isFinishing() || host.isDestroyed()
                || !host.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED);
    }

    private static void refuse(AppCompatActivity host, int message) {
        if (host.isFinishing() || host.isDestroyed()) return;
        new MaterialAlertDialogBuilder(host).setTitle(R.string.sc_dl_blocked_title).setMessage(message)
                .setPositiveButton(R.string.polish_close, null).show();
    }
}
