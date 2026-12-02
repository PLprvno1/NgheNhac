package com.example.nghenhac.data.download;

import android.content.ContentValues;
import android.content.Context;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.function.BooleanSupplier;

final class DownloadFileStore {
    static final String ROOT = "Music/NgheNhac/";
    static final String MIME = "audio/mpeg";
    private final Context context;

    DownloadFileStore(Context context) { this.context = context; }

    void validate(File file, DownloadTask task) throws IOException {
        try (var data = new FileInputStream(file)) {
            int first = data.read(), second = data.read(), third = data.read();
            boolean id3 = first == 'I' && second == 'D' && third == '3';
            boolean frame = first == 255 && second >= 0 && (second & 0xe0) == 0xe0;
            if (!id3 && !frame) throw new AudioDownloadClient.Failure("format");
        }
        var extractor = new MediaExtractor();
        try {
            extractor.setDataSource(file.getAbsolutePath());
            int mp3 = -1;
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                String mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
                if (mp3 < 0 && MIME.equals(mime)) mp3 = i;
                else if (mime == null || !mime.startsWith("image/")) throw new AudioDownloadClient.Failure("format");
            }
            if (mp3 < 0) throw new AudioDownloadClient.Failure("format");
            extractor.selectTrack(mp3);
            if (extractor.getSampleTime() < 0) throw new AudioDownloadClient.Failure("format");
        } catch (IOException | IllegalArgumentException failure) { throw new AudioDownloadClient.Failure("format"); }
        finally { extractor.release(); }

        var tags = new MediaMetadataRetriever();
        try {
            tags.setDataSource(file.getAbsolutePath());
            task.durationMs = Long.parseLong(tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            if (task.durationMs <= 0) throw new AudioDownloadClient.Failure("format");
            String title = sanitizeTag(tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE));
            if (title != null) task.title = title;
            String artist=sanitizeTag(tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST));
            String album=sanitizeTag(tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM));
            if(artist!=null)task.artist=artist;
            if(album!=null)task.album=album;
            task.mime = MIME;
        } catch (RuntimeException failure) { throw new AudioDownloadClient.Failure("format"); }
        finally { tags.release(); }
    }

    Uri reserve(DownloadTask task) throws IOException {
        String stem=DownloadNames.stem(task.title);
        // Preserves save_audio's collision-safe publication, using explicit MediaStore identity.
        String name = stem + " [" + task.id.substring(0, 8) + "].mp3";
        if (Build.VERSION.SDK_INT >= 29) {
            var values = new ContentValues();
            values.put(MediaStore.Audio.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Audio.Media.MIME_TYPE, MIME);
            values.put(MediaStore.Audio.Media.RELATIVE_PATH, ROOT);
            values.put(MediaStore.Audio.Media.IS_PENDING, 1);
            values.put(MediaStore.Audio.Media.TITLE,task.title);
            if(task.artist!=null)values.put(MediaStore.Audio.Media.ARTIST,task.artist);
            if(task.album!=null)values.put(MediaStore.Audio.Media.ALBUM,task.album);
            Uri result = context.getContentResolver().insert(
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values);
            if (result == null) throw new AudioDownloadClient.Failure("storage");
            return result;
        }
        return FileProvider.getUriForFile(context, context.getPackageName() + ".downloadfiles", legacy(task));
    }

    private File legacy(DownloadTask task) throws IOException {
        File root = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC);
        if (root == null) root = new File(context.getFilesDir(), "Music");
        var dir = new File(root, "NgheNhac");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new AudioDownloadClient.Failure("storage");
        return new File(dir, task.id + ".mp3");
    }

    void write(File source, Uri uri, DownloadTask task, BooleanSupplier cancel) throws IOException {
        if (Build.VERSION.SDK_INT < 29) {
            File target = legacy(task), stage = new File(target.getParentFile(), target.getName() + ".part");
            try {
                try (var output = new java.io.FileOutputStream(stage)) { copy(source, output, cancel); output.getFD().sync(); }
                AudioDownloadClient.check(cancel);
                if (target.exists() || !stage.renameTo(target)) throw new AudioDownloadClient.Failure("storage");
            } finally { if (stage.isFile()) stage.delete(); }
            return;
        }
        try (var output = context.getContentResolver().openOutputStream(uri, "w")) {
            if (output == null) throw new AudioDownloadClient.Failure("storage");
            copy(source, output, cancel);
        }
    }

    void publish(Uri uri) throws IOException {
        if (Build.VERSION.SDK_INT < 29) return;
        var values = new ContentValues();
        values.put(MediaStore.Audio.Media.IS_PENDING, 0);
        if (context.getContentResolver().update(uri, values, null, null) != 1)
            throw new AudioDownloadClient.Failure("storage");
    }

    boolean published(DownloadTask task) {
        if (task.localUri == null || task.bytes <= 0) return false;
        Uri uri = Uri.parse(task.localUri);
        try {
            if (Build.VERSION.SDK_INT >= 29 && MediaStore.AUTHORITY.equals(uri.getAuthority())) {
                try (var rows = context.getContentResolver().query(uri, new String[]{
                        MediaStore.Audio.Media.IS_PENDING, MediaStore.Audio.Media.SIZE}, null, null, null)) {
                    if (rows == null || !rows.moveToFirst() || rows.getInt(0) != 0 || rows.getLong(1) != task.bytes) return false;
                }
            }
            try (var file = context.getContentResolver().openAssetFileDescriptor(uri, "r")) {
                if (file == null || file.getLength() >= 0 && file.getLength() != task.bytes) return false;
            }
            // Size and an open descriptor alone do not prove that the output is still audio.
            var extractor = new MediaExtractor();
            try {
                extractor.setDataSource(context, uri, null);
                for (int i = 0; i < extractor.getTrackCount(); i++) {
                    if (!MIME.equals(extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME))) continue;
                    extractor.selectTrack(i);
                    return extractor.getSampleTime() >= 0;
                }
                return false;
            } finally { extractor.release(); }
        } catch (IOException | RuntimeException failure) { return false; }
    }

    boolean delete(String address) {
        if (address == null) return true;
        Uri uri = Uri.parse(address);
        try {
            context.getContentResolver().delete(uri, null, null);
            try (var file = context.getContentResolver().openAssetFileDescriptor(uri, "r")) {
                return file == null;
            } catch (java.io.FileNotFoundException missing) { return true; }
        } catch (IOException | RuntimeException failure) { return false; }
    }

    private static void copy(File from, java.io.OutputStream output, BooleanSupplier cancel) throws IOException {
        try (var input = new FileInputStream(from)) {
            byte[] bytes = new byte[64 * 1024];
            for (int size; (size = input.read(bytes)) != -1;) {
                AudioDownloadClient.check(cancel);
                output.write(bytes, 0, size);
            }
        }
    }

    private static String sanitizeTag(String value) {
        if (value == null) return null;
        String clean = value.replaceAll("\\p{Cntrl}", " ").trim();
        return clean.isEmpty() ? null : clean.substring(0, Math.min(180, clean.length()));
    }
}

