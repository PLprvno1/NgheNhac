package com.example.nghenhac.data.download;

import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task07BConversionTest {
    private final MusicApplication app = MusicApplication.from(
            InstrumentationRegistry.getInstrumentation().getTargetContext());

    @Test public void nativeEncoderConsumesWavAacFlacAndVorbis() throws Exception {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task07bFixtures")));
        for (String extension : new String[]{"wav", "m4a", "flac", "ogg"}) {
            File input = fixture(extension);
            File output = File.createTempFile("encoder07b", ".mp3", app.getCacheDir());
            try {
                var task = new DownloadTask();
                task.title = "Task07B " + extension;
                new AudioConverter().convert(input, output, task, () -> false, (position, total) -> {});
                new DownloadFileStore(app).validate(output, task);
                assertTrue(extension, task.durationMs >= 2900 && task.durationMs <= 3300);
                assertTrue(extension, output.length() > 70_000 && output.length() < 81_000);
                MediaExtractor extractor = new MediaExtractor();
                try {
                    extractor.setDataSource(output.getPath());
                    var format = extractor.getTrackFormat(0);
                    assertEquals(extension, "audio/mpeg", format.getString(MediaFormat.KEY_MIME));
                    assertEquals(extension, 44100, format.getInteger(MediaFormat.KEY_SAMPLE_RATE));
                    assertEquals(extension, 2, format.getInteger(MediaFormat.KEY_CHANNEL_COUNT));
                } finally { extractor.release(); }
                Log.i("Task07B", extension + " -> MP3 " + output.length() + " bytes, " + task.durationMs + " ms, 44100 Hz, 2ch");
            } finally { input.delete(); output.delete(); }
        }
    }

    @Test public void incompleteOrInvalidInputCannotComplete() throws Exception {
        File input = File.createTempFile("bad07b", ".input", app.getCacheDir());
        File output = File.createTempFile("bad07b", ".mp3", app.getCacheDir());
        try {
            var converter = new AudioConverter();
            var error = assertThrows(AudioDownloadClient.Failure.class,
                    () -> converter.convert(input, output, new DownloadTask(), () -> false, (a, b) -> {}));
            assertEquals("format", error.code);
            try (var writable = new FileOutputStream(input)) { writable.write(new byte[]{0, 1, 2, 3, 4}); }
            error = assertThrows(AudioDownloadClient.Failure.class,
                    () -> converter.convert(input, output, new DownloadTask(), () -> false, (a, b) -> {}));
            assertEquals("format", error.code);
            assertEquals(0, output.length());
        } finally { input.delete(); output.delete(); }
    }

    @Test public void cancelDuringEncodingPreservesSource() throws Exception {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task07bFixtures")));
        File input = fixture("wav");
        File output = File.createTempFile("cancel07b", ".mp3", app.getCacheDir());
        try {
            var cancel = new AtomicBoolean();
            long originalBytes = input.length();
            var error = assertThrows(AudioDownloadClient.Failure.class, () ->
                    new AudioConverter().convert(input, output, new DownloadTask(), cancel::get,
                            (position, total) -> { if (position > 100000) cancel.set(true); }));
            assertEquals("cancelled", error.code);
            assertEquals(originalBytes, input.length());
            Log.i("Task07B", "Decoder progress triggered cancellation in the middle of real WAV encoding");
        } finally { input.delete(); output.delete(); }
    }

    private File fixture(String extension) throws IOException {
        var track = app.repository.localTracks().stream().filter(row -> row.title != null
                && row.title.equalsIgnoreCase("07B Fixture " + extension)).findFirst().orElse(null);
        if (track == null) {
            track = app.repository.localTracks().stream().filter(row -> row.title != null
                    && row.title.equalsIgnoreCase("07B-Fixture-" + extension)).findFirst().orElseThrow();
        }
        File file = File.createTempFile("fixture07b", "." + extension, app.getCacheDir());
        try (var source = app.getContentResolver().openInputStream(Uri.parse(track.sourceUri));
             var target = new FileOutputStream(file)) {
            byte[] bytes = new byte[16384];
            for (int count; (count = source.read(bytes)) != -1;) target.write(bytes, 0, count);
        }
        return file;
    }
}

