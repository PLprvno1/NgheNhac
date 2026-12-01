package com.example.nghenhac.data.soundcloud;

import com.example.nghenhac.playback.soundcloud.SoundCloudLink;

import org.json.JSONArray;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class SoundCloudResultNormalizer {
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern BRAND = Pattern.compile("\\s*[-–|]\\s*SoundCloud\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern LISTEN = Pattern.compile(
            "\\s*(?:\\|\\s*)?Listen(?: online| to .+)? for free(?: on SoundCloud)?[. …]*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern STREAM = Pattern.compile("^Stream\\s+", Pattern.CASE_INSENSITIVE);

    private record Ranked(SoundCloudSearchClient.Result result, boolean exact, int coverage,
                          boolean titlePhrase, boolean ownerPhrase, double score) {}

    private SoundCloudResultNormalizer() {}

    static String normalize(String value) {
        String lower = value.toLowerCase(Locale.ROOT).replace('đ', 'd');
        String plain = MARKS.matcher(Normalizer.normalize(lower, Normalizer.Form.NFD)).replaceAll("");
        return SEPARATORS.matcher(plain).replaceAll(" ").trim();
    }

    static List<SoundCloudSearchClient.Result> rows(String query, JSONArray source) {
        String normalized = normalize(query);
        Set<String> keywords = new HashSet<>(Arrays.asList(normalized.split(" ")));
        var unique = new LinkedHashMap<String, Ranked>();
        for (int i = 0; i < Math.min(source.length(), TavilySearchClient.LIMIT); i++) {
            var raw = source.optJSONObject(i);
            if (raw == null) continue;
            String link = SoundCloudLink.canonical(raw.optString("url"));
            if (link == null) continue;
            String title = raw.optString("title").trim().replaceAll("\\s+", " ");
            boolean hasByline = STREAM.matcher(title).find() || title.toLowerCase(Locale.ROOT).startsWith("listen to ");
            title = STREAM.matcher(LISTEN.matcher(BRAND.matcher(title).replaceFirst("")).replaceFirst("")).replaceFirst("");
            title = title.replaceAll("^[| ]+|[| ]+$", "");
            String uploader = "";
            int by = title.lastIndexOf(" by ");
            if (hasByline && by > 0 && !title.endsWith("...") && !title.endsWith("…")) {
                String prefix = title.substring(0, by);
                if (balanced(prefix, '(', ')') && balanced(prefix, '[', ']')) {
                    uploader = title.substring(by + 4);
                    title = prefix;
                }
            }
            if (title.isEmpty()) continue;
            double score = raw.optDouble("score", 0);
            if (!Double.isFinite(score)) score = 0;
            var previous = unique.get(link);
            if (previous != null && score <= previous.score()) continue;
            String name = normalize(title);
            String owner = normalize(uploader + " " + link.split("/")[3]);
            var terms = new HashSet<>(Arrays.asList((name + " " + owner).split(" ")));
            terms.retainAll(keywords);
            var titleTokens = Arrays.asList(name.split(" "));
            String version = "";
            for (String label : List.of("remix", "cover", "live", "instrumental", "original")) {
                if (titleTokens.contains(label)) { version = label; break; }
            }
            var row = new SoundCloudSearchClient.Result(link, trim(title, 200), trim(uploader, 100),
                    link.contains("/sets/"), version, null);
            unique.put(link, new Ranked(row, name.equals(normalized), terms.size(), contains(name, normalized),
                    contains(owner, normalized), score));
        }
        var ranked = new ArrayList<>(unique.values());
        ranked.sort(Comparator.comparing(Ranked::exact).thenComparingInt(Ranked::coverage)
                .thenComparing(Ranked::titlePhrase).thenComparing(Ranked::ownerPhrase)
                .thenComparing(row -> !row.result().playlist()).thenComparingDouble(Ranked::score).reversed());
        var results = new ArrayList<SoundCloudSearchClient.Result>(ranked.size());
        for (var row : ranked) results.add(row.result());
        return results;
    }

    private static boolean balanced(String value, char open, char close) {
        return value.chars().filter(c -> c == open).count() == value.chars().filter(c -> c == close).count();
    }

    private static boolean contains(String value, String phrase) {
        return (" " + value + " ").contains(" " + phrase + " ");
    }

    private static String trim(String value, int maximum) {
        return value.substring(0, Math.min(value.length(), maximum));
    }
}
