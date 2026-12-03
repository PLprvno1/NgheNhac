package com.example.nghenhac.ui.home;

import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient.Result;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public class MusicMoodTest {
    @Test public void cacheLastsExactly24HoursAcrossMidnight() {
        long saved = 86_399_000L;
        assertTrue(MusicMood.fresh(saved, saved + 2000));
        assertFalse(MusicMood.fresh(saved, saved + DailyDiscovery.TTL_MS));
        assertFalse(MusicMood.fresh(saved, saved - 1));
        assertFalse(MusicMood.fresh(0, saved));
    }

    @Test public void fallbackCountsOnlyDistinctPlayableLinks() {
        var page = new ArrayList<Result>();
        for (int i = 0; i < 11; i++)
            page.add(new Result("https://soundcloud.com/artist/song-" + i, "title", "artist", false, null, null));
        page.add(page.get(0));
        page.add(new Result("https://soundcloud.com/artist/sets/s", "set", "artist", true, null, null));
        assertTrue(MusicMood.needsMore(List.of(page)));
        page.add(new Result("https://soundcloud.com/artist/last", "title", "artist", false, null, null));
        assertFalse(MusicMood.needsMore(List.of(page)));
        assertEquals(6, MusicMood.values().length);
    }
}
