package com.example.nghenhac.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.TransitionDrawable;
import android.animation.ValueAnimator;
import android.os.Build;
import android.net.Uri;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import javax.net.ssl.HttpsURLConnection;

public final class Ui {
    private static final ExecutorService images = Executors.newFixedThreadPool(3);

    private Ui() {}

    public static void applySystemInsets(View view) {
        applySystemInsets(view, visible -> {});
    }

    public static void applySystemInsets(View view, Consumer<Boolean> keyboardVisibility) {
        Insets padding = Insets.of(view.getPaddingLeft(), view.getPaddingTop(),
                view.getPaddingRight(), view.getPaddingBottom());
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            var controller = ViewCompat.getWindowInsetsController(v);
            boolean light = (v.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    != Configuration.UI_MODE_NIGHT_YES;
            if (controller != null) {
                controller.setAppearanceLightStatusBars(light);
                controller.setAppearanceLightNavigationBars(light);
            }
            Insets edges = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(edges.left + padding.left, edges.top + padding.top,
                    edges.right + padding.right, edges.bottom + padding.bottom);
            keyboardVisibility.accept(insets.isVisible(WindowInsetsCompat.Type.ime()));
            return WindowInsetsCompat.CONSUMED;
        });
    }

    public static void openExternal(AppCompatActivity activity, Uri uri) {
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity, R.string.no_external_app, Toast.LENGTH_SHORT).show();
        }
    }

    public static void openVideo(AppCompatActivity activity, String videoId) {
        openVideo(activity, videoId, null, null);
    }

    public static void openVideo(AppCompatActivity activity, String videoId, String title, String channel) {
        YouTubePrivacy.requireConsent(activity, () -> activity.startActivity(
                new Intent(activity, YouTubePlayerActivity.class).putExtra(YouTubePlayerActivity.VIDEO_ID, videoId)
                        .putExtra(YouTubePlayerActivity.VIDEO_TITLE, title)
                        .putExtra(YouTubePlayerActivity.VIDEO_CHANNEL, channel)));
    }

    public static void openOnlineTrack(AppCompatActivity activity, MusicTrack track, java.util.List<MusicTrack> source) {
        if (track.capabilities.embeddedVideo) {
            YouTubePrivacy.requireConsent(activity, () -> YouTubePlayerActivity.open(activity, track, source));
        } else if (track.sourceUri != null) {
            MusicApplication.from(activity).playback.pauseForYouTube();
            openExternal(activity, Uri.parse(track.sourceUri));
        }
    }

    public static void linkYouTubeBrand(AppCompatActivity activity, View brand) {
        brand.setOnClickListener(v -> openExternal(activity, Uri.parse("https://www.youtube.com/")));
    }

    public static String or(Context context, CharSequence value, int placeholder) {
        return value == null || value.length() == 0 ? context.getString(placeholder) : value.toString();
    }

    public static String time(Context context, long milliseconds) {
        return milliseconds < 0 ? context.getString(R.string.unknown_time)
                : DateUtils.formatElapsedTime(milliseconds / 1000);
    }

    public static void cover(ImageView view, String artwork, String localAudio) {
        view.setClipToOutline(true);
        view.setImageResource(R.drawable.artwork_placeholder);
        Object load = new Object();
        view.setTag(load);
        if (artwork == null && localAudio == null) return;
        Context context = view.getContext().getApplicationContext();
        images.execute(() -> {
            Bitmap bitmap = readCover(context, artwork, localAudio);
            if (bitmap != null) ContextCompat.getMainExecutor(context).execute(() -> {
                if (!Objects.equals(view.getTag(), load)) return;
                if (motionsEnabled() && view.isShown()) {
                    var transition = new TransitionDrawable(new android.graphics.drawable.Drawable[]{
                            view.getDrawable(), new BitmapDrawable(view.getResources(), bitmap)});
                    transition.setCrossFadeEnabled(true);
                    view.setImageDrawable(transition);
                    transition.startTransition(170);
                } else {
                    view.setImageBitmap(bitmap);
                }
            });
        });
    }

    public static boolean motionsEnabled() {
        return Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled();
    }

    private static Bitmap readCover(Context context, String artwork, String localAudio) {
        try {
            if (isYouTubeArtwork(artwork)) {
                HttpsURLConnection connection = (HttpsURLConnection) new URL(artwork).openConnection();
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setUseCaches(false);
                connection.setInstanceFollowRedirects(false);
                try (InputStream body = connection.getInputStream()) {
                    return BitmapFactory.decodeStream(body);
                } finally {
                    connection.disconnect();
                }
            }
            if (localAudio != null) {
                byte[] picture = LocalMusicProvider.embeddedArtwork(context, Uri.parse(localAudio));
                if (picture == null) return null;
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(picture, 0, picture.length, options);
                options.inJustDecodeBounds = false;
                options.inSampleSize = Math.max(1, Math.max(options.outWidth, options.outHeight) / 640);
                return BitmapFactory.decodeByteArray(picture, 0, picture.length, options);
            }
        } catch (IOException | RuntimeException ignored) {
            // Artwork is optional and the placeholder remains visible.
        }
        return null;
    }

    private static boolean isYouTubeArtwork(String artwork) {
        if (artwork == null) return false;
        Uri address = Uri.parse(artwork);
        String host = address.getHost();
        return "https".equals(address.getScheme()) && ("i.ytimg.com".equals(host)
                || "yt3.googleusercontent.com".equals(host) || "yt3.ggpht.com".equals(host));
    }
}
