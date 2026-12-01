package com.example.nghenhac.ui.library;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import com.example.nghenhac.domain.model.MusicTrack;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public final class LibraryText {
    private static final Pattern MARK = Pattern.compile("\\p{M}+");
    private LibraryText() {}

    public static String normalize(String value) {
        if (value == null) return "";
        String text = value.trim().toLowerCase(Locale.ROOT).replace('đ', 'd');
        return MARK.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("");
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
