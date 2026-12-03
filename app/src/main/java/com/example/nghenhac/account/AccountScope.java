package com.example.nghenhac.account;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * TASK 19A: the personal data space the app is working in. Guest keeps every pre-19A name ("nghenhac.db",
 * "search_history", ...) so baseline data stays exactly where it was; a Firebase account gets its own suffixed copy.
 * The scope id is derived from the UID by SHA-256, so file names never carry the raw UID.
 */
public record AccountScope(@NonNull String id, @Nullable String uid) {
    public static final AccountScope GUEST = new AccountScope("guest", null);

    public static AccountScope firebase(@NonNull String uid) { return new AccountScope(idFor(uid), uid); }

    public boolean guest() { return uid == null; }

    /** Database file of this scope. Guest is the original database, which also stays the shared download store. */
    public String databaseName() { return guest() ? "nghenhac.db" : "nghenhac_" + id + ".db"; }

    /** Per-account SharedPreferences name; Guest keeps the original file name. */
    public String prefs(String base) { return guest() ? base : base + "__" + id; }

    /** Per-account folder under filesDir; Guest keeps the original folder. */
    public String folder(String base) { return guest() ? base : "accounts/" + id + "/" + base; }

    static String idFor(String uid) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(uid.getBytes(StandardCharsets.UTF_8));
            var out = new StringBuilder("u_");
            for (int i = 0; i < 10; i++) out.append(String.format("%02x", hash[i]));
            return out.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
