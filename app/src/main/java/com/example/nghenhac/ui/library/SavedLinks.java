package com.example.nghenhac.ui.library;

import android.text.InputFilter;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.SavedLinkEntity;
import com.example.nghenhac.data.repository.PersonalLibrary;
import com.example.nghenhac.playback.soundcloud.SoundCloudDiscoveryActivity;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class SavedLinks {
    private SavedLinks() {}

    public static void choose(AppCompatActivity host, String source, String locator) {
        if (locator == null) return;
        var app = MusicApplication.from(host);
        var model = new ViewModelProvider(host).get(PersonalViewModel.class);
        model.run(() -> app.personal.link(source, locator), saved -> {
            if (host.isFinishing() || host.isDestroyed()) return;
            if (saved != null) {
                new MaterialAlertDialogBuilder(host).setTitle(R.string.personal_saved_link)
                        .setNegativeButton(R.string.cancel_action, null)
                        .setPositiveButton(R.string.personal_remove_link, (d, which) -> remove(host, saved)).show();
                return;
            }
            var input = new EditText(host);
            input.setSingleLine();
            input.setHint(R.string.personal_link_label);
            input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});
            new MaterialAlertDialogBuilder(host).setTitle(R.string.personal_save_link)
                    .setView(input).setNegativeButton(R.string.cancel_action, null)
                    .setPositiveButton(R.string.personal_save, (d, which) -> {
                        String label = input.getText().toString();
                        model.run(() -> app.personal.saveLink(source, locator, label),
                                done -> PlaylistDialogs.notice(host, Boolean.TRUE.equals(done)
                                        ? R.string.personal_saved_link : R.string.personal_error));
                    }).show();
        });
    }

    public static void open(AppCompatActivity host, SavedLinkEntity link) {
        if (!PersonalLibrary.active(link)) {
            remove(host, link);
            PlaylistDialogs.notice(host, R.string.player_unavailable);
        } else if ("YOUTUBE".equals(link.source)) {
            Ui.openVideo(host, link.locator);
        } else {
            SoundCloudDiscoveryActivity.openPublicLink(host, link.locator, false);
        }
    }

    public static void remove(AppCompatActivity host, SavedLinkEntity link) {
        var app = MusicApplication.from(host);
        new ViewModelProvider(host).get(PersonalViewModel.class).run(() -> {
            app.personal.removeLink(link.source, link.locator);
            return true;
        }, done -> { if (done == null) PlaylistDialogs.notice(host, R.string.personal_error); });
    }
}
