package com.example.nghenhac.playback.nativeaudio;

import android.os.Handler;
import android.os.SystemClock;

import androidx.annotation.OptIn;
import androidx.media3.common.C;
import androidx.media3.common.audio.AudioProcessor.AudioFormat;
import androidx.media3.common.audio.BaseAudioProcessor;
import androidx.media3.common.util.UnstableApi;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Passes decoded PCM through unchanged. Analysis is enabled only for a visible local subscriber. */
@OptIn(markerClass = UnstableApi.class)
final class PlaybackPcmSignal extends BaseAudioProcessor {
    interface Listener { void frame(byte[] wave, byte[] fft, int sampleRate, int peak); }

    private static final int SIZE = 1024;
    private static final int BITS = Integer.numberOfTrailingZeros(SIZE);
    private final Handler main;
    private final Runnable delivery = this::deliver;
    private final Object pending = new Object();
    private final byte[] wave = new byte[SIZE], fft = new byte[SIZE];
    private final byte[] mainWave = new byte[SIZE], mainFft = new byte[SIZE];
    private final double[] input = new double[SIZE], real = new double[SIZE], imag = new double[SIZE];
    private final double[] window = new double[SIZE], cosine = new double[SIZE / 2], sine = new double[SIZE / 2];
    private volatile int generation;
    private volatile Listener listener;
    private int write, filled, seenGeneration, sampleRate, peak;
    private boolean scheduled;
    private long lastFrame;

    PlaybackPcmSignal(Handler main) {
        this.main = main;
        for (int i = 0; i < SIZE; i++) window[i] = .5 - .5 * Math.cos(2 * Math.PI * i / (SIZE - 1));
        for (int i = 0; i < cosine.length; i++) {
            cosine[i] = Math.cos(2 * Math.PI * i / SIZE);
            sine[i] = -Math.sin(2 * Math.PI * i / SIZE);
        }
    }

    void listen(Listener next) {
        if (listener == next) return;
        synchronized (pending) {
            listener = next;
            generation++;
            main.removeCallbacks(delivery);
            scheduled = false;
        }
    }

    @Override protected AudioFormat onConfigure(AudioFormat format) {
        return format.encoding == C.ENCODING_PCM_16BIT ? format : AudioFormat.NOT_SET;
    }

    @Override protected void onFlush(StreamMetadata metadata) { filled = 0; write = 0; }

    @Override public void queueInput(ByteBuffer bytes) {
        if (!bytes.hasRemaining()) return;
        int version = generation;
        if (seenGeneration != version) {
            seenGeneration = version;
            filled = 0;
            write = 0;
            lastFrame = 0;
        }
        long now = SystemClock.elapsedRealtime();
        if (listener != null && now - lastFrame >= 40) {
            int stride = inputAudioFormat.bytesPerFrame;
            int end = bytes.limit();
            int start = Math.max(bytes.position(), end - SIZE * stride);
            ByteOrder order = bytes.order();
            bytes.order(ByteOrder.nativeOrder());
            for (int offset = start; offset + stride <= end; offset += stride) {
                int sum = 0;
                for (int channel = 0; channel < stride; channel += 2) sum += bytes.getShort(offset + channel);
                input[write] = sum / (32768.0 * inputAudioFormat.channelCount);
                write = (write + 1) & (SIZE - 1);
                filled = Math.min(SIZE, filled + 1);
            }
            bytes.order(order);
            if (filled == SIZE) {
                lastFrame = now;
                publish(version);
                // Restart the window so it never spans buffers skipped by throttling.
                filled = 0;
                write = 0;
            }
        }
        replaceOutputBuffer(bytes.remaining()).put(bytes).flip();
    }

    private void publish(int version) {
        for (int i = 0; i < SIZE; i++) {
            int index = Integer.reverse(i) >>> (Integer.SIZE - BITS);
            real[index] = input[(write + i) & (SIZE - 1)] * window[i];
            imag[index] = 0;
        }
        for (int width = 2; width <= SIZE; width *= 2) {
            for (int offset = 0; offset < SIZE; offset += width) {
                for (int i = 0; i < width / 2; i++) {
                    int first = offset + i, second = first + width / 2, twiddle = i * SIZE / width;
                    double x = real[second] * cosine[twiddle] - imag[second] * sine[twiddle];
                    double y = real[second] * sine[twiddle] + imag[second] * cosine[twiddle];
                    real[second] = real[first] - x;
                    imag[second] = imag[first] - y;
                    real[first] += x;
                    imag[first] += y;
                }
            }
        }
        synchronized (pending) {
            if (version != generation || listener == null) return;
            int level = 0;
            for (int i = 0; i < SIZE; i++) {
                int amplitude = Math.max(-128, Math.min(127, (int) Math.round(input[(write + i) & (SIZE - 1)] * 128)));
                level = Math.max(level, Math.abs(amplitude));
                wave[i] = (byte) (128 + amplitude);
            }
            fft[0] = bin(real[0]);
            fft[1] = bin(real[SIZE / 2]);
            for (int i = 1; i < SIZE / 2; i++) {
                fft[i * 2] = bin(real[i]);
                fft[i * 2 + 1] = bin(imag[i]);
            }
            peak = level;
            sampleRate = inputAudioFormat.sampleRate;
            if (!scheduled) { scheduled = true; main.post(delivery); }
        }
    }

    private static byte bin(double value) {
        return (byte) Math.max(-127, Math.min(127, Math.round(value * 512 / SIZE)));
    }

    private void deliver() {
        Listener current;
        int rate, level;
        synchronized (pending) {
            scheduled = false;
            current = listener;
            if (current == null) return;
            rate = sampleRate;
            level = peak;
            System.arraycopy(wave, 0, mainWave, 0, SIZE);
            System.arraycopy(fft, 0, mainFft, 0, SIZE);
        }
        current.frame(mainWave, mainFft, rate, level);
    }
}
