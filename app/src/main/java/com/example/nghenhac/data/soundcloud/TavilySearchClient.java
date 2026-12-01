package com.example.nghenhac.data.soundcloud;

import android.os.CancellationSignal;
import android.os.SystemClock;
import android.util.Log;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient.Failure;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

import javax.net.ssl.HttpsURLConnection;

final class TavilySearchClient {
    static final int LIMIT = 20;
    private static final String TAG = "TavilySearch";
    private static final String BASE = "https://api.tavily.com";
    private static final long USAGE_TTL_MS = 120_000;

    private long usageCheckedAt = -USAGE_TTL_MS;
    private int remaining = Integer.MAX_VALUE;
    private int month;

    synchronized JSONArray search(String query, CancellationSignal signal) throws Failure {
        if (signal.isCanceled()) return new JSONArray();
        if (BuildConfig.TAVILY_API_KEY.isEmpty()) throw new Failure("API_KEY_MISSING");
        var calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        int period = calendar.get(Calendar.YEAR) * 12 + calendar.get(Calendar.MONTH);
        if (month != period) {
            month = period;
            remaining = Integer.MAX_VALUE;
            usageCheckedAt = -USAGE_TTL_MS;
        }
        try {
            long now = SystemClock.elapsedRealtime();
            if (now - usageCheckedAt >= USAGE_TTL_MS) {
                var usage = request("/usage", null, signal);
                if (signal.isCanceled()) return new JSONArray();
                remaining = Math.min(remaining, freeCredits(usage));
                usageCheckedAt = now;
                Log.i(TAG, "GET /usage HTTP 200 free plan verified");
            }
            if (remaining < 1) throw new Failure("QUOTA_EXCEEDED");
            var payload = new JSONObject().put("query", query).put("search_depth", "basic")
                    .put("auto_parameters", false).put("include_domains", new JSONArray().put("soundcloud.com"))
                    .put("include_domains_mode", "restrict").put("max_results", LIMIT)
                    .put("include_usage", true).put("include_answer", false).put("include_raw_content", false);
            if (signal.isCanceled()) return new JSONArray();
            remaining--;
            var data = request("/search", payload, signal);
            var usage = data.optJSONObject("usage");
            int credits = usage == null ? -1 : usage.optInt("credits", -1);
            remaining -= Math.max(0, credits - 1);
            var rows = data.getJSONArray("results");
            Log.i(TAG, "POST /search HTTP 200 credits=" + credits + " raw=" + rows.length());
            return rows;
        } catch (JSONException failure) {
            throw new Failure("INVALID_RESULT");
        }
    }

    static int freeCredits(JSONObject usage) throws Failure {
        var account = usage.optJSONObject("account");
        if (account == null) throw new Failure("FREE_PLAN_REQUIRED");
        String plan = account.optString("current_plan").toLowerCase(Locale.ROOT);
        int limit = account.optInt("plan_limit", -1);
        int used = account.optInt("plan_usage", -1);
        if ((!plan.equals("researcher") && !plan.equals("free")) || limit < 0 || used < 0
                || account.optInt("paygo_usage", -1) != 0 || !account.has("paygo_limit")
                || (!account.isNull("paygo_limit") && account.optInt("paygo_limit", -1) != 0)) {
            throw new Failure("FREE_PLAN_REQUIRED");
        }
        int available = limit - used;
        var key = usage.optJSONObject("key");
        if (key != null && !key.isNull("limit")) {
            int keyLimit = key.optInt("limit", -1);
            int keyUsed = key.optInt("usage", -1);
            if (keyLimit < 0 || keyUsed < 0) throw new Failure("FREE_PLAN_REQUIRED");
            available = Math.min(available, keyLimit - keyUsed);
        }
        return Math.max(0, available);
    }

    private JSONObject request(String path, JSONObject payload, CancellationSignal signal)
            throws Failure, JSONException {
        HttpsURLConnection connection = null;
        try {
            if (signal.isCanceled()) throw new Failure("NETWORK_ERROR");
            connection = (HttpsURLConnection) new URL(BASE + path).openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(12000);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setRequestProperty("Authorization", "Bearer " + BuildConfig.TAVILY_API_KEY);
            connection.setRequestProperty("Accept", "application/json");
            signal.setOnCancelListener(connection::disconnect);
            if (signal.isCanceled()) throw new Failure("NETWORK_ERROR");
            if (payload != null) {
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] data = payload.toString().getBytes(StandardCharsets.UTF_8);
                connection.setFixedLengthStreamingMode(data.length);
                try (var output = connection.getOutputStream()) { output.write(data); }
            }
            int status = connection.getResponseCode();
            if (status != 200) {
                String detail = "";
                if (status == 429 && connection.getErrorStream() != null) {
                    try (var input = connection.getErrorStream()) {
                        byte[] bytes = new byte[4096];
                        int size = input.read(bytes);
                        if (size > 0) detail = new String(bytes, 0, size, StandardCharsets.UTF_8);
                    } catch (IOException ignored) {
                        // The HTTP status is enough to report a rate limit.
                    }
                }
                throw new Failure(errorCode(status, detail));
            }
            var json = new StringBuilder();
            try (var reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                char[] buffer = new char[4096];
                for (int n; (n = reader.read(buffer)) != -1;) {
                    if (json.length() + n > 1_048_576) throw new Failure("INVALID_RESULT");
                    json.append(buffer, 0, n);
                }
            }
            return new JSONObject(json.toString());
        } catch (Failure failure) {
            throw failure;
        } catch (SocketTimeoutException failure) {
            throw new Failure("TIMEOUT");
        } catch (IOException failure) {
            throw new Failure("NETWORK_ERROR");
        } finally {
            signal.setOnCancelListener(null);
            if (connection != null) connection.disconnect();
        }
    }

    static String errorCode(int status, String detail) {
        String message = detail.toLowerCase(Locale.ROOT);
        if (status == 432 || status == 429 && (message.contains("quota")
                || message.contains("credit") || message.contains("usage limit"))) return "QUOTA_EXCEEDED";
        return switch (status) {
            case 429 -> "RATE_LIMITED";
            case 401, 403 -> "API_KEY_INVALID";
            case 408, 504 -> "TIMEOUT";
            default -> "NETWORK_ERROR";
        };
    }
}
