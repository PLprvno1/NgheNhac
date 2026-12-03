package com.example.nghenhac.perf;

import android.app.Instrumentation;
import android.content.Context;
import android.net.Uri;
import android.os.CancellationSignal;
import android.os.Debug;
import android.os.SystemClock;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.account.AccountScope;
import com.example.nghenhac.account.AccountSession;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.local.LibraryFacts;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.library.LibraryGroups;
import com.example.nghenhac.ui.library.LibraryText;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/**
 * TASK 18B: measurements with in-memory or fake-UID fixtures only (nothing is written into the user's library).
 * Results are logged under tag PERF18B; assertions check correctness and generous upper bounds.
 */
@RunWith(AndroidJUnit4.class)
public final class Task18BPerformanceTest {
    private static final String TAG = "PERF18B";
    private final Instrumentation test = InstrumentationRegistry.getInstrumentation();
    private final Context context = test.getTargetContext();
    private final MusicApplication app = MusicApplication.from(context);

    private static List<MusicTrack> fixture(int size) {
        String[] words = {"Đêm", "mưa", "Hà Nội", "tình", "yêu", "Sài Gòn", "biển", "nhớ", "Ánh", "trăng", "Chill", "Lofi",
                "Mùa", "thu", "Ước", "mơ", "Phố", "cũ", "Nắng", "gió"};
        String[] artists = {"Sơn Tùng M-TP", "Đen", "Hoàng Thùy Linh", "Mỹ Tâm", "  vũ  ", "Vũ", "Chillies", null, "Bích Phương",
                "Đức Phúc"};
        var random = new Random(18);
        var out = new ArrayList<MusicTrack>(size);
        for (int i = 0; i < size; i++) {
            String title = words[random.nextInt(words.length)] + " " + words[random.nextInt(words.length)] + " " + i;
            String artist = artists[random.nextInt(artists.length)];
            String album = random.nextInt(5) == 0 ? null : "Album " + (i % 97);
            out.add(LocalMusicProvider.track(Uri.parse("content://media/external/audio/media/" + (900000 + i)),
                    title, artist, album, random.nextInt(5) == 0 ? null : 60_000L + random.nextInt(300_000)));
        }
        return out;
    }

    private static Map<String, LibraryFacts> facts(List<MusicTrack> tracks) {
        var map = new java.util.HashMap<String, LibraryFacts>();
        for (int i = 0; i < tracks.size(); i++) {
            map.put(tracks.get(i).key.storageKey(), new LibraryFacts("Music/Folder " + (i % 23), 1_700_000_000_000L + i));
        }
        return map;
    }

    /** Reference order: the TASK 16 semantics computed with plain (unoptimised) normalisation. */
    private static Comparator<MusicTrack> reference(LibraryGroups.SortKey key) {
        Comparator<MusicTrack> title = Comparator.comparing(t -> legacyNormalize(t.title));
        Comparator<MusicTrack> primary = key == LibraryGroups.SortKey.ARTIST ? Comparator.comparing(t -> {
            String v = legacyNormalize(t.artistOrChannel);
            return v.isEmpty() ? null : v;
        }, Comparator.nullsLast(Comparator.<String>naturalOrder())) : title;
        return primary.thenComparing(title).thenComparing(t -> t.key.storageKey());
    }

    /** The TASK 16 implementation, kept here as the reference for the TASK 18B rewrite. */
    private static final java.util.regex.Pattern MARK = java.util.regex.Pattern.compile("\\p{M}+");
    private static String legacyNormalize(String value) {
        if (value == null) return "";
        String text = value.trim().toLowerCase(java.util.Locale.ROOT).replace('đ', 'd');
        return MARK.matcher(java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)).replaceAll("");
    }

    @Test public void normalizeIsIdenticalToTheRegexVersion() {
        var samples = new ArrayList<String>(Arrays.asList(null, "", "  ", "ABC xyz", "Đêm Mưa HÀ NỘI", "đđĐĐ",
                "Sơn Tùng M-TP", "Ước mơ  ", "é̂", "किन", "x⃝", "😀 Nhạc 🎵",
                "Ǆ ǅ ǆ", "İstanbul", "ﬃ", "Ⅻ", "Crème Brûlée", "Ångström", "Ạạỹ"));
        for (var track : fixture(2000)) { samples.add(track.title); samples.add(track.artistOrChannel); samples.add(track.album); }
        for (String sample : samples) assertEquals(String.valueOf(sample), legacyNormalize(sample), LibraryText.normalize(sample));
    }

    @Test public void largeLibrarySortAndGroupKeepOrderAndStayFast() {
        for (int size : new int[]{1000, 5000}) {
            var tracks = fixture(size);
            var facts = facts(tracks);
            for (var key : new LibraryGroups.SortKey[]{LibraryGroups.SortKey.TITLE, LibraryGroups.SortKey.ARTIST}) {
                long[] runs = new long[3];
                List<MusicTrack> sorted = null;
                for (int r = 0; r < 3; r++) {
                    var copy = new ArrayList<>(tracks);
                    Collections.shuffle(copy, new Random(r));
                    long t0 = SystemClock.elapsedRealtimeNanos();
                    copy.sort(LibraryGroups.comparator(key, false, t -> facts.get(t.key.storageKey())));
                    runs[r] = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000;
                    sorted = copy;
                }
                var expected = new ArrayList<>(tracks);
                expected.sort(reference(key));
                assertEquals("Order must not change", expected, sorted);
                Arrays.sort(runs);
                Log.i(TAG, "library sort size=" + size + " key=" + key + " medianMs=" + runs[1]);
                assertTrue("sort " + size + " too slow: " + runs[1], runs[1] < 5_000);
            }
            for (var kind : LibraryGroups.Kind.values()) {
                long[] runs = new long[3];
                int groups = 0;
                for (int r = 0; r < 3; r++) {
                    long t0 = SystemClock.elapsedRealtimeNanos();
                    groups = LibraryGroups.groups(kind, tracks, t -> facts.get(t.key.storageKey())).size();
                    runs[r] = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000;
                }
                Arrays.sort(runs);
                Log.i(TAG, "library group size=" + size + " kind=" + kind + " groups=" + groups + " medianMs=" + runs[1]);
                assertTrue(groups > 0);
            }
            long t0 = SystemClock.elapsedRealtimeNanos();
            int hits = 0;
            String term = LibraryText.normalize("mua");
            for (var track : tracks) if (LibraryText.matches(term, track)) hits++;
            Log.i(TAG, "library filter size=" + size + " hits=" + hits + " ms="
                    + (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000);
            assertTrue(hits > 0);
        }
    }

    @Test public void repeatedScopeSwitchesStayBoundedAndIsolated() throws Exception {
        var saved = context.getSharedPreferences(AccountSession.PREFS, Context.MODE_PRIVATE).getAll();
        var scopes = new ArrayList<AccountScope>();
        for (int i = 0; i < 8; i++) scopes.add(AccountScope.firebase("t18b-perf-" + UUID.randomUUID()));
        try {
            test.runOnMainSync(() -> app.account.enterGuest());
            gc();
            long before = pssKb();
            int fdsBefore = openDatabaseFiles();
            var times = new ArrayList<Long>();
            for (int round = 0; round < 3; round++) {
                for (AccountScope scope : scopes) {
                    long t0 = SystemClock.elapsedRealtimeNanos();
                    test.runOnMainSync(() -> app.account.enterAccount(scope.uid()));
                    times.add((SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000);
                    // Touch the space like Home would (first query opens the file).
                    assertEquals(0, app.database.library().favoriteCount());
                }
                long t0 = SystemClock.elapsedRealtimeNanos();
                test.runOnMainSync(() -> app.account.enterGuest());
                times.add((SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000);
                app.database.library().favoriteCount();
            }
            app.libraryWorker.submit(() -> {}).get(10, TimeUnit.SECONDS);
            gc();
            long after = pssKb();
            int fdsAfter = openDatabaseFiles();
            Collections.sort(times);
            Log.i(TAG, "scope switches=" + times.size() + " medianMs=" + times.get(times.size() / 2)
                    + " maxMs=" + times.get(times.size() - 1) + " pssBeforeKb=" + before + " pssAfterKb=" + after
                    + " dbFdsBefore=" + fdsBefore + " dbFdsAfter=" + fdsAfter);
            assertTrue("Guest space is the original database", app.database == app.sharedDatabase);
            assertTrue("switch too slow", times.get(times.size() / 2) < 1_000);
        } finally {
            test.runOnMainSync(() -> app.account.enterGuest());
            app.libraryWorker.submit(() -> {}).get(10, TimeUnit.SECONDS);
            for (AccountScope scope : scopes) {
                context.deleteDatabase(scope.databaseName());
                for (String base : new String[]{"search_history", "native_playback", "personalization", "guest_import"}) {
                    context.getSharedPreferences(scope.prefs(base), Context.MODE_PRIVATE).edit().clear().commit();
                    context.deleteSharedPreferences(scope.prefs(base));
                }
                delete(new File(context.getFilesDir(), "accounts/" + scope.id()));
            }
            var edit = context.getSharedPreferences(AccountSession.PREFS, Context.MODE_PRIVATE).edit().clear();
            for (var entry : saved.entrySet()) edit.putString(entry.getKey(), String.valueOf(entry.getValue()));
            edit.commit();
        }
    }

    @Test public void soundCloudSearchSecondPageIsACacheHit() throws Exception {
        var client = app.soundCloudSearch;
        String query = "Scott Buckley " + UUID.randomUUID().toString().substring(0, 4);
        long t0 = SystemClock.elapsedRealtimeNanos();
        var first = client.page(query, null, false, new CancellationSignal());
        long cold = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000;
        t0 = SystemClock.elapsedRealtimeNanos();
        var second = client.page(query, null, false, new CancellationSignal());
        long warm = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000;
        Log.i(TAG, "search soundcloud coldMs=" + cold + " cacheMs=" + warm + " rows=" + first.rows().size());
        assertEquals(first.rows(), second.rows());
        assertTrue("cache hit must not touch the network", warm < 200);
    }

    private static void gc() {
        Runtime.getRuntime().gc();
        SystemClock.sleep(300);
        Runtime.getRuntime().gc();
    }

    private static long pssKb() {
        var info = new Debug.MemoryInfo();
        Debug.getMemoryInfo(info);
        return info.getTotalPss();
    }

    private static int openDatabaseFiles() {
        File[] fds = new File("/proc/self/fd").listFiles();
        int count = 0;
        if (fds != null) for (File fd : fds) {
            try {
                String target = fd.getCanonicalPath();
                if (target.contains("/databases/nghenhac_u_") && target.endsWith(".db")) count++;
            } catch (java.io.IOException ignored) { }
        }
        return count;
    }

    private static void delete(File file) {
        File[] children = file.listFiles();
        if (children != null) for (File child : children) delete(child);
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
