package com.example.nghenhac.ui.account;

import android.app.Activity;
import android.content.Intent;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.account.AccountGate;
import com.example.nghenhac.app.MusicApplication;
import com.google.android.material.textfield.TextInputLayout;

/** TASK 19A: shared bits of the sign-in screens (validation, messages, entering a space, restarting the UI). */
final class AccountFlow {
    private AccountFlow() {}

    static String text(TextInputLayout field) {
        var edit = field.getEditText();
        return edit == null || edit.getText() == null ? "" : edit.getText().toString();
    }

    static boolean email(TextInputLayout field) {
        String value = text(field).trim();
        field.setError(value.isEmpty() ? field.getContext().getString(R.string.account_error_required)
                : Patterns.EMAIL_ADDRESS.matcher(value).matches() ? null : field.getContext().getString(R.string.account_error_email));
        return field.getError() == null;
    }

    static boolean password(TextInputLayout field) {
        String value = text(field);
        field.setError(value.isEmpty() ? field.getContext().getString(R.string.account_error_required)
                : value.length() < 6 ? field.getContext().getString(R.string.account_error_password_short) : null);
        return field.getError() == null;
    }

    static void message(TextView view, @StringRes int text, boolean error) {
        view.setVisibility(text == 0 ? View.GONE : View.VISIBLE);
        if (text == 0) return;
        view.setText(text);
        view.setTextColor(ContextCompat.getColor(view.getContext(), error ? R.color.ds_error : R.color.ds_success));
    }

    /** Open Guest space and go Home. */
    static void enterGuest(Activity activity) {
        MusicApplication.from(activity).account.enterGuest();
        home(activity);
    }

    /** Open the space of the Firebase user the SDK just authenticated and go Home. */
    static void enterAccount(Activity activity, String uid) {
        MusicApplication.from(activity).account.enterAccount(uid);
        home(activity);
    }

    /** Fresh task: no screen, ViewModel or observer of the previous space survives the switch. */
    static void home(Activity activity) {
        Intent main = new Intent(activity, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Intent next = activity.getIntent().getParcelableExtra(AccountGate.EXTRA_NEXT);
        if (next != null && next.getComponent() != null
                && activity.getPackageName().equals(next.getComponent().getPackageName())
                && !MainActivity.class.getName().equals(next.getComponent().getClassName())) {
            activity.startActivities(new Intent[]{main, next});
        } else {
            activity.startActivity(main);
        }
        activity.finish();
    }

    /** Leave the current space (playback paused and saved) and show the sign-in screen as a fresh task. */
    static void toLogin(Activity activity) {
        MusicApplication.from(activity).account.leave();
        activity.startActivity(new Intent(activity, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }
}
