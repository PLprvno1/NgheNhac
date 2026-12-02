package com.example.nghenhac;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class TestAudioFixture {
    private TestAudioFixture() {}

    public static Uri create(Context context, String title, String directory, int seconds, int hz) throws IOException {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Audio.Media.DISPLAY_NAME, title + ".wav");
        values.put(MediaStore.Audio.Media.TITLE, title);
        values.put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav");
        values.put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/" + directory);
        var resolver = context.getContentResolver();
        Uri uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IOException("Could not create test tone");
        try {
            int rate = 16000;
            int samples = rate * seconds;
            int bytes = samples * 2;
            var audio = ByteBuffer.allocate(bytes + 44).order(ByteOrder.LITTLE_ENDIAN);
            audio.putInt(0x46464952).putInt(bytes + 36).putInt(0x45564157).putInt(0x20746d66).putInt(16)
                    .putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2)
                    .putShort((short) 2).putShort((short) 16).putInt(0x61746164).putInt(bytes);
            for (int i = 0; i < samples; i++) audio.putShort((short) (Math.sin(2 * Math.PI * hz * i / rate) * 2000));
            try (var stream = resolver.openOutputStream(uri)) {
                if (stream == null) throw new IOException("Could not write test tone");
                stream.write(audio.array());
            }
            return uri;
        } catch (IOException | RuntimeException error) {
            resolver.delete(uri, null, null);
            throw error;
        }
    }
}
