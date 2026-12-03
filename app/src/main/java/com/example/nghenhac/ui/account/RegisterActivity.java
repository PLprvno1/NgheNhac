package com.example.nghenhac.ui.account;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nghenhac.R;
import com.example.nghenhac.account.FirebaseAccounts;
import com.example.nghenhac.databinding.ActivityRegisterBinding;
import com.example.nghenhac.ui.Ui;

/** TASK 19A: create a Firebase Email/Password account with a display name; signs in and opens its own space. */
public final class RegisterActivity extends AppCompatActivity {
    private ActivityRegisterBinding binding;
    private boolean busy;

    @Override protected void onCreate(Bundle state) {
        setTheme(R.style.Theme_NgheNhac);
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.haveAccount.setOnClickListener(v -> finish());
        binding.register.setOnClickListener(v -> register());
        binding.confirm.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            register();
            return true;
        });
    }

    private void register() {
        if (busy) return;
        String name = AccountFlow.text(binding.nameField).trim();
        binding.nameField.setError(name.isEmpty() ? getString(R.string.account_error_required)
                : name.length() < 2 || name.length() > 40 ? getString(R.string.account_error_name) : null);
        boolean valid = binding.nameField.getError() == null;
        valid &= AccountFlow.email(binding.emailField);
        valid &= AccountFlow.password(binding.passwordField);
        boolean match = AccountFlow.text(binding.passwordField).equals(AccountFlow.text(binding.confirmField));
        binding.confirmField.setError(match ? null : getString(R.string.account_error_password_match));
        if (!valid || !match) return;
        working(true);
        FirebaseAccounts.register(name, AccountFlow.text(binding.emailField).trim(), AccountFlow.text(binding.passwordField),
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

    private void working(boolean value) {
        busy = value;
        binding.progress.setVisibility(value ? View.VISIBLE : View.GONE);
        binding.register.setEnabled(!value);
        binding.haveAccount.setEnabled(!value);
        if (value) AccountFlow.message(binding.message, 0, false);
    }
}
