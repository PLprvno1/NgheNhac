package com.example.nghenhac.data.download;

import java.io.IOException;
import java.io.OutputStream;

@androidx.annotation.Keep
final class Mp3Encoder implements AutoCloseable {
    static final int BITRATE = 192;
    private static final int FRAMES = 4096;
    private final int channels;
    private final byte[] buffer = new byte[FRAMES * 2 + 7200];
    private final short[] samples;
    private long handle;

    private static final class Library {
        static { System.loadLibrary("nghenhac_encoder"); }
        static void load() {}
    }

    Mp3Encoder(int rate, int channels) throws IOException {
        if (rate < 8000 || rate > 192000 || (channels != 1 && channels != 2))
            throw new AudioDownloadClient.Failure("pcm");
        this.channels = channels;
        samples = new short[FRAMES * channels];
        try {
            Library.load();
            handle = open(rate, channels, BITRATE);
        } catch (LinkageError error) { throw new AudioDownloadClient.Failure("encoder"); }
        if (handle == 0) throw new AudioDownloadClient.Failure("encoder");
    }

    short[] samples() { return samples; }

    void write(int count, OutputStream out) throws IOException {
        if (count <= 0 || count > samples.length || count % channels != 0)
            throw new AudioDownloadClient.Failure("pcm");
        writeResult(encode(handle, samples, count / channels, buffer), out);
    }

    /** Encode from a caller-owned block (same size contract as {@link #samples()}), for the encoder thread. */
    void write(short[] block, int count, OutputStream out) throws IOException {
        if (block == null || block.length < samples.length || count <= 0 || count > samples.length || count % channels != 0)
            throw new AudioDownloadClient.Failure("pcm");
        writeResult(encode(handle, block, count / channels, buffer), out);
    }

    int blockSize() { return samples.length; }

    void finish(OutputStream out) throws IOException { writeResult(flush(handle, buffer), out); }

    private void writeResult(int length, OutputStream out) throws IOException {
        if (length < 0 || length > buffer.length) throw new AudioDownloadClient.Failure("encoder");
        out.write(buffer, 0, length);
    }

    @Override public void close() {
        if (handle != 0) { release(handle); handle = 0; }
    }

    private static native long open(int rate, int channels, int bitrate);
    private static native int encode(long handle, short[] pcm, int frames, byte[] buffer);
    private static native int flush(long handle, byte[] buffer);
    private static native void release(long handle);
}

