package com.example.nghenhac.ui.player;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;

import com.example.nghenhac.R;
import com.example.nghenhac.databinding.SheetSleepTimerBinding;
import com.example.nghenhac.playback.nativeaudio.PlaybackTools;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.bottomsheet.BottomSheetDialog;

final class SleepTimerSheet {
    private final AppCompatActivity host;
    private final PlaybackTools tools;
    private final SheetSleepTimerBinding panel;
    private final BottomSheetDialog dialog;
    private int choice = 30;
    private static final int CUSTOM = -1, END = 0;

    static void open(AppCompatActivity host, PlaybackTools tools) {
        new SleepTimerSheet(host, tools).show();
    }

    private SleepTimerSheet(AppCompatActivity host, PlaybackTools tools) {
        this.host = host;
        this.tools = tools;
        panel = SheetSleepTimerBinding.inflate(host.getLayoutInflater());
        dialog = new BottomSheetDialog(host, R.style.ThemeOverlay_NgheNhac_SpeedSheet);
        dialog.setContentView(panel.getRoot());
        for (int time : new int[]{5, 10, 15, 30, 45, 60, 90}) {
            Ui.choice(panel.durations, host.getString(R.string.sleep_minutes, time), time == choice, () -> select(time));
        }
        Ui.choice(panel.durations, host.getString(R.string.sleep_end_item), false, () -> select(END));
        Ui.choice(panel.durations, host.getString(R.string.sleep_custom), false, () -> select(CUSTOM));
        panel.cancel.setOnClickListener(v -> {
            tools.cancelSleep();
            dialog.dismiss();
        });
        panel.start.setOnClickListener(v -> start());
    }

    private void show() {
        Observer<PlaybackTools.SleepState> observer = state -> {
            panel.status.setText(status(host, state));
            panel.cancel.setVisibility(state.active() ? View.VISIBLE : View.GONE);
            panel.start.setEnabled(state.available);
        };
        dialog.setOnDismissListener(d -> tools.sleep().removeObserver(observer));
        dialog.show();
        tools.sleep().observe(host, observer);
    }

    static String status(AppCompatActivity host, PlaybackTools.SleepState state) {
        return state.endOfItem ? host.getString(R.string.sleep_end_item)
                : state.active() ? host.getString(R.string.sleep_remaining, Ui.time(host, state.remainingMs + 999))
                : host.getString(R.string.sleep_inactive);
    }

    private void select(int value) {
        choice = value;
        panel.custom.setVisibility(value == CUSTOM ? View.VISIBLE : View.GONE);
    }

    private void start() {
        if (choice == END) tools.stopAtEndOfItem();
        else {
            int time = choice;
            if (choice == CUSTOM) {
                try { time = Integer.parseInt(panel.customMinutes.getText().toString()); }
                catch (NumberFormatException failure) { time = 0; }
                if (time < 1 || time > 180) {
                    panel.custom.setError(host.getString(R.string.sleep_invalid));
                    return;
                }
            }
            tools.startSleepMinutes(time);
        }
        dialog.dismiss();
    }
}
