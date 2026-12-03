package com.example.nghenhac.ui.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient.Result;
import com.example.nghenhac.ui.discovery.Topics;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** TASK 21A: daily topic rotation, list hygiene and refresh limits of Home "Khám phá hôm nay". */
public class DailyDiscoveryTest {
    private static Result row(String path) {
        return new Result("https://soundcloud.com/" + path, path, "artist", false, null, null);
    }

    @Test public void topicsRotateDailyAndStayDistinct() {
        var today = DailyDiscovery.topicsFor(20_000, 0);
        assertEquals(3, today.size());
        assertEquals(3, new HashSet<>(today).size());
        assertEquals(today, DailyDiscovery.topicsFor(20_000, 0));
        assertNotEquals(today, DailyDiscovery.topicsFor(20_001, 0));
        assertNotEquals(today, DailyDiscovery.topicsFor(20_000, 1));
        for (int day = 0; day < 30; day++) {
            var extra = DailyDiscovery.extraTopicsFor(day, 0);
            assertEquals(DailyDiscovery.EXTRA_TOPICS, new HashSet<>(extra).size());
            for (Topics topic : extra) assertFalse(DailyDiscovery.topicsFor(day, 0).contains(topic));
        }
        var seen = new HashSet<Topics>();
        for (int day = 0; day < 12; day++) seen.addAll(DailyDiscovery.topicsFor(day, 0));
        assertEquals(Topics.values().length, seen.size());
    }

    @Test public void mergeInterleavesSkipsSetsInvalidAndDuplicates() {
        var a = List.of(row("a/one"), row("a/two"), row("a/three"));
        var b = List.of(new Result("https://soundcloud.com/b/sets/mix", "set", "b", true, null, null),
                row("A/One"), row("b/two"));
        var c = List.of(new Result("https://example.com/x/y", "bad", "c", false, null, null),
                row("c/one"), new Result("https://soundcloud.com/c", "profile", "c", false, null, null));
        var merged = DailyDiscovery.merge(List.of(a, b, c), 12);
        var links = new ArrayList<String>();
        for (Result r : merged) links.add(r.permalink());
        assertEquals(List.of("https://soundcloud.com/a/one", "https://soundcloud.com/a/two",
                "https://soundcloud.com/c/one", "https://soundcloud.com/a/three",
                "https://soundcloud.com/b/two"), links);
        assertEquals(merged.size(), DailyDiscovery.tracks(merged).size());
    }

    @Test public void mergeCapsTheListSize() {
        var page = new ArrayList<Result>();
        for (int i = 0; i < 20; i++) page.add(row("u/t" + i));
        assertEquals(DailyDiscovery.SIZE, DailyDiscovery.merge(List.of(page), DailyDiscovery.SIZE).size());
    }

    @Test public void cacheIsFreshOnlyForTheSameDayWithin24Hours() {
        long saved = 1_000_000_000L;
        assertTrue(DailyDiscovery.fresh(saved, 5, saved + 3_600_000L, 5));
        assertFalse(DailyDiscovery.fresh(saved, 5, saved + 60_000L, 6));
        assertFalse(DailyDiscovery.fresh(saved, 5, saved + DailyDiscovery.TTL_MS, 5));
        assertFalse(DailyDiscovery.fresh(0, 5, saved, 5));
        assertFalse(DailyDiscovery.fresh(saved, 5, saved - 1, 5));
    }

    @Test public void manualRefreshAndAutoRetryAreRateLimited() {
        long now = 5_000_000_000L;
        assertTrue(DailyDiscovery.manualAllowed(0, 0, now));
        assertFalse(DailyDiscovery.manualAllowed(now - 60_000L, 1, now));
        assertTrue(DailyDiscovery.manualAllowed(now - DailyDiscovery.MANUAL_GAP_MS, 1, now));
        assertFalse(DailyDiscovery.manualAllowed(0, DailyDiscovery.MANUAL_PER_DAY, now));
        assertFalse(DailyDiscovery.autoRetryAllowed(now - 60_000L, now));
        assertTrue(DailyDiscovery.autoRetryAllowed(now - DailyDiscovery.RETRY_BACKOFF_MS, now));
        assertTrue(DailyDiscovery.autoRetryAllowed(0, now));
    }
}
