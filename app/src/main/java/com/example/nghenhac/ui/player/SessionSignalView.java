package com.example.nghenhac.ui.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import com.example.nghenhac.R;

import java.util.Arrays;

public final class SessionSignalView extends View {
    private static final int POINTS = 256;
    private final float[] wave = new float[POINTS];
    private final float[] fft = new float[56];
    private final int[] bins = new int[fft.length + 1];
    private final float[] angleX = new float[fft.length], angleY = new float[fft.length];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final int green, grid;
    private int mode, sampleRate, size, decay;
    private boolean running;

    public SessionSignalView(Context context, AttributeSet attributes) {
        super(context, attributes);
        green = context.getColor(R.color.ds_primary);
        grid = context.getColor(R.color.ds_line);
        for (int i = 0; i < fft.length; i++) {
            double angle = 2 * Math.PI * i / fft.length - Math.PI / 2;
            angleX[i] = (float) Math.cos(angle);
            angleY[i] = (float) Math.sin(angle);
        }
    }

    void setMode(int value) { mode = value; invalidate(); }

    void signalActive(boolean active) {
        if (running == active) return;
        running = active;
        decay = active ? 0 : 12;
        invalidate();
    }

    void clear() {
        running = false;
        decay = 0;
        Arrays.fill(wave, 0);
        Arrays.fill(fft, 0);
        invalidate();
    }

    void accept(byte[] bytes, int hz, boolean frequency) {
        if (!running || bytes.length < 4) return;
        if (frequency && hz > 0) {
            int half = bytes.length / 2;
            if (size != bytes.length || sampleRate != hz) {
                size = bytes.length;
                sampleRate = hz;
                double high = Math.max(60, Math.min(17_000, hz * .47));
                for (int i = 0; i < bins.length; i++) {
                    double f = 48 * Math.pow(high / 48.0, i / (double) fft.length);
                    bins[i] = Math.max(1, Math.min(half - 1, (int) Math.round(f * bytes.length / hz)));
                }
            }
            for (int i = 0; i < fft.length; i++) {
                int peakSquared = 0;
                for (int bin = bins[i]; bin <= bins[i + 1]; bin++) {
                    int real = bytes[bin * 2], imaginary = bytes[bin * 2 + 1];
                    peakSquared = Math.max(peakSquared, real * real + imaginary * imaginary);
                }
                float level = (float) Math.min(1, Math.log1p(Math.sqrt(peakSquared)) / Math.log(88));
                fft[i] += (level - fft[i]) * (level >= fft[i] ? .64f : .32f);
            }
            if (mode != 1) postInvalidateOnAnimation();
        } else if (!frequency) {
            for (int i = 0; i < wave.length; i++) {
                int value = bytes[i * bytes.length / wave.length] & 255;
                wave[i] = (value - 128) / 128f;
            }
            if (mode == 1) postInvalidateOnAnimation();
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (decay > 0) {
            decay--;
            for (int i = 0; i < fft.length; i++) fft[i] *= .66f;
            for (int i = 0; i < wave.length; i++) wave[i] *= .66f;
            if (decay > 0) postInvalidateOnAnimation();
        }
        float w = getWidth(), h = getHeight();
        float dp = getResources().getDisplayMetrics().density;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(grid);
        if (mode == 2) {
            float radius = Math.min(w, h) * .28f;
            canvas.drawCircle(w / 2, h / 2, radius, paint);
            paint.setColor(green);
            paint.setStrokeWidth(2 * dp);
            for (int i = 0; i < fft.length; i++) {
                if (fft[i] < .004f) continue;
                float outer = radius + fft[i] * Math.min(w, h) * .20f;
                canvas.drawLine(w / 2 + radius * angleX[i], h / 2 + radius * angleY[i],
                        w / 2 + outer * angleX[i], h / 2 + outer * angleY[i], paint);
            }
        } else if (mode == 1) {
            canvas.drawLine(12 * dp, h / 2, w - 12 * dp, h / 2, paint);
            line.reset();
            for (int i = 0; i < wave.length; i++) {
                float x = 12 * dp + (w - 24 * dp) * i / (wave.length - 1);
                float y = h / 2 - wave[i] * h * .42f;
                if (i == 0) line.moveTo(x, y); else line.lineTo(x, y);
            }
            paint.setColor(green);
            paint.setStrokeWidth(2 * dp);
            canvas.drawPath(line, paint);
        } else {
            float base = h * .72f, width = (w - 24 * dp) / 36;
            canvas.drawLine(12 * dp, base, w - 12 * dp, base, paint);
            paint.setColor(green);
            paint.setStrokeWidth(Math.max(dp, width * .57f));
            for (int i = 0; i < 36; i++) {
                int start = i * fft.length / 36;
                float level = fft[start];
                if (level < .004f) continue;
                float x = 12 * dp + width * (i + .5f);
                canvas.drawLine(x, base, x, base - level * h * .54f, paint);
            }
        }
    }
}
