package com.example.nghenhac.data.youtube;

import android.content.Context;
import android.net.ConnectivityManager;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;

import org.json.JSONException;

import java.io.IOException;
import java.net.SocketTimeoutException;

public final class YouTubeFailure {
    private final String message;
    private final boolean retry;

    public YouTubeFailure(String message, boolean retry) {
        this.message = message;
        this.retry = retry;
    }

    public String message() { return message; }
    public boolean retry() { return retry; }

    public static void checkAccess(Context context) throws IOException {
        checkCredentials(context);
        checkNetwork(context);
    }

    static void checkCredentials(Context context) throws IOException {
        if (BuildConfig.YOUTUBE_API_KEY.isEmpty()) throw new Access(R.string.missing_key, false);
        if (!YouTubePrivacy.accepted(context)) throw new Access(R.string.online_consent_required, false);
    }

    static void checkNetwork(Context context) throws IOException {
        ConnectivityManager connectivity = context.getSystemService(ConnectivityManager.class);
        if (connectivity == null || connectivity.getActiveNetwork() == null) {
            throw new Access(R.string.youtube_offline, true);
        }
    }

    public static YouTubeFailure from(Context context, Exception error) {
        if (error instanceof Access) {
            Access access = (Access) error;
            return new YouTubeFailure(context.getString(access.messageId), access.retry);
        }
        if (error instanceof YouTubeApiError) {
            YouTubeApiError api = (YouTubeApiError) error;
            int id = api.messageId();
            String message = id == R.string.youtube_http_error
                    ? context.getString(id, api.httpStatus, api.reason) : context.getString(id);
            return new YouTubeFailure(message, api.canRetry());
        }
        int id = error instanceof JSONException ? R.string.invalid_data
                : error instanceof SocketTimeoutException ? R.string.youtube_timeout : R.string.search_network_error;
        return new YouTubeFailure(context.getString(id), true);
    }

    private static final class Access extends IOException {
        final int messageId;
        final boolean retry;

        Access(int messageId, boolean retry) {
            this.messageId = messageId;
            this.retry = retry;
        }
    }
}
