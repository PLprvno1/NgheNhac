package com.example.nghenhac.data.youtube;

import com.example.nghenhac.R;

import java.io.IOException;

public final class YouTubeApiError extends IOException {
    public final int httpStatus;
    public final String reason;

    public YouTubeApiError(int httpStatus, String reason) {
        this.httpStatus = httpStatus;
        this.reason = reason;
    }

    public int messageId() {
        switch (reason) {
            case "API_KEY_INVALID":
            case "keyInvalid":
                return R.string.youtube_invalid_key;
            case "API_KEY_ANDROID_APP_BLOCKED":
                return R.string.youtube_android_restriction;
            case "SERVICE_DISABLED":
            case "accessNotConfigured":
                return R.string.youtube_api_disabled;
            case "API_KEY_SERVICE_BLOCKED":
                return R.string.youtube_api_restriction;
            case "quotaExceeded":
            case "dailyLimitExceeded":
            case "QUOTA_EXCEEDED":
                return R.string.youtube_quota;
            case "rateLimitExceeded":
            case "userRateLimitExceeded":
            case "RATE_LIMIT_EXCEEDED":
            case "RESOURCE_EXHAUSTED":
                return R.string.youtube_rate_limit;
            case "collectionNotFound":
            case "playlistNotFound":
            case "channelNotFound":
            case "playlistItemsNotAccessible":
                return R.string.online_collection_unavailable;
            case "videoChartNotFound":
                return R.string.home_featured_empty;
            default:
                return httpStatus == 429 ? R.string.youtube_rate_limit : R.string.youtube_http_error;
        }
    }

    public boolean canRetry() {
        return httpStatus >= 500 || httpStatus == 408;
    }
}
