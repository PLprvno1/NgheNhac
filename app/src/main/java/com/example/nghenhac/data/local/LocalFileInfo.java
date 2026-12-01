package com.example.nghenhac.data.local;

import android.content.Context;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.OpenableColumns;

import java.io.IOException;
import java.util.Locale;

public record LocalFileInfo(String name, String mime, long size, long addedAt, boolean alert) {
    public static LocalFileInfo read(Context context, String locator) {
        var resolver = context.getContentResolver();
        Uri uri = Uri.parse(locator);
        long bytes = -1, added = 0;
        boolean alert = false;
        String name = uri.getLastPathSegment(), mime = null;
        boolean media = MediaStore.AUTHORITY.equals(uri.getAuthority());
        try {
            mime = resolver.getType(uri);
            String[] columns = media ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE,
                    MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.IS_RINGTONE,
                    MediaStore.Audio.Media.IS_ALARM, MediaStore.Audio.Media.IS_NOTIFICATION}
                    : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
            try (var row = resolver.query(uri, columns, null, null, null)) {
                if (row != null && row.moveToFirst()) {
                    if (!row.isNull(0)) name = row.getString(0);
                    if (!row.isNull(1)) bytes = row.getLong(1);
                    if (media) {
                        added = row.getLong(2) * 1000;
                        alert = row.getInt(3) > 0 || row.getInt(4) > 0 || row.getInt(5) > 0;
                    }
                }
            }
            if (bytes < 0) {
                try (var file = resolver.openAssetFileDescriptor(uri, "r")) {
                    if (file != null) bytes = file.getLength();
                }
            }
        } catch (IOException | RuntimeException ignored) {}
        return new LocalFileInfo(name, mime, bytes, added, alert);
    }

    public String format() {
        if ("audio/mpeg".equals(mime) || "audio/mp3".equals(mime)) return "MP3";
        if (name != null) {
            int dot = name.lastIndexOf('.');
            if (dot >= 0 && name.length() - dot <= 8) return name.substring(dot + 1).toUpperCase(Locale.ROOT);
        }
        return switch (mime == null ? "" : mime) {
            case "audio/mp4" -> "M4A";
            case "audio/aac" -> "AAC";
            case "audio/ogg", "application/ogg" -> "OGG";
            case "audio/opus" -> "OPUS";
            case "audio/flac" -> "FLAC";
            case "audio/wav", "audio/x-wav" -> "WAV";
            default -> "";
        };
    }
}

