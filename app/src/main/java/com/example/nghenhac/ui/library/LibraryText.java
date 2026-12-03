package com.example.nghenhac.ui.library;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import com.example.nghenhac.domain.model.MusicTrack;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.Locale;
import java.util.function.Consumer;

public final class LibraryText {
    private LibraryText() {}

    /**
     * Lower-case, "đ"→"d", accents removed (NFD, then every \p{M} mark dropped). TASK 18B: same result as the former
     * regex version, without the regex and with an ASCII fast path (NFD of ASCII is ASCII and has no marks).
     */
    public static String normalize(String value) {
        if (value == null) return "";
        String text = value.trim().toLowerCase(Locale.ROOT).replace('đ', 'd');
        boolean ascii = true;
        for (int i = 0; i < text.length() && ascii; i++) ascii = text.charAt(i) < 0x80;
        if (ascii) return text;
        String nfd = Normalizer.normalize(text, Normalizer.Form.NFD);
        var out = new StringBuilder(nfd.length());
        for (int i = 0; i < nfd.length(); ) {
            int code = nfd.codePointAt(i);
            int type = Character.getType(code);
            if (type != Character.NON_SPACING_MARK && type != Character.COMBINING_SPACING_MARK
                    && type != Character.ENCLOSING_MARK) out.appendCodePoint(code);
            i += Character.charCount(code);
        }
        return out.toString();
    }

    /** Per-use memo (one sort or one grouping, on one thread): each distinct text is normalised once. */
    public static java.util.function.Function<String, String> memo() {
        var cache = new java.util.HashMap<String, String>();
        return value -> value == null ? "" : cache.computeIfAbsent(value, LibraryText::normalize);
    }

    static boolean matches(String term, String... fields) {
        if (term.isEmpty()) return true;
        for (String field : fields) if (normalize(field).contains(term)) return true;
        return false;
    }

    public static boolean matches(String normalizedTerm, MusicTrack track) {
        return matches(normalizedTerm, track.title, track.artistOrChannel, track.album);
    }

    public static Comparator<MusicTrack> byTitle() {
        return Comparator.comparing(track -> normalize(track.title));
    }

    public static void watch(EditText input, Consumer<String> changed) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                changed.accept(normalize(s.toString()));
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }
}
