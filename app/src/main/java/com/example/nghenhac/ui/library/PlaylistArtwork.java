package com.example.nghenhac.ui.library;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.PlaylistEntity;
import com.example.nghenhac.data.local.LocalMusicProvider;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class PlaylistArtwork {
    private static final ExecutorService IMAGES = Executors.newFixedThreadPool(2);
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(6 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getAllocationByteCount(); }
    };
    private static final int SIZE = 384;

    private PlaylistArtwork() {}

    static void bind(ImageView view, PlaylistEntity playlist) {
        view.setClipToOutline(true);
        var app = MusicApplication.from(view.getContext());
        // TASK 19A: playlist ids repeat across account databases, so the cache key carries the account scope.
        String key = app.account.scope().id() + ":" + playlist.id + ":" + playlist.updatedAt + ":" + playlist.coverRevision;
        if (key.equals(view.getTag())) return;
        view.setTag(key);
        view.setImageResource(R.drawable.artwork_placeholder);
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        var reference = new WeakReference<>(view);
        var personal = app.personal;
        IMAGES.execute(() -> {
            Bitmap artwork;
            try {
                byte[] chosen = playlist.coverRevision == null ? null : personal.cover(playlist.id);
                artwork = chosen == null ? collage(app, personal, playlist.id)
                        : BitmapFactory.decodeByteArray(chosen, 0, chosen.length);
            } catch (RuntimeException ignored) { return; }
            if (artwork == null) return;
            CACHE.put(key, artwork);
            ContextCompat.getMainExecutor(app).execute(() -> {
                ImageView target = reference.get();
                if (target != null && key.equals(target.getTag())) target.setImageBitmap(artwork);
            });
        });
    }

    static byte[] importCover(Context context, Uri uri) throws IOException {
        var options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) throw new IOException("Image bounds");
        options.inSampleSize = sample(options);
        options.inJustDecodeBounds = false;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            Bitmap image = BitmapFactory.decodeStream(input, null, options);
            if (image == null) throw new IOException("Image decode");
            Bitmap result = square(image);
            image.recycle();
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            boolean success = result.compress(Bitmap.CompressFormat.JPEG, 86, data);
            result.recycle();
            if (!success || data.size() > 256 * 1024) throw new IOException("Image size");
            return data.toByteArray();
        }
    }

    private static Bitmap collage(MusicApplication app, com.example.nghenhac.data.repository.PersonalLibrary personal, long id) {
        var images = new ArrayList<Bitmap>(4);
        var visited = new HashSet<String>();
        for (var track : personal.coverTracks(id)) {
            if (!visited.add(track.sourceUri)) continue;
            byte[] bytes = LocalMusicProvider.embeddedArtwork(app, Uri.parse(track.sourceUri));
            if (bytes == null) continue;
            var options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
            options.inSampleSize = sample(options);
            options.inJustDecodeBounds = false;
            Bitmap image = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
            if (image != null) images.add(image);
            if (images.size() == 4) break;
        }
        if (images.isEmpty()) return null;
        if (images.size() == 1) {
            Bitmap art = square(images.get(0));
            images.get(0).recycle();
            return art;
        }
        var art = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(art);
        canvas.drawColor(app.getColor(R.color.ds_hero));
        int half = SIZE / 2;
        for (int i = 0; i < 4; i++) {
            int x = (i % 2) * half, y = (i / 2) * half;
            if (i < images.size()) {
                paint(canvas, images.get(i), new Rect(x, y, x + half, y + half));
                images.get(i).recycle();
            } else {
                var placeholder = androidx.appcompat.content.res.AppCompatResources.getDrawable(app, R.drawable.artwork_placeholder);
                if (placeholder != null) {
                    placeholder.setBounds(x, y, x + half, y + half);
                    placeholder.draw(canvas);
                }
            }
        }
        return art;
    }

    private static Bitmap square(Bitmap source) {
        var image = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        paint(new Canvas(image), source, new Rect(0, 0, SIZE, SIZE));
        return image;
    }

    private static void paint(Canvas canvas, Bitmap source, Rect destination) {
        int side = Math.min(source.getWidth(), source.getHeight());
        int left = (source.getWidth() - side) / 2, top = (source.getHeight() - side) / 2;
        canvas.drawBitmap(source, new Rect(left, top, left + side, top + side), destination,
                new Paint(Paint.FILTER_BITMAP_FLAG));
    }

    private static int sample(BitmapFactory.Options options) {
        int size = Math.max(options.outWidth, options.outHeight), sample = 1;
        while (size / sample > SIZE * 2) sample *= 2;
        return sample;
    }
}
