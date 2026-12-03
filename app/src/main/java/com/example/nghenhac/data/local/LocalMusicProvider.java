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
        return scan(null);
    }

    public List<MusicTrack> scan(android.os.CancellationSignal signal) {
        var audio = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] columns = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.DISPLAY_NAME,
                Build.VERSION.SDK_INT >= 29 ? MediaStore.MediaColumns.VOLUME_NAME : MediaStore.Audio.Media._ID};
        List<MusicTrack> tracks = new ArrayList<>();
        String visible = Build.VERSION.SDK_INT >= 29 ? MediaStore.Audio.Media.IS_PENDING + "=0" : null;
        try (Cursor cursor = context.getContentResolver().query(audio, columns, visible, null, null, signal)) {
            while (cursor != null && cursor.moveToNext()) {
                if (signal != null) signal.throwIfCanceled();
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

    /**
     * TASK16: folder and date-added for every visible MediaStore audio file, keyed exactly like
     * {@link #track}'s sourceUri. One bulk query; imported SAF documents are absent (shown as an unknown folder).
     */
    public java.util.Map<String, LibraryFacts> facts() {
        var audio = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        boolean modern = Build.VERSION.SDK_INT >= 29;
        String[] columns = {MediaStore.Audio.Media._ID,
                modern ? MediaStore.MediaColumns.VOLUME_NAME : MediaStore.Audio.Media._ID,
                modern ? MediaStore.MediaColumns.RELATIVE_PATH : MediaStore.MediaColumns.DATA,
                MediaStore.Audio.Media.DATE_ADDED};
        var out = new java.util.HashMap<String, LibraryFacts>();
        String visible = modern ? MediaStore.Audio.Media.IS_PENDING + "=0" : null;
        try (Cursor cursor = context.getContentResolver().query(audio, columns, visible, null, null)) {
            while (cursor != null && cursor.moveToNext()) {
                Uri collection = modern && cursor.getString(1) != null
                        ? MediaStore.Audio.Media.getContentUri(cursor.getString(1)) : audio;
                Uri uri = ContentUris.withAppendedId(collection, cursor.getLong(0));
                out.put(uri.normalizeScheme().toString(), new LibraryFacts(folder(cursor.getString(2), modern),
                        cursor.isNull(3) ? 0 : cursor.getLong(3) * 1000));
            }
        } catch (SecurityException ignored) {
            // Without media permission only imported documents are listed; they have no MediaStore facts.
        }
        return out;
    }

    static String folder(String value, boolean relative) {
        if (value == null || value.isEmpty()) return "";
        String path = value.replace('\\', '/');
        if (!relative) {
            int slash = path.lastIndexOf('/');
            path = slash <= 0 ? "" : path.substring(0, slash);
            // Strip the storage volume root (e.g. /storage/emulated/0/ or /storage/XXXX-XXXX/).
            path = path.replaceFirst("^/storage/(?:emulated/\\d+|[^/]+)/", "");
        }
        while (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        return path;
    }

    public MusicTrack importDocument(Uri uri) throws IOException {
        context.getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return readDocument(uri);
    }

    public MusicTrack readDocument(Uri uri) throws IOException {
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

    public int readTree(Uri tree, java.util.function.Consumer<MusicTrack> receiver) throws IOException {
        context.getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        var resolver = context.getContentResolver();
        var pending = new java.util.ArrayDeque<String>();
        var visited = new java.util.HashSet<String>();
        pending.push(android.provider.DocumentsContract.getTreeDocumentId(tree));
        int imported = 0;
        while (!pending.isEmpty()) {
            String id = pending.pop();
            if (!visited.add(id)) continue;
            var children = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(tree, id);
            try (Cursor rows = resolver.query(children, new String[]{
                    android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
                while (rows != null && rows.moveToNext()) {
                    String child = rows.getString(0), mime = rows.getString(1);
                    if (android.provider.DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) pending.push(child);
                    else if (mime != null && (mime.startsWith("audio/") || mime.equals("application/ogg"))) {
                        Uri document = android.provider.DocumentsContract.buildDocumentUriUsingTree(tree, child);
                        try {
                            receiver.accept(readDocument(document));
                            imported++;
                        } catch (IOException | SecurityException ignored) {}
                    }
                }
            }
        }
        return imported;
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
        return new MusicTrack(new TrackKey(MusicSource.LOCAL, row.uri), known(row.title), known(row.artist),
                known(row.album), known(row.artwork), row.durationMs != null && row.durationMs > 0
                ? row.durationMs : null, row.uri, MusicTrack.Availability.AVAILABLE);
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
