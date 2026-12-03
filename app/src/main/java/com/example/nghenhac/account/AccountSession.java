package com.example.nghenhac.account;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Looper;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * TASK 19A: which personal data space is open and whether the user has chosen one.
 *
 * <p>Saved choice ("account_session" prefs, shared by every account): {@code guest} or {@code firebase} + UID. The
 * Firebase SDK keeps its own credentials; this class never stores a password or token. A saved Firebase choice is only
 * honoured while the SDK still reports that same signed-in user, so an account is never "logged in" without Firebase
 * having authenticated it.</p>
 *
 * <p>Switching runs on the main thread in a fixed order: listeners (the playback service) finish and save the old
 * space, the application swaps its database/repositories, the choice is persisted, then listeners load the new
 * space. The generation counter lets late callbacks detect that they belong to an older space.</p>
 */
public final class AccountSession {
    public static final String PREFS = "account_session";
    private static final String MODE = "mode", UID = "uid", MODE_GUEST = "guest", MODE_FIREBASE = "firebase";

    public interface Listener {
        /** The old space is still open: stop writing into it and save what must be saved. */
        void beforeSwitch(@NonNull AccountScope from);
        /** The new space is open. {@code ready} is false after sign-out (nothing personal may load). */
        void afterSwitch(@NonNull AccountScope to, boolean ready);
    }

    /** Swaps the application's per-account components; implemented by MusicApplication. */
    public interface Opener { void open(@NonNull AccountScope scope); }

    private final SharedPreferences prefs;
    private final Opener opener;
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicLong generation = new AtomicLong();
    private volatile AccountScope scope;
    private volatile boolean ready;

    /**
     * @param signedInUid asked only when a Firebase choice was saved (TASK 18B: Guest and first-run startup never
     *                    initialise FirebaseAuth on the main thread).
     */
    public AccountSession(Context context, Opener opener, java.util.function.Supplier<String> signedInUid) {
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.opener = opener;
        String mode = prefs.getString(MODE, null);
        String uid = prefs.getString(UID, null);
        if (MODE_FIREBASE.equals(mode) && uid != null && uid.equals(signedInUid.get())) {
            scope = AccountScope.firebase(uid);
            ready = true;
        } else {
            scope = AccountScope.GUEST;
            ready = MODE_GUEST.equals(mode);
        }
    }

    @NonNull public AccountScope scope() { return scope; }
    public boolean ready() { return ready; }
    public long generation() { return generation.get(); }
    public boolean current(long value) { return generation.get() == value; }

    public void addListener(Listener listener) { listeners.addIfAbsent(listener); }
    public void removeListener(Listener listener) { listeners.remove(listener); }

    @MainThread public void enterGuest() { activate(AccountScope.GUEST, true, MODE_GUEST, null); }

    @MainThread public void enterAccount(@NonNull String uid) {
        activate(AccountScope.firebase(uid), true, MODE_FIREBASE, uid);
    }

    /** Sign-out: the old space is saved and closed; no personal space is open until the user chooses again. */
    @MainThread public void leave() { activate(AccountScope.GUEST, false, null, null); }

    // commit(): the choice must be on disk before the new space is used (a process kill must not reopen the old one).
    @android.annotation.SuppressLint("ApplySharedPref")
    private void activate(AccountScope next, boolean nextReady, @Nullable String mode, @Nullable String uid) {
        if (Looper.myLooper() != Looper.getMainLooper()) throw new IllegalStateException("main thread only");
        AccountScope old = scope;
        boolean changed = !old.equals(next) || ready != nextReady;
        if (changed) for (Listener listener : listeners) listener.beforeSwitch(old);
        generation.incrementAndGet();
        if (!old.equals(next)) opener.open(next);
        scope = next;
        ready = nextReady;
        var edit = prefs.edit();
        if (mode == null) edit.remove(MODE).remove(UID);
        else edit.putString(MODE, mode).putString(UID, uid);
        edit.commit();
        if (changed) for (Listener listener : listeners) listener.afterSwitch(next, nextReady);
    }
}
