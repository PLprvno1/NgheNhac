package com.example.nghenhac.ui.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import com.example.nghenhac.R;
import com.example.nghenhac.playback.nativeaudio.PlaybackTools.EqualizerState;

public final class EqualizerCurve extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final int green, grid;
    private EqualizerState state;

    public EqualizerCurve(Context context, AttributeSet attributes) {
        super(context, attributes);
        green = context.getColor(R.color.ds_primary);
        grid = context.getColor(R.color.ds_line);
    }

    void show(EqualizerState value) {
        state = value;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (state == null || state.gainsMb.length == 0) return;
        float density = getResources().getDisplayMetrics().density;
        float pad = 16 * density;
        float w = getWidth() - 2 * pad, h = getHeight() - 2 * pad;
        int range = Math.max(1, state.maxMb - state.minMb);
        float zero = pad + (state.maxMb / (float) range) * h;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        paint.setColor(grid);
        for (int i = 0; i <= 4; i++) {
            float y = pad + h * i / 4;
            canvas.drawLine(pad, y, pad + w, y, paint);
        }
        canvas.drawLine(pad, zero, pad + w, zero, paint);
        int[] centers = state.frequenciesHz;
        double first = Math.log(centers[0]);
        double scale = Math.max(.01, Math.log(centers[centers.length - 1]) - first);
        line.reset();
        paint.setColor(green);
        paint.setStrokeWidth(2 * density);
        for (int i = 0; i < centers.length; i++) {
            float x = centers.length == 1 ? pad + w / 2
                    : pad + w * (float) ((Math.log(centers[i]) - first) / scale);
            float y = pad + h * (state.maxMb - state.gainsMb[i]) / range;
            canvas.drawCircle(x, y, 3 * density, paint);
            if (i == 0) line.moveTo(x, y); else line.lineTo(x, y);
        }
        canvas.drawPath(line, paint);
    }
}
