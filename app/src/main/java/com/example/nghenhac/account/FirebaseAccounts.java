package com.example.nghenhac.account;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.nghenhac.R;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

/**
 * TASK 19A: the only class that talks to Firebase Authentication (Email/Password). The SDK persists the session
 * itself; nothing here stores passwords or tokens, and nothing is logged except error categories.
 */
public final class FirebaseAccounts {
    public interface Done { void result(@Nullable FirebaseUser user, @StringRes int error); }

    private FirebaseAccounts() {}

    /** UID the SDK restored from its own storage (works offline), or null when signed out / unavailable. */
    @Nullable public static String signedInUid() {
        FirebaseUser user = user();
        return user == null ? null : user.getUid();
    }

    @Nullable public static FirebaseUser user() {
        try {
            return FirebaseAuth.getInstance().getCurrentUser();
        } catch (RuntimeException unavailable) {
            // Missing/invalid Firebase configuration must never block Guest use.
            return null;
        }
    }

    public static void signIn(String email, String password, Done done) {
        try {
            finish(FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password).continueWith(t -> t.getResult().getUser()), done);
        } catch (RuntimeException unavailable) {
            done.result(null, R.string.account_error_unavailable);
        }
    }

    public static void register(String name, String email, String password, Done done) {
        try {
            Task<FirebaseUser> task = FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                    .continueWithTask(created -> {
                        FirebaseUser user = created.getResult().getUser();
                        return user.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(name).build())
                                .continueWith(ignored -> user);
                    });
            finish(task, done);
        } catch (RuntimeException unavailable) {
            done.result(null, R.string.account_error_unavailable);
        }
    }

    public static void resetPassword(String email, Done done) {
        try {
            finish(FirebaseAuth.getInstance().sendPasswordResetEmail(email).continueWith(t -> (FirebaseUser) null), done);
        } catch (RuntimeException unavailable) {
            done.result(null, R.string.account_error_unavailable);
        }
    }

    public static void rename(String name, Done done) {
        FirebaseUser user = user();
        if (user == null) { done.result(null, R.string.account_error_session); return; }
        finish(user.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(name).build())
                .continueWith(t -> { t.getResult(); return user; }), done);
    }

    public static void signOut() {
        try { FirebaseAuth.getInstance().signOut(); } catch (RuntimeException ignored) { }
    }

    private static void finish(Task<FirebaseUser> task, Done done) {
        task.addOnCompleteListener(result -> {
            if (result.isSuccessful()) done.result(result.getResult(), 0);
            else done.result(null, error(result.getException()));
        });
    }

    /** Firebase failure → Vietnamese message. With email-enumeration protection a wrong password and an unknown
     * email both arrive as invalid credentials, so the message deliberately covers both. */
    @StringRes static int error(@Nullable Exception failure) {
        Throwable cause = failure;
        while (cause != null && cause.getCause() != null && !(cause instanceof com.google.firebase.FirebaseException)) {
            cause = cause.getCause();
        }
        if (cause instanceof FirebaseNetworkException) return R.string.account_error_network;
        if (cause instanceof FirebaseTooManyRequestsException) return R.string.account_error_too_many;
        if (cause instanceof FirebaseAuthWeakPasswordException) return R.string.account_error_weak_password;
        if (cause instanceof FirebaseAuthUserCollisionException) return R.string.account_error_exists;
        if (cause instanceof FirebaseAuthInvalidUserException) return R.string.account_error_credentials;
        if (cause instanceof FirebaseAuthInvalidCredentialsException) {
            String code = ((FirebaseAuthInvalidCredentialsException) cause).getErrorCode();
            return "ERROR_INVALID_EMAIL".equals(code) ? R.string.account_error_email : R.string.account_error_credentials;
        }
        return R.string.account_error_generic;
    }

    @NonNull public static String displayName(@Nullable FirebaseUser user) {
        if (user == null) return "";
        String name = user.getDisplayName();
        if (name != null && !name.isBlank()) return name.trim();
        String email = user.getEmail();
        return email == null ? "" : email.substring(0, Math.max(0, email.indexOf('@')));
    }
}
