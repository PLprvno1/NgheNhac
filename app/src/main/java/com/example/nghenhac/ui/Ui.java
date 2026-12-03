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
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.lang.ref.WeakReference;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.net.ssl.HttpsURLConnection;

public final class Ui {
    private static final ExecutorService images = new ThreadPoolExecutor(3, 3, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(64));
    private static final AtomicLong artworkGeneration = new AtomicLong();
    private static final ConcurrentHashMap<CoverKey, FutureTask<Bitmap>> inFlight = new ConcurrentHashMap<>();
    private record CoverKey(String artwork, String audio, long generation) {}
    private record CoverLoad<T>(CoverKey key, Function<Bitmap, T> analyze, Consumer<T> callback) {}
    private record CachedCover(Bitmap bitmap,long loadedAt) {}
    private static final android.util.LruCache<CoverKey,CachedCover> artworkCache=
            new android.util.LruCache<>(8*1024*1024){
                @Override protected int sizeOf(CoverKey key,CachedCover value){
                    return value.bitmap()==null?4096:value.bitmap().getAllocationByteCount();
                }
            };
    public static void clearArtworkCache() {
        artworkGeneration.incrementAndGet();
        artworkCache.evictAll();
    }
    public static void cancelCover(ImageView view){view.setTag(null);view.setImageResource(R.drawable.artwork_placeholder);}
    public static void pulse(View view){
        if(!motionsEnabled())return;
        view.animate().cancel();view.setScaleX(.9f);view.setScaleY(.9f);
        view.animate().scaleX(1).scaleY(1).setDuration(180).start();
    }

    private Ui() {}

    public static com.google.android.material.chip.Chip choice(
            com.google.android.material.chip.ChipGroup group, CharSequence label, boolean selected, Runnable action) {
        var context = group.getContext();
        var chip = new com.google.android.material.chip.Chip(context);
        chip.setId(View.generateViewId());
        chip.setText(label);
        styleChoice(chip);
        group.addView(chip);
        if (selected) group.check(chip.getId());
        chip.setOnClickListener(v -> action.run());
        return chip;
    }

    /** Single choice-chip look shared by Home, Search, Library and player sheets (TASK 18A). */
    public static void styleChoice(com.google.android.material.chip.Chip chip) {
        var context = chip.getContext();
        chip.setCheckable(true);
        chip.setCheckedIconVisible(false);
        chip.setChipBackgroundColor(context.getColorStateList(R.color.source_fill));
        chip.setChipStrokeColor(context.getColorStateList(R.color.chip_stroke));
        chip.setChipStrokeWidth(context.getResources().getDisplayMetrics().density);
        chip.setTextColor(context.getColorStateList(R.color.source_ink));
        chip.setEnsureMinTouchTargetSize(true);
    }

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

    private static final java.util.WeakHashMap<AppCompatActivity,Object> openings=new java.util.WeakHashMap<>();
    public static void favorite(ImageView button, boolean saved) {
        button.setSelected(saved);
        button.setContentDescription(button.getContext().getString(saved ? R.string.favorite_remove : R.string.favorite_add));
        button.setImageResource(saved ? R.drawable.ic_nav_heart : R.drawable.ic_favorite_outline);
    }

    public static void cancelTrackOpening(AppCompatActivity activity) {
        openings.remove(activity);
        com.example.nghenhac.playback.soundcloud.SoundCloudNativeLauncher.cancel(activity);
    }

    public static void openLocalFirst(AppCompatActivity activity,String directKey,Runnable online){
        cancelTrackOpening(activity);
        Object token=new Object();openings.put(activity,token);
        var app=com.example.nghenhac.app.MusicApplication.from(activity);
        app.downloads.resolve(directKey,row->{
            if(openings.get(activity)!=token || activity.isFinishing() || activity.isDestroyed()
                || !activity.getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))return;
            openings.remove(activity);
            if(row!=null && com.example.nghenhac.data.download.DownloadTask.COMPLETED.equals(row.state)){
                com.example.nghenhac.ui.download.OfflineMusicActivity.open(activity,row.trackKey,false);
            }else online.run();
        });
    }
    public static void openOnlineTrack(AppCompatActivity activity, MusicTrack track, java.util.List<MusicTrack> source) {
        openLocalFirst(activity,"YTDLP_YOUTUBE:"+track.key.id,()->openOnlineTrackOnly(activity,track,source));
    }
    private static void openOnlineTrackOnly(AppCompatActivity activity,MusicTrack track,java.util.List<MusicTrack> source){
        if (track.capabilities.embeddedVideo) {
            YouTubePrivacy.requireConsent(activity, () -> YouTubePlayerActivity.open(activity, track, source));
        } else {
            int message = track.availability == MusicTrack.Availability.REGION_BLOCKED
                    ? R.string.youtube_region_block : track.availability == MusicTrack.Availability.EMBED_DISABLED
                    ? R.string.youtube_embed_disabled : R.string.player_unavailable;
            Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
        }
    }

    public static String or(Context context, CharSequence value, int placeholder) {
        return value == null || value.length() == 0 ? context.getString(placeholder) : value.toString();
    }

    public static String time(Context context, long milliseconds) {
        return milliseconds < 0 ? context.getString(R.string.unknown_time)
                : DateUtils.formatElapsedTime(milliseconds / 1000);
    }

    public static void cover(ImageView view, String artwork, String localAudio) {
        cover(view, artwork, localAudio, bitmap -> null, value -> {});
    }

    public static <T> void cover(ImageView view, String artwork, String localAudio,
                                 Function<Bitmap, T> analyze, Consumer<T> result) {
        view.setClipToOutline(true);
        CoverKey key = new CoverKey(artwork, localAudio, artworkGeneration.get());
        Object previous = view.getTag();
        if (!(previous instanceof CoverLoad<?> old) || !old.key().equals(key)) {
            view.setImageResource(R.drawable.artwork_placeholder);
        }
        CoverLoad<T> load = new CoverLoad<>(key, analyze, result);
        view.setTag(load);
        if (artwork == null && localAudio == null) return;
        Context context = view.getContext().getApplicationContext();
        WeakReference<ImageView> target = new WeakReference<>(view);
        WeakReference<CoverLoad<T>> binding = new WeakReference<>(load);
        try {
            images.execute(() -> {
                if (binding.get() == null || key.generation() != artworkGeneration.get()) return;
                Bitmap bitmap = loadBitmap(context, key);
                CoverLoad<T> request = binding.get();
                if (request == null) return;
                T value = request.analyze().apply(bitmap);
                ContextCompat.getMainExecutor(context).execute(() -> {
                    ImageView attached = target.get();
                    CoverLoad<T> current = binding.get();
                    if (attached == null || current == null || attached.getTag() != current
                            || key.generation() != artworkGeneration.get()) return;
                    current.callback().accept(value);
                    if (bitmap == null) return;
                    if (motionsEnabled() && attached.isShown()) {
                        var transition = new TransitionDrawable(new android.graphics.drawable.Drawable[]{
                                attached.getDrawable(), new BitmapDrawable(attached.getResources(), bitmap)});
                        transition.setCrossFadeEnabled(true);
                        attached.setImageDrawable(transition);
                        transition.startTransition(170);
                    } else {
                        attached.setImageBitmap(bitmap);
                    }
                });
            });
        } catch (RejectedExecutionException ignored) {
            // An overloaded artwork queue keeps the placeholder until this view binds again.
        }
    }

    private static Bitmap loadBitmap(Context context, CoverKey key) {
        CachedCover cached = artworkCache.get(key);
        long now = android.os.SystemClock.elapsedRealtime();
        if (cached != null && now - cached.loadedAt() < (cached.bitmap() == null ? 5_000 : 60_000)) {
            return cached.bitmap();
        }
        var candidate = new FutureTask<>(() -> {
            Bitmap bitmap = readCover(context, key.artwork(), key.audio());
            if (key.generation() == artworkGeneration.get()) {
                artworkCache.put(key, new CachedCover(bitmap, android.os.SystemClock.elapsedRealtime()));
            }
            return bitmap;
        });
        FutureTask<Bitmap> existing = inFlight.putIfAbsent(key, candidate);
        try {
            if (existing != null) return existing.get();
            candidate.run();
            return candidate.get();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException ignored) {
            // Optional artwork stays on the placeholder.
        } finally {
            if (existing == null) inFlight.remove(key, candidate);
        }
        return null;
    }

    /** Wrap-content preview inside a parent ScrollView; the parent owns the gesture. */
    public static androidx.recyclerview.widget.LinearLayoutManager staticRows(Context context){
        return new androidx.recyclerview.widget.LinearLayoutManager(context){
            @Override public boolean canScrollVertically(){return false;}
        };
    }

    public static void text(android.widget.TextView view,CharSequence value){
        if(!android.text.TextUtils.equals(view.getText(),value))view.setText(value);
    }

    public static boolean motionsEnabled() {
        return Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled();
    }

    private static Bitmap readCover(Context context, String artwork, String localAudio) {
        // TASK15A: cover saved beside a completed download (app-private, verified at download time).
        byte[] saved = com.example.nghenhac.data.download.DownloadArtwork.read(context, artwork);
        if (saved != null) {
            Bitmap decoded = decodeThumbnail(saved);
            if (decoded != null) return decoded;
        }
        if (isYouTubeArtwork(artwork)
                    || com.example.nghenhac.playback.soundcloud.SoundCloudEmbedClient.isThumbnail(artwork)) {
            try {
                HttpsURLConnection connection = (HttpsURLConnection) new URL(artwork).openConnection();
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setUseCaches(false);
                connection.setInstanceFollowRedirects(false);
                try (InputStream body = connection.getInputStream()) {
                    var bytes=new java.io.ByteArrayOutputStream();
                    byte[] buffer=new byte[8192];int count;
                    while((count=body.read(buffer))!=-1){
                        if (bytes.size() + count > 4 * 1024 * 1024) throw new IOException("Artwork exceeds size limit");
                        bytes.write(buffer,0,count);
                    }
                    Bitmap decoded = decodeThumbnail(bytes.toByteArray());
                    if (decoded != null) return decoded;
                } finally {
                    connection.disconnect();
                }
            } catch (IOException | RuntimeException ignored) {
                // Local embedded artwork can still be used when the remote thumbnail fails.
            }
        }
        try {
            if (localAudio != null && "content".equals(Uri.parse(localAudio).getScheme())) {
                byte[] picture = LocalMusicProvider.embeddedArtwork(context, Uri.parse(localAudio));
                if (picture == null) return null;
                return decodeThumbnail(picture);
            }
        } catch (RuntimeException ignored) {
            // Artwork is optional and the placeholder remains visible.
        }
        return null;
    }

    static Bitmap decodeThumbnail(byte[] picture){
        BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(picture,0,picture.length,options);
        if(options.outWidth<=0 || options.outHeight<=0)return null;
        int sample=1;while(Math.max(options.outWidth,options.outHeight)/sample>640)sample*=2;
        options.inJustDecodeBounds=false;options.inSampleSize=sample;
        return BitmapFactory.decodeByteArray(picture,0,picture.length,options);
    }

    private static boolean isYouTubeArtwork(String artwork) {
        if (artwork == null) return false;
        Uri address = Uri.parse(artwork);
        String host = address.getHost();
        return "https".equals(address.getScheme()) && ("i.ytimg.com".equals(host)
                || "yt3.googleusercontent.com".equals(host) || "yt3.ggpht.com".equals(host));
    }
}
