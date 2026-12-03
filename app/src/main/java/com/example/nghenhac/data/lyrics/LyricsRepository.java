package com.example.nghenhac.data.lyrics;

import android.content.Context;
import android.net.Uri;
import android.util.AtomicFile;
import androidx.core.content.ContextCompat;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public final class LyricsRepository {
    public interface Operation { LyricsDocument run() throws IOException, JSONException; }
    public interface Result { void accept(LyricsDocument document, boolean error); }

    private static final Executor IO = Executors.newSingleThreadExecutor();
    private final Context context;
    private final File folder;

    public LyricsRepository(Context context) {
        this.context = context.getApplicationContext();
        // TASK 19A: lyrics and offsets are personal; Guest keeps the original "lyrics" folder.
        folder = new File(this.context.getFilesDir(), com.example.nghenhac.app.MusicApplication.from(this.context)
                .account.scope().folder("lyrics"));
    }

    public void execute(Operation operation, Result result) {
        IO.execute(() -> {
            LyricsDocument document = null;
            boolean error = false;
            try { document = operation.run(); }
            catch (IOException | JSONException | RuntimeException ignored) { error = true; }
            LyricsDocument value = document;
            boolean failed = error;
            ContextCompat.getMainExecutor(context).execute(() -> result.accept(value, failed));
        });
    }

    public LyricsDocument load(String key) throws IOException, JSONException {
        byte[] raw;
        AtomicFile file = file(key);
        try { raw = file.readFully(); }
        catch (FileNotFoundException e) {
            if (file.getBaseFile().exists()) throw e;
            return null;
        }
        JSONObject data = new JSONObject(new String(raw, StandardCharsets.UTF_8));
        if (!key.equals(data.getString("trackKey"))) throw new IOException("Lyrics track mismatch");
        return LyricsParser.parse(data.getString("content"), LyricsDocument.Format.valueOf(data.getString("format")),
                LyricsDocument.Source.valueOf(data.getString("source")), data.getInt("userOffsetMs"),
                data.getLong("updatedAt"));
    }

    public LyricsDocument importFile(String key, Uri uri, LyricsDocument.Format format) throws IOException, JSONException {
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            if (stream == null) throw new IOException("Cannot open lyrics");
            return save(key, LyricsParser.read(stream), format, LyricsDocument.Source.FILE);
        }
    }

    public LyricsDocument save(String key, String content, LyricsDocument.Format format, LyricsDocument.Source source)
            throws IOException, JSONException {
        LyricsDocument value = LyricsParser.parse(content, format, source, 0, System.currentTimeMillis());
        return write(key, value);
    }

    public LyricsDocument adjust(String key, Integer delta) throws IOException, JSONException {
        LyricsDocument current = load(key);
        if (current == null || !current.synced()) return current;
        int offset = delta == null ? 0 : Math.max(-LyricsParser.MAX_OFFSET,
                Math.min(LyricsParser.MAX_OFFSET, current.userOffsetMs + delta));
        return write(key, current.withOffset(offset, System.currentTimeMillis()));
    }

    public LyricsDocument delete(String key) throws IOException {
        AtomicFile file = file(key);
        file.delete();
        if (file.getBaseFile().exists()) throw new IOException("Cannot delete lyrics");
        return null;
    }

    private LyricsDocument write(String key, LyricsDocument value) throws IOException, JSONException {
        JSONObject data = new JSONObject().put("trackKey", key).put("content", value.content)
                .put("format", value.format.name()).put("source", value.source.name())
                .put("userOffsetMs", value.userOffsetMs).put("updatedAt", value.updatedAt);
        AtomicFile file = file(key);
        FileOutputStream output = file.startWrite();
        try {
            output.write(data.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(output);
        } catch (IOException | RuntimeException e) {
            file.failWrite(output);
            throw e;
        }
        return value;
    }

    static String fileName(String key) {
        byte[] digest;
        try { digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8)); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        StringBuilder name = new StringBuilder(69);
        for (byte value : digest) {
            name.append(Character.forDigit((value >>> 4) & 15, 16));
            name.append(Character.forDigit(value & 15, 16));
        }
        return name.append(".json").toString();
    }

    private AtomicFile file(String key) { return new AtomicFile(new File(folder, fileName(key))); }
}
