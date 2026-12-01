package com.example.nghenhac.ui.player;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;

import com.example.nghenhac.R;
import com.example.nghenhac.databinding.BottomSheetSpeedBinding;
import com.example.nghenhac.databinding.PlayerAdvancedControlsBinding;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.PlaybackControls;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.LinkedHashMap;
import java.util.Locale;

final class AdvancedPlaybackView {
    private final AppCompatActivity host;
    private final NativePlayback playback;
    private final PlayerAdvancedControlsBinding row;
    private final DecimalFormat format = new DecimalFormat("0.0#", DecimalFormatSymbols.getInstance(Locale.ROOT));
    private PlaybackState state;

    AdvancedPlaybackView(AppCompatActivity host, NativePlayback playback, PlayerAdvancedControlsBinding row) {
        this.host = host;
        this.playback = playback;
        this.row = row;
        row.skipBack.setOnClickListener(v -> skip(-PlaybackControls.SKIP_MS));
        row.skipForward.setOnClickListener(v -> skip(PlaybackControls.SKIP_MS));
        row.playbackSpeed.setOnClickListener(v -> showSpeed());
    }

    void render(PlaybackState value) {
        PlaybackState previous = state;
        state = value;
        if (previous != null && previous.canSpeed == value.canSpeed && previous.canSkip == value.canSkip
                && Float.compare(previous.speed, value.speed) == 0) return;
        row.getRoot().setVisibility(value.canSpeed || value.canSkip ? View.VISIBLE : View.GONE);
        row.skipBack.setEnabled(value.canSkip);
        row.skipForward.setEnabled(value.canSkip);
        row.playbackSpeed.setEnabled(value.canSpeed);
        String speed = label(value.speed);
        row.playbackSpeed.setText(speed);
        row.playbackSpeed.setContentDescription(host.getString(R.string.speed_description, speed));
    }

    private String label(float speed) { return format.format(speed) + "x"; }

    private void skip(int delta) {
        if (state != null && state.canSkip && state.item != null) playback.skipBy(state.item.mediaId, delta);
    }

    private void showSpeed() {
        if (state == null || !state.canSpeed || state.item == null) return;
        String mediaId = state.item.mediaId;
        var panel = BottomSheetSpeedBinding.inflate(host.getLayoutInflater());
        var dialog = new BottomSheetDialog(host, R.style.ThemeOverlay_NgheNhac_SpeedSheet);
        dialog.setContentView(panel.getRoot());
        var chips = new LinkedHashMap<Float, Chip>();
        for (float value : PlaybackControls.SPEEDS) {
            Chip chip = new Chip(host);
            chip.setId(View.generateViewId());
            chip.setText(label(value));
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setChipBackgroundColor(host.getColorStateList(R.color.source_fill));
            chip.setChipStrokeColor(host.getColorStateList(R.color.ds_line));
            chip.setTextColor(host.getColorStateList(R.color.source_ink));
            chip.setEnsureMinTouchTargetSize(true);
            chip.setOnClickListener(v -> playback.setSpeed(mediaId, value));
            chip.setMinHeight(host.getResources().getDimensionPixelSize(R.dimen.touch_target));
            chips.put(value, chip);
            panel.speedChoices.addView(chip);
        }
        panel.resetSpeed.setOnClickListener(v -> playback.setSpeed(mediaId, 1f));
        Observer<PlaybackState> observer = current -> {
            if (current.item == null || !mediaId.equals(current.item.mediaId) || !current.canSpeed) {
                dialog.dismiss();
                return;
            }
            String label = host.getString(R.string.actual_speed, label(current.speed));
            if (!android.text.TextUtils.equals(panel.currentSpeed.getText(), label)) panel.currentSpeed.setText(label);
            Chip selected = chips.get(current.speed);
            if (selected != null) panel.speedChoices.check(selected.getId());
            else panel.speedChoices.clearCheck();
            panel.resetSpeed.setEnabled(Float.compare(1f, current.speed) != 0);
        };
        dialog.setOnDismissListener(d -> playback.state().removeObserver(observer));
        dialog.show();
        playback.state().observe(host, observer);
    }
}
