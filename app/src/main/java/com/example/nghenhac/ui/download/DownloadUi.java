package com.example.nghenhac.ui.download;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.format.Formatter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.DownloadSourceResolver;
import com.example.nghenhac.data.download.DownloadTask;
import com.example.nghenhac.databinding.SheetDownloadConfirmBinding;
import com.google.android.material.bottomsheet.BottomSheetDialog;

public final class DownloadUi {
    private DownloadUi() {}

    static BottomSheetDialog confirm(AppCompatActivity host, DownloadSourceResolver.Source source) {
        return confirm(host,source,()->true);
    }

    static BottomSheetDialog confirm(AppCompatActivity host, DownloadSourceResolver.Source source,
                                     java.util.function.BooleanSupplier canStart) {
        var sheet = SheetDownloadConfirmBinding.inflate(host.getLayoutInflater());
        var dialog = new BottomSheetDialog(host, R.style.ThemeOverlay_NgheNhac_SpeedSheet);
        dialog.setContentView(sheet.getRoot());
        sheet.title.setText(source.title());
        String format = source.format();
        if (!source.rights().isEmpty()) {
            sheet.attribution.setVisibility(android.view.View.VISIBLE);
            String provider=source.key().startsWith("YTDLP_YOUTUBE:") || source.key().startsWith("YOUTUBE:")?"YouTube":
                source.key().startsWith("YTDLP_SOUNDCLOUD:") || source.key().startsWith("SOUNDCLOUD:")?"SoundCloud":"HTTPS";
            sheet.attribution.setText(host.getString(R.string.download_convert_attribution,
                    source.artist().isEmpty()?provider:source.artist(),source.rights(),
                    host.getString(R.string.download_source_page,provider)));
            if(source.attribution().startsWith("https://"))sheet.attribution.setOnClickListener(v->
                com.example.nghenhac.ui.Ui.openExternal(host,Uri.parse(source.attribution())));
            var resolver=MusicApplication.from(host).downloads.resolver;
            String licensePage=resolver.licenseSource(source.key());
            if(source.key().startsWith("SOUNDCLOUD:") && licensePage.startsWith("https://")){
                // TASK15A: name the real file origin; a mapped SoundCloud track is never fetched from SoundCloud CDN.
                String origin=Uri.parse(licensePage).getHost();
                if(origin!=null && origin.startsWith("www."))origin=origin.substring(4);
                int label="ARTIST_OFFICIAL".equals(resolver.provider(source.key()))
                        ?R.string.sc_dl_artist_source:R.string.sc_dl_archive_source;
                sheet.attribution.setText(host.getString(R.string.sc_dl_attribution_line,source.attribution(),
                        source.rights(),host.getString(label,origin)));
                sheet.attribution.setOnClickListener(v->com.example.nghenhac.ui.Ui.openExternal(host,Uri.parse(licensePage)));
            }
        }
        if (source.local()) {
            boolean original = "MP3".equals(format);
            sheet.heading.setText(original ? R.string.download_save_mp3 : R.string.download_convert_title);
            sheet.startDownload.setText(original ? R.string.download_save_mp3 : R.string.download_convert);
        }
        if (format.isEmpty()) sheet.fileDetails.setText(R.string.download_flexible_details);
        else if (!"MP3".equals(format)) sheet.fileDetails.setText(
                host.getString(R.string.download_convert_details, format));
        sheet.startDownload.setOnClickListener(view -> {
            if(!canStart.getAsBoolean()){dialog.dismiss();return;}
            try {
                MusicApplication.from(host).downloads.start(host, source);
                dialog.dismiss();
                askForProgressNotifications(host);
            } catch (IllegalStateException | SecurityException failure) {
                Toast.makeText(host, R.string.download_error_interrupted, Toast.LENGTH_SHORT).show();
            }
        });
        dialog.show();
        return dialog;
    }

    private static void askForProgressNotifications(AppCompatActivity host) {
        if (android.os.Build.VERSION.SDK_INT < 33) return;
        String permission = android.Manifest.permission.POST_NOTIFICATIONS;
        var prefs = host.getSharedPreferences("download_notifications", Context.MODE_PRIVATE);
        if (androidx.core.content.ContextCompat.checkSelfPermission(host, permission)
                != android.content.pm.PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("asked", false)) {
            prefs.edit().putBoolean("asked", true).apply();
            androidx.core.app.ActivityCompat.requestPermissions(host, new String[]{permission}, 711);
        }
    }

    public static void share(AppCompatActivity host, String link) {
        if (link == null) return;
        var intent = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link);
        host.startActivity(Intent.createChooser(intent, host.getString(R.string.download_share)));
    }

    static void shareFile(AppCompatActivity host, Uri uri, String mime) {
        var intent = new Intent(Intent.ACTION_SEND).setType(mime == null ? "audio/*" : mime)
                .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.setClipData(android.content.ClipData.newRawUri(null, uri));
        host.startActivity(Intent.createChooser(intent, host.getString(R.string.download_share)));
    }

    static int state(String state) {
        return switch (state) {
            case DownloadTask.RESOLVING -> R.string.sc_download_resolving;
            case DownloadTask.QUEUED -> R.string.download_state_queue;
            case DownloadTask.CONNECTING -> R.string.download_state_connecting;
            case DownloadTask.DOWNLOADING -> R.string.download_working;
            case DownloadTask.VALIDATING, DownloadTask.VALIDATING_OUTPUT -> R.string.download_verify_output;
            case DownloadTask.VALIDATING_INPUT -> R.string.download_verify_input;
            case DownloadTask.CONVERTING -> R.string.download_converting;
            case DownloadTask.SAVING -> R.string.download_state_saving;
            case DownloadTask.COMPLETED -> R.string.download_done;
            case DownloadTask.CANCELLED -> R.string.download_state_cancelled;
            default -> R.string.download_state_failed;
        };
    }

    static int failure(String failure) {
        if (failure == null) return 0;
        return switch (failure) {
            case "format" -> R.string.download_error_format;
            case "encoder" -> R.string.download_error_encoder;
            case "pcm", "decode" -> R.string.download_error_decoder;
            case "recording" -> R.string.download_error_recording;
            case "storage" -> R.string.download_error_storage;
            case "size" -> R.string.download_error_size;
            case "source" -> R.string.download_error_source;
            case "timeout" -> R.string.download_error_timeout;
            case "offline" -> R.string.download_error_offline;
            case "resolver" -> R.string.download_error_resolver;
            case "auth" -> R.string.sc_download_requires_auth;
            case "disabled" -> R.string.sc_download_disabled;
            case "interrupted" -> R.string.download_error_interrupted;
            case "missing" -> R.string.download_missing_file;
            case "http" -> R.string.download_error_http;
            case "cancelled" -> 0;
            default -> R.string.download_error_network;
        };
    }

    static String size(Context context, long bytes) {
        return bytes < 0 ? context.getString(R.string.download_size_unknown) : Formatter.formatFileSize(context, bytes);
    }

    static void showMp3Info(AppCompatActivity host, com.example.nghenhac.domain.model.MusicTrack track,
                            com.example.nghenhac.data.local.LocalFileInfo file) {
        MusicApplication.from(host).libraryWorker.execute(() -> {
            Uri uri = Uri.parse(track.sourceUri);
            var lines = new java.util.ArrayList<String>();
            if (file != null) {
                if (file.name() != null) lines.add(file.name());
                lines.add("audio/mpeg");
                lines.add(size(host, file.size()));
            }
            if (track.durationMs != null) lines.add(com.example.nghenhac.ui.Ui.time(host, track.durationMs));
            var extractor = new android.media.MediaExtractor();
            try {
                extractor.setDataSource(host, uri, null);
                for (int i = 0; i < extractor.getTrackCount(); i++) {
                    var format = extractor.getTrackFormat(i);
                    if (!"audio/mpeg".equals(format.getString(android.media.MediaFormat.KEY_MIME))) continue;
                    lines.add(host.getString(R.string.download_audio_spec,
                            format.getInteger(android.media.MediaFormat.KEY_SAMPLE_RATE),
                            format.getInteger(android.media.MediaFormat.KEY_CHANNEL_COUNT)));
                    break;
                }
            } catch (java.io.IOException | RuntimeException ignored) {}
            finally { extractor.release(); }
            var metadata = new android.media.MediaMetadataRetriever();
            try {
                metadata.setDataSource(host, uri);
                String bitrate = metadata.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITRATE);
                if (bitrate != null) lines.add(host.getString(R.string.download_audio_bitrate,
                        Math.round(Long.parseLong(bitrate) / 1000.0)));
            } catch (RuntimeException ignored) {}
            finally {
                try { metadata.release(); }
                catch (java.io.IOException | RuntimeException ignored) {}
            }
            host.runOnUiThread(() -> {
                if (host.isFinishing() || host.isDestroyed()) return;
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(host)
                        .setTitle(R.string.download_mp3_info).setMessage(String.join("\n", lines))
                        .setPositiveButton(android.R.string.ok, null).show();
            });
        });
    }
}

