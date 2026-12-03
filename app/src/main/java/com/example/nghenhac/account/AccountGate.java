package com.example.nghenhac.account;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.account.LoginActivity;
import com.example.nghenhac.ui.account.RegisterActivity;

/**
 * TASK 19A: no screen of the app opens while no account space is chosen. Every entry point (launcher, notification,
 * share sheet, any secondary activity restored by the system) is sent to the sign-in screen first; the original
 * intent is carried along so it can continue after the user chooses Guest or signs in.
 */
public final class AccountGate implements Application.ActivityLifecycleCallbacks {
    public static final String EXTRA_NEXT = "account_next";
    private final MusicApplication app;

    private AccountGate(MusicApplication app) { this.app = app; }

    public static void install(MusicApplication app) { app.registerActivityLifecycleCallbacks(new AccountGate(app)); }

    /** True when the activity may show personal data. Otherwise it was redirected and is finishing. */
    public static boolean allowed(Activity activity) {
        return open(activity) || MusicApplication.from(activity).account.ready();
    }

    private static boolean open(Activity activity) {
        return activity instanceof LoginActivity || activity instanceof RegisterActivity;
    }

    @Override public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {
        if (open(activity) || app.account.ready()) return;
        Intent next = new Intent(activity.getIntent());
        // Only our own explicit components are resumed after sign-in; the launcher intent needs no replay.
        boolean replay = next.getComponent() != null && app.getPackageName().equals(next.getComponent().getPackageName())
                && !Intent.ACTION_MAIN.equals(next.getAction());
        Intent login = new Intent(activity, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        if (replay) login.putExtra(EXTRA_NEXT, next.setFlags(0));
        activity.startActivity(login);
        activity.finish();
    }

    @Override public void onActivityStarted(@NonNull Activity activity) {}
    @Override public void onActivityResumed(@NonNull Activity activity) {}
    @Override public void onActivityPaused(@NonNull Activity activity) {}
    @Override public void onActivityStopped(@NonNull Activity activity) {}
    @Override public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle out) {}
    @Override public void onActivityDestroyed(@NonNull Activity activity) {}
}
