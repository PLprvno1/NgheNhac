package com.example.nghenhac.data.download;

import android.content.Context;
import android.net.Uri;

import com.example.nghenhac.playback.soundcloud.SoundCloudEmbedClient;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.function.BooleanSupplier;

import javax.net.ssl.HttpsURLConnection;

/**
 * TASK15A: app-private cover for a completed download whose audio has no embedded picture (the artist's original
 * MP3 is kept byte-identical). Stored as files/download-artwork/&lt;taskId&gt;; no Room schema change.
 */
public final class DownloadArtwork {
    static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final String DIRECTORY = "download-artwork";

    private DownloadArtwork() {}

    static File file(Context context, String taskId) {
        return new File(new File(context.getFilesDir(), DIRECTORY), taskId);
    }

    /** file:// URI of the stored cover, or null. */
    static String uri(Context context, String taskId) {
        File file = file(context, taskId);
        return file.isFile() && file.length() > 0 ? Uri.fromFile(file).toString() : null;
    }

    /** True only for a file directly inside this app's download-artwork directory. */
    public static boolean owns(Context context, String value) {
        if (value == null || !value.startsWith("file:")) return false;
        try {
            File file = new File(Uri.parse(value).getPath()).getCanonicalFile();
            File directory = new File(context.getFilesDir(), DIRECTORY).getCanonicalFile();
            return directory.equals(file.getParentFile()) && file.isFile();
        } catch (IOException | RuntimeException invalid) {
            return false;
        }
    }

    public static byte[] read(Context context, String value) {
        if (!owns(context, value)) return null;
        File file = new File(Uri.parse(value).getPath());
        if (file.length() > MAX_BYTES) return null;
        try (var input = new java.io.FileInputStream(file)) {
            return readLimited(input);
        } catch (IOException missing) {
            return null;
        }
    }

    /** Best effort: a missing cover never fails a valid audio download. */
    static void fetch(Context context, String taskId, String address, BooleanSupplier cancelled) {
        if (!SoundCloudEmbedClient.isThumbnail(address) || cancelled.getAsBoolean()) return;
        File target = file(context, taskId);
        File partial = new File(target.getParentFile(), taskId + ".part");
        HttpsURLConnection connection = null;
        try {
            if (!target.getParentFile().isDirectory() && !target.getParentFile().mkdirs()) return;
            connection = (HttpsURLConnection) new URL(address).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(8_000);
            connection.setReadTimeout(8_000);
            connection.setUseCaches(false);
            if (connection.getResponseCode() != 200) return;
            byte[] image;
            try (var input = connection.getInputStream()) { image = readLimited(input); }
            if (image == null || !picture(image) || cancelled.getAsBoolean()) return;
            try (var out = new FileOutputStream(partial)) {
                out.write(image);
                out.getFD().sync();
            }
            if (!partial.renameTo(target)) partial.delete();
        } catch (IOException | RuntimeException unavailable) {
            partial.delete();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    static void delete(Context context, String taskId) {
        File file = file(context, taskId);
        if (file.isFile()) file.delete();
    }

    static boolean picture(byte[] bytes) {
        boolean jpeg = bytes.length >= 3 && (bytes[0] & 255) == 0xFF && (bytes[1] & 255) == 0xD8 && (bytes[2] & 255) == 0xFF;
        boolean png = bytes.length >= 8 && (bytes[0] & 255) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
        return jpeg || png;
    }

    private static byte[] readLimited(java.io.InputStream input) throws IOException {
        var bytes = new ByteArrayOutputStream();
        byte[] block = new byte[16 * 1024];
        for (int count; (count = input.read(block)) != -1;) {
            if (bytes.size() + count > MAX_BYTES) return null;
            bytes.write(block, 0, count);
        }
        return bytes.toByteArray();
    }
}
