package com.example.nghenhac.ui.account;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.account.AccountScope;
import com.example.nghenhac.account.FirebaseAccounts;
import com.example.nghenhac.account.GuestImport;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivityAccountBinding;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.library.ListeningHistoryActivity;
import com.example.nghenhac.ui.personal.WrappedActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;

/** TASK 19A: "Tài khoản của tôi" – identity, counters of the open account, shortcuts, Guest import, switch, sign-out. */
public final class AccountActivity extends AppCompatActivity {
    private ActivityAccountBinding binding;
    private MusicApplication app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean busy;

    @Override protected void onCreate(Bundle state) {
        setTheme(R.style.Theme_NgheNhac);
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityAccountBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        app = MusicApplication.from(this);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.statFavorites.metricLabel.setText(R.string.account_stat_favorites);
        binding.statPlaylists.metricLabel.setText(R.string.account_stat_playlists);
        binding.statListening.metricLabel.setText(R.string.account_stat_listening);
        binding.openFavorites.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.OPEN_FAVORITES, true)));
        binding.openPlaylists.setOnClickListener(v -> {
            getSharedPreferences(com.example.nghenhac.ui.library.LibraryViewModel.PREFS, MODE_PRIVATE).edit()
                    .putInt("scope", com.example.nghenhac.ui.library.LibraryFragment.PLAYLIST).apply();
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(MainActivity.OPEN_LIBRARY, true));
        });
        binding.openHistory.setOnClickListener(v -> ListeningHistoryActivity.open(this));
        binding.openWrapped.setOnClickListener(v -> WrappedActivity.open(this));
        binding.editName.setOnClickListener(v -> rename());
        binding.importGuest.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.account_import).setMessage(R.string.account_import_message)
                .setNegativeButton(R.string.cancel_action, null)
                .setPositiveButton(R.string.account_import_action, (d, w) -> importGuest()).show());
        binding.switchAccount.setOnClickListener(v -> confirm(R.string.account_switch, R.string.account_switch_message,
                R.string.account_switch, this::signOut));
        binding.signOut.setOnClickListener(v -> confirm(R.string.account_sign_out, R.string.account_sign_out_message,
                R.string.account_sign_out, this::signOut));
        binding.signIn.setOnClickListener(v -> confirm(R.string.account_sign_in_or_create, R.string.account_leave_guest_message,
                R.string.account_continue, () -> AccountFlow.toLogin(this)));
        renderIdentity();
    }

    @Override protected void onResume() {
        super.onResume();
        loadCounters();
    }

    private void renderIdentity() {
        AccountScope scope = app.account.scope();
        boolean guest = scope.guest();
        FirebaseUser user = guest ? null : FirebaseAccounts.user();
        String name = guest ? getString(R.string.account_guest_name) : FirebaseAccounts.displayName(user);
        binding.name.setText(name);
        binding.email.setText(user == null || user.getEmail() == null ? "" : user.getEmail());
        binding.email.setVisibility(guest ? View.GONE : View.VISIBLE);
        binding.avatar.setText(name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.forLanguageTag("vi")));
        binding.status.setText(guest ? R.string.account_guest_status : R.string.account_signed_in_status);
        binding.editName.setVisibility(guest ? View.GONE : View.VISIBLE);
        for (View view : new View[]{binding.importGuest, binding.switchAccount, binding.signOut}) {
            view.setVisibility(guest ? View.GONE : View.VISIBLE);
        }
        binding.signIn.setVisibility(guest ? View.VISIBLE : View.GONE);
    }

    private void loadCounters() {
        long generation = app.account.generation();
        var library = app.database.library();
        app.libraryWorker.execute(() -> {
            int favorites = library.favoriteCount();
            int playlists = library.playlistCount();
            long listened = library.listenedTotal();
            main.post(() -> {
                if (isDestroyed() || !app.account.current(generation)) return;
                binding.statFavorites.metricValue.setText(String.valueOf(favorites));
                binding.statPlaylists.metricValue.setText(String.valueOf(playlists));
                binding.statListening.metricValue.setText(listening(listened));
            });
        });
    }

    private void rename() {
        var field = new TextInputLayout(this, null, com.google.android.material.R.attr.textInputOutlinedStyle);
        var input = new TextInputEditText(field.getContext());
        input.setText(binding.name.getText());
        input.setSingleLine(true);
        field.setHint(R.string.account_display_name);
        field.addView(input);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        var frame = new FrameLayout(this);
        frame.setPadding(pad, pad / 3, pad, 0);
        frame.addView(field);
        var dialog = new MaterialAlertDialogBuilder(this).setTitle(R.string.account_edit_name).setView(frame)
                .setNegativeButton(R.string.cancel_action, null).setPositiveButton(R.string.polish_close, null).show();
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setText(R.string.account_name_save);
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = AccountFlow.text(field).trim();
            if (name.length() < 2 || name.length() > 40) { field.setError(getString(R.string.account_error_name)); return; }
            dialog.dismiss();
            FirebaseAccounts.rename(name, (user, error) -> {
                if (isDestroyed()) return;
                Toast.makeText(this, error == 0 ? R.string.account_name_saved : error, Toast.LENGTH_LONG).show();
                if (error == 0) renderIdentity();
            });
        });
    }

    private void importGuest() {
        if (busy || app.account.scope().guest()) return;
        busy = true;
        binding.importGuest.setEnabled(false);
        long generation = app.account.generation();
        var target = app.database;
        var job = new GuestImport(app.sharedDatabase, target,
                getSharedPreferences(app.account.scope().prefs("guest_import"), MODE_PRIVATE), getString(R.string.account_guest_suffix));
        app.libraryWorker.execute(() -> {
            GuestImport.Result result;
            try { result = job.run(); } catch (RuntimeException failed) { result = null; }
            GuestImport.Result done = result;
            main.post(() -> {
                busy = false;
                if (isDestroyed()) return;
                binding.importGuest.setEnabled(true);
                if (!app.account.current(generation)) return;
                if (done == null) Toast.makeText(this, R.string.account_error_generic, Toast.LENGTH_LONG).show();
                else if (done.empty()) Toast.makeText(this, R.string.account_import_nothing, Toast.LENGTH_LONG).show();
                else Toast.makeText(this, getString(R.string.account_import_done, done.favorites(), done.playlists(),
                            done.links(), done.events()), Toast.LENGTH_LONG).show();
                loadCounters();
            });
        });
    }

    /** Compact so the metric card stays one line: "8 phút" below an hour, then "2,5 giờ". */
    private String listening(long ms) {
        long minutes = ms / 60_000;
        if (minutes < 60) return getString(R.string.account_minutes, (int) minutes);
        var format = java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("vi-VN"));
        format.setMaximumFractionDigits(1);
        return getString(R.string.account_hours, format.format(minutes / 60.0));
    }

    private void confirm(int title, int message, int positive, Runnable action) {
        new MaterialAlertDialogBuilder(this).setTitle(title).setMessage(message)
                .setNegativeButton(R.string.cancel_action, null).setPositiveButton(positive, (d, w) -> action.run()).show();
    }

    /** Sign out: the account space is paused/saved first, then Firebase forgets the session, then sign-in screen. */
    private void signOut() {
        AccountFlow.toLogin(this);
        FirebaseAccounts.signOut();
    }
}
