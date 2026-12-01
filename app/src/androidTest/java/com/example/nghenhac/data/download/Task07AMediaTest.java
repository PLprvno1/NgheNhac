package com.example.nghenhac.data.download;

import android.net.Uri;
import android.os.SystemClock;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.MusicDatabase;
import com.example.nghenhac.data.local.LocalMusicProvider;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task07AMediaTest {
    @Test public void interruptedTaskRecoversWithoutRetryAndDeletesItsStage() throws Exception {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        var room = Room.inMemoryDatabaseBuilder(context, MusicDatabase.class).build();
        var cache = new File(context.getCacheDir(), "task07a-recovery-" + java.util.UUID.randomUUID());
        assertTrue(cache.mkdirs());
        var task = new DownloadTask();
        task.id = "interrupted-download";
        task.sourceKey = "LICENSED:recovery-fixture";
        task.title = "Interrupted fixture";
        task.state = DownloadTask.DOWNLOADING;
        task.bytes = 9;
        task.attempts = 1;
        var stage = new File(cache, task.id + ".part");
        try {
            assertTrue(stage.createNewFile());
            room.downloads().insert(task);
            new DownloadRepository(context, room.downloads(), cache);
            long end = SystemClock.elapsedRealtime() + 3000;
            DownloadTask row;
            do {
                row = room.downloads().byId(task.id);
                if (DownloadTask.FAILED.equals(row.state) && !stage.exists()) break;
                SystemClock.sleep(40);
            } while (SystemClock.elapsedRealtime() < end);
            assertEquals(DownloadTask.FAILED, row.state);
            assertEquals("interrupted", row.failure);
            assertEquals(1, row.attempts);
            assertNull(row.localUri);
            assertFalse(stage.exists());
        } finally {
            room.close();
            stage.delete();
            cache.delete();
        }
    }

    @Test public void validatesRealPublishedMp3AndRejectsRenamedWav() throws Exception {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task07aDownload")));
        var app = MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
        var dao = app.database.downloads();
        var task = dao.bySource("LICENSED:bwv846");
        assertNotNull(task);
        assertEquals(DownloadTask.COMPLETED, task.state);
        assertEquals(4_028_703L, task.bytes);
        var store = new DownloadFileStore(app);
        assertTrue(store.published(task));
        var offline = app.downloads.asLocal(task);
        assertNotNull(offline);
        assertEquals(task.trackKey, offline.key.storageKey());
        assertEquals(1, app.repository.localTracks().stream().filter(track -> track.key.equals(offline.key)).count());
        var sample = app.downloads.resolver.sample();
        assertEquals(sample, app.downloads.resolver.independentFile(sample.url()));
        assertNull(app.downloads.resolver.resolve("YOUTUBE:dQw4w9WgXcQ"));
        assertNull(app.downloads.resolver.resolve("SOUNDCLOUD:https://soundcloud.com/example/example"));

        File copy = File.createTempFile("task07a", ".mp3", app.getCacheDir());
        try {
            write(app, task.localUri, copy);
            var measured = new DownloadTask();
            store.validate(copy, measured);
            assertEquals("audio/mpeg", measured.mime);
            assertTrue(measured.durationMs > 240_000);

            var wav = new LocalMusicProvider(app).scan().stream().filter(track -> "07-Signal-Test".equals(track.title))
                    .findFirst().orElseThrow();
            write(app, wav.sourceUri, copy);
            var error = assertThrows(AudioDownloadClient.Failure.class, () -> store.validate(copy, new DownloadTask()));
            assertEquals("format", error.code);
        } finally { copy.delete(); }
    }

    private static void write(MusicApplication app, String path, File to) throws java.io.IOException {
        try (var input = app.getContentResolver().openInputStream(Uri.parse(path)); var output = new FileOutputStream(to)) {
            if (input == null) throw new java.io.IOException("Missing fixture");
            byte[] block = new byte[65536];
            for (int size; (size = input.read(block)) >= 0;) output.write(block, 0, size);
        }
    }
}

