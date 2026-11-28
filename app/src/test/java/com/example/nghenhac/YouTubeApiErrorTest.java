package com.example.nghenhac;

import com.example.nghenhac.data.youtube.YouTubeApiError;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class YouTubeApiErrorTest {
    @Test
    public void distinguishesCredentialAndQuotaFailures() {
        assertEquals(R.string.youtube_invalid_key, new YouTubeApiError(400, "API_KEY_INVALID").messageId());
        assertEquals(R.string.youtube_android_restriction,
                new YouTubeApiError(403, "API_KEY_ANDROID_APP_BLOCKED").messageId());
        assertEquals(R.string.youtube_api_restriction,
                new YouTubeApiError(403, "API_KEY_SERVICE_BLOCKED").messageId());
        assertEquals(R.string.youtube_api_disabled, new YouTubeApiError(403, "SERVICE_DISABLED").messageId());
        assertEquals(R.string.youtube_quota, new YouTubeApiError(403, "quotaExceeded").messageId());
        assertEquals(R.string.youtube_rate_limit, new YouTubeApiError(429, "RESOURCE_EXHAUSTED").messageId());
        assertEquals(R.string.youtube_http_error, new YouTubeApiError(403, "PERMISSION_DENIED").messageId());
        assertFalse(new YouTubeApiError(403, "quotaExceeded").canRetry());
        assertFalse(new YouTubeApiError(403, "API_KEY_ANDROID_APP_BLOCKED").canRetry());
        assertFalse(new YouTubeApiError(429, "RESOURCE_EXHAUSTED").canRetry());
        assertTrue(new YouTubeApiError(503, "UNAVAILABLE").canRetry());
    }
}
