package com.example.nghenhac.ui.account;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nghenhac.R;
import com.example.nghenhac.account.AccountGate;
import com.example.nghenhac.account.FirebaseAccounts;
import com.example.nghenhac.databinding.ActivityLoginBinding;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** TASK 19A: sign in with Email/Password, reset password, create an account or continue as Guest. */
public final class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;
    private boolean busy;

    @Override protected void onCreate(Bundle state) {
        setTheme(R.style.Theme_NgheNhac);
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.signIn.setOnClickListener(v -> signIn());
        binding.password.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            signIn();
            return true;
        });
        binding.forgot.setOnClickListener(v -> forgot());
        binding.create.setOnClickListener(v -> {
            Intent register = new Intent(this, RegisterActivity.class);
            Intent next = getIntent().getParcelableExtra(AccountGate.EXTRA_NEXT);
            if (next != null) register.putExtra(AccountGate.EXTRA_NEXT, next);
            startActivity(register);
        });
        binding.guest.setOnClickListener(v -> { if (!busy) AccountFlow.enterGuest(this); });
    }

    private void signIn() {
        if (busy) return;
        boolean valid = AccountFlow.email(binding.emailField);
        valid &= AccountFlow.password(binding.passwordField);
        if (!valid) return;
        working(true);
        FirebaseAccounts.signIn(AccountFlow.text(binding.emailField).trim(), AccountFlow.text(binding.passwordField),
                (user, error) -> {
                    if (isFinishing() || isDestroyed()) return;
                    working(false);
                    if (user == null) {
                        AccountFlow.message(binding.message, error, true);
                        return;
                    }
                    AccountFlow.enterAccount(this, user.getUid());
                });
    }

    private void forgot() {
        if (busy) return;
        var field = new TextInputLayout(this, null, com.google.android.material.R.attr.textInputOutlinedStyle);
        var input = new TextInputEditText(field.getContext());
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        input.setText(AccountFlow.text(binding.emailField).trim());
        field.setHint(R.string.account_email);
        field.addView(input);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        var frame = new android.widget.FrameLayout(this);
        frame.setPadding(pad, pad / 3, pad, 0);
        frame.addView(field);
        var dialog = new MaterialAlertDialogBuilder(this).setTitle(R.string.account_reset_title)
                .setMessage(R.string.account_reset_message).setView(frame)
                .setNegativeButton(R.string.cancel_action, null)
                .setPositiveButton(R.string.account_reset_send, null).show();
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (!AccountFlow.email(field)) return;
            dialog.dismiss();
            working(true);
            FirebaseAccounts.resetPassword(AccountFlow.text(field).trim(), (user, error) -> {
                if (isFinishing() || isDestroyed()) return;
                working(false);
                // Same confirmation whether or not the email exists (no account enumeration).
                AccountFlow.message(binding.message, error == 0 ? R.string.account_reset_sent : error, error != 0);
            });
        });
    }

    private void working(boolean value) {
        busy = value;
        binding.progress.setVisibility(value ? android.view.View.VISIBLE : android.view.View.GONE);
        binding.signIn.setEnabled(!value);
        binding.create.setEnabled(!value);
        binding.forgot.setEnabled(!value);
        binding.guest.setEnabled(!value);
        if (value) AccountFlow.message(binding.message, 0, false);
    }
}
