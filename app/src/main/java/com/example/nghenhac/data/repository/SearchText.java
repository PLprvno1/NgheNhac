package com.example.nghenhac.data.repository;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SearchText {
    private static final Pattern SPACE = Pattern.compile("[\\p{Z}\\s]+");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    private SearchText() {}

    public static String query(String value) {
        if (value == null) return "";
        return SPACE.matcher(Normalizer.normalize(value, Normalizer.Form.NFC)).replaceAll(" ").trim();
    }

    public static String local(String value) {
        return MARKS.matcher(Normalizer.normalize(query(value), Normalizer.Form.NFD))
                .replaceAll("").toLowerCase(Locale.ROOT).replace('đ', 'd');
    }
}
