package com.example.nghenhac.data.local;

import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.system.ErrnoException;
import android.system.Os;
import android.system.StructStat;

import com.example.nghenhac.data.database.LocalTrackEntity;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class LocalMusicProvider {
    private final Context context;

    public LocalMusicProvider(Context context) {
        this.context = context.getApplicationContext();
    }

    public List<MusicTrack> scan() {
        var audio = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] columns = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.DISPLAY_NAME,
                Build.VERSION.SDK_INT >= 29 ? MediaStore.MediaColumns.VOLUME_NAME : MediaStore.Audio.Media._ID};
        List<MusicTrack> tracks = new ArrayList<>();
        try (Cursor cursor = context.getContentResolver().query(audio, columns, null, null, null)) {
            while (cursor != null && cursor.moveToNext()) {
                Uri collection = Build.VERSION.SDK_INT >= 29 && cursor.getString(6) != null
                        ? MediaStore.Audio.Media.getContentUri(cursor.getString(6)) : audio;
                Uri uri = ContentUris.withAppendedId(collection, cursor.getLong(0));
                tracks.add(track(uri, firstKnown(cursor.getString(1), cursor.getString(5)),
                        known(cursor.getString(2)), known(cursor.getString(3)),
                        cursor.getLong(4) > 0 ? cursor.getLong(4) : null));
            }
        } catch (SecurityException ignored) {
            // The explicitly imported SAF library remains accessible without MediaStore permission.
        }
        return tracks;
    }

    public MusicTrack importDocument(Uri uri) throws IOException {
        context.getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (!isReadable(uri)) throw new IOException("Document unavailable");

        String name = null;
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) name = known(cursor.getString(0));
        }
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, uri);
            return track(uri, firstKnown(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE), name),
                    known(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)),
                    known(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)),
                    duration(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)));
        } catch (RuntimeException e) {
            throw new IOException("Cannot read audio metadata", e);
        } finally {
            closeRetriever(retriever);
        }
    }

    public boolean isReadable(Uri uri) {
        try (AssetFileDescriptor file = context.getContentResolver().openAssetFileDescriptor(uri, "r")) {
            return file != null;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    public Uri mediaAlias(Uri document) {
        if (Build.VERSION.SDK_INT < 29) return null;
        try {
            return MediaStore.getMediaUri(context, document);
        } catch (IllegalArgumentException | SecurityException ignored) {
            return null;
        }
    }

    public boolean sameFile(Uri first, Uri second) {
        try (ParcelFileDescriptor left = context.getContentResolver().openFileDescriptor(first, "r");
             ParcelFileDescriptor right = context.getContentResolver().openFileDescriptor(second, "r")) {
            if (left == null || right == null) return false;
            StructStat a = Os.fstat(left.getFileDescriptor());
            StructStat b = Os.fstat(right.getFileDescriptor());
            return a.st_dev == b.st_dev && a.st_ino != 0 && a.st_ino == b.st_ino;
        } catch (IOException | ErrnoException | SecurityException ignored) {
            return false;
        }
    }

    public static byte[] embeddedArtwork(Context context, Uri uri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, uri);
            return retriever.getEmbeddedPicture();
        } catch (RuntimeException e) {
            return null;
        } finally {
            closeRetriever(retriever);
        }
    }

    private static void closeRetriever(MediaMetadataRetriever retriever) {
        try {
            retriever.release();
        } catch (Exception ignored) {
            // Metadata extraction is already complete.
        }
    }

    public static MusicTrack track(Uri uri, String title, String artist, String album, Long duration) {
        String id = uri.normalizeScheme().toString();
        return new MusicTrack(new TrackKey(MusicSource.LOCAL, id), title, artist, album, null, duration,
                id, MusicTrack.Availability.AVAILABLE);
    }

    public static LocalTrackEntity stored(MusicTrack track, boolean imported) {
        if (track.key.source != MusicSource.LOCAL) throw new IllegalArgumentException("Expected local track");
        LocalTrackEntity row = new LocalTrackEntity();
        row.trackKey = track.key.storageKey();
        row.uri = track.sourceUri;
        row.title = track.title == null ? "" : track.title;
        row.artist = track.artistOrChannel;
        row.album = track.album;
        row.artwork = track.artwork;
        row.durationMs = track.durationMs;
        row.imported = imported;
        return row;
    }

    public static MusicTrack restored(LocalTrackEntity row) {
        return new MusicTrack(new TrackKey(MusicSource.LOCAL, row.uri), known(row.title), row.artist, row.album,
                row.artwork, row.durationMs, row.uri, MusicTrack.Availability.AVAILABLE);
    }

    private static String firstKnown(String first, String second) {
        String value = known(first);
        return value == null ? known(second) : value;
    }

    private static String known(String value) {
        return value == null || value.trim().isEmpty() || "<unknown>".equalsIgnoreCase(value) ? null : value;
    }

    private static Long duration(String value) {
        try {
            long duration = Long.parseLong(value);
            return duration > 0 ? duration : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
