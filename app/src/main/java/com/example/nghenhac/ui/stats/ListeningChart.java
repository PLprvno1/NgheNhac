package com.example.nghenhac.ui.stats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.example.nghenhac.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ListeningChart extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int grid, ink, accent;
    private String[] labels = {};
    private double[] values = {};
    private double maximum;
    private String axisMaximum = "0";
    private boolean drawData;

    public ListeningChart(Context context, AttributeSet attributes) {
        super(context, attributes);
        grid = context.getColor(R.color.ds_line);
        ink = context.getColor(R.color.ds_muted);
        accent = context.getColor(R.color.ds_primary);
        paint.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void setData(ListeningStatistics result, boolean counts) {
        values = new double[result.days.length];
        labels = new String[result.days.length];
        maximum = 0;
        var date = new SimpleDateFormat("dd/MM", Locale.getDefault());
        for (int i = 0; i < values.length; i++) {
            values[i] = counts ? result.daily[i].plays : result.daily[i].time / 60_000.0;
            labels[i] = date.format(new Date(result.days[i]));
            maximum = Math.max(maximum, values[i]);
        }
        drawData = maximum > 0;
        axisMaximum = counts ? String.format(Locale.getDefault(), "%.0f", maximum)
                : String.format(Locale.getDefault(), "%.2f", maximum);
        setContentDescription(getResources().getQuantityString(R.plurals.stats_chart_accessibility, values.length,
                getContext().getString(counts ? R.string.stats_daily_plays : R.string.stats_daily_time),
                values.length, axisMaximum));
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (values.length == 0) return;
        float density = getResources().getDisplayMetrics().density;
        float left = 16 * density, right = getWidth() - left, top = 37 * density;
        float bottom = getHeight() - 31 * density;
        paint.setColor(grid);
        for (int i = 0; i <= 3; i++) {
            float y = top + (bottom - top) * i / 3;
            canvas.drawLine(left, y, right, y, paint);
        }
        float slot = (right - left) / values.length;
        if (drawData) {
            paint.setColor(accent);
            for (int i = 0; i < values.length; i++) {
                if (values[i] == 0) continue;
                float x = left + i * slot;
                float height = (float) (values[i] / maximum * (bottom - top));
                canvas.drawRoundRect(x + slot * .16f, bottom - height, x + slot * .84f, bottom,
                        2 * density, 2 * density, paint);
            }
        }
        paint.setColor(ink);
        canvas.drawText(drawData ? axisMaximum : getContext().getString(R.string.stats_chart_empty), left,
                top - 10 * density, paint);
        int spacing = values.length > 10 ? 7 : 2;
        for (int i = 0; i < labels.length; i += spacing) {
            float x = left + i * slot + (slot - paint.measureText(labels[i])) / 2;
            canvas.drawText(labels[i], Math.max(left, x), bottom + 19 * density, paint);
        }
    }
}
