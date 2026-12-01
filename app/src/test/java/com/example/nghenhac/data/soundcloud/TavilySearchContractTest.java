package com.example.nghenhac.data.soundcloud;

import com.example.nghenhac.playback.soundcloud.SoundCloudLink;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class TavilySearchContractTest {
    @Test public void normalizesVietnameseAndPunctuationForRanking() {
        assertEquals("den vau noi nay co anh", SoundCloudResultNormalizer.normalize("Đen Vâu · Nơi Này Có Anh!"));
    }

    @Test public void canonicalizesSearchPermalinksWithKnownTracking() {
        assertEquals("https://soundcloud.com/artist/song",
                SoundCloudLink.canonical("https://m.soundcloud.com/artist/song?in=person%2Fsets%2Fmix"));
        assertEquals("https://soundcloud.com/artist/sets/mix",
                SoundCloudLink.canonical("https://soundcloud.com/artist/sets/mix"));
        assertNull(SoundCloudLink.canonical("https://soundcloud.com/artist/tracks"));
        assertNull(SoundCloudLink.canonical("https://soundcloud.com/artist/song?secret_token=private"));
    }

    @Test public void distinguishesRateAndCreditLimits() {
        assertEquals("RATE_LIMITED", TavilySearchClient.errorCode(429, "Slow down"));
        assertEquals("QUOTA_EXCEEDED", TavilySearchClient.errorCode(429, "Credit limit"));
        assertEquals("QUOTA_EXCEEDED", TavilySearchClient.errorCode(432, ""));
        assertEquals("API_KEY_INVALID", TavilySearchClient.errorCode(401, ""));
        assertEquals("TIMEOUT", TavilySearchClient.errorCode(504, ""));
    }
}
