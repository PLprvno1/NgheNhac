package com.example.nghenhac.data.youtube;

import com.example.nghenhac.R;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.webkit.CookieManager;
import android.webkit.WebStorage;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public final class YouTubePrivacy {
    private static final String KEY = "youtubeConsentV1";

    private YouTubePrivacy() {}

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("privacy", Context.MODE_PRIVATE);
    }

    public static boolean accepted(Context context) {
        return preferences(context).getBoolean(KEY, false);
    }

    public static void requireConsent(AppCompatActivity activity, Runnable onAccept) {
        if (accepted(activity)) {
            onAccept.run();
        } else {
            show(activity, onAccept, () -> {});
        }
    }

    public static void show(AppCompatActivity activity, Runnable onAccept, Runnable onRevoke) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(R.string.youtube_privacy)
                .setMessage(Html.fromHtml(activity.getString(R.string.youtube_privacy_text),
                        Html.FROM_HTML_MODE_LEGACY))
                .setNegativeButton(android.R.string.cancel, null);
        if (accepted(activity)) {
            builder.setPositiveButton(R.string.revoke_youtube, (dialog, button) -> {
                preferences(activity).edit().remove(KEY).apply();
                YouTubeSearch.clearSession();
                onRevoke.run();
                CookieManager.getInstance().removeAllCookies(null);
                WebStorage.getInstance().deleteAllData();
            });
        } else {
            builder.setPositiveButton(R.string.accept_youtube, (dialog, button) -> {
                preferences(activity).edit().putBoolean(KEY, true).apply();
                onAccept.run();
            });
        }
        AlertDialog dialog = builder.show();
        TextView message = dialog.findViewById(android.R.id.message);
        if (message != null) {
            message.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }
}
