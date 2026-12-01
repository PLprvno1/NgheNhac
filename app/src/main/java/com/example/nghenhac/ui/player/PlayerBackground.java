package com.example.nghenhac.ui.player;

import android.animation.ValueAnimator;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.example.nghenhac.R;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.settings.Appearance;

import java.util.Objects;

public final class PlayerBackground {
    private static final ArtworkPalette.Cache CACHE = new ArtworkPalette.Cache(32);
    private final View root;
    private final GradientDrawable gradient;
    private final int[] fallback;
    private final boolean dark;
    private int[] colors;
    private ValueAnimator animation;
    private String artKey;
    private String lastArtwork;
    private boolean initialized;
    private boolean lastEnabled;

    public PlayerBackground(View root) {
        this.root = root;
        var context = root.getContext();
        fallback = new int[]{ContextCompat.getColor(context, R.color.ds_hero),
                ContextCompat.getColor(context, R.color.ds_panel), ContextCompat.getColor(context, R.color.ds_canvas)};
        dark = (root.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        colors = fallback;
        gradient = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fallback);
        root.setBackground(gradient);
    }

    public void render(ImageView view, String artwork, String audioUri) {
        boolean enabled = Appearance.dynamicColor(root.getContext()) && audioUri != null;
        if (initialized && Objects.equals(artKey, audioUri) && Objects.equals(lastArtwork, artwork)
                && lastEnabled == enabled) return;
        initialized = true;
        artKey = audioUri;
        lastArtwork = artwork;
        lastEnabled = enabled;
        if (enabled) {
            String key = audioUri + "\n" + (artwork == null ? "" : artwork);
            ArtworkPalette cached = CACHE.get(key);
            if (cached == null) apply(fallback, false);
            else update(cached);
            Ui.cover(view, artwork, audioUri, bitmap -> {
                if (bitmap == null) return null;
                ArtworkPalette palette = CACHE.get(key);
                if (palette != null) return palette;
                Bitmap reduced = Bitmap.createScaledBitmap(bitmap, 32, 32, true);
                int[] pixels = new int[32 * 32];
                reduced.getPixels(pixels, 0, 32, 0, 0, 32, 32);
                if (reduced != bitmap) reduced.recycle();
                palette = ArtworkPalette.extract(pixels);
                CACHE.put(key, palette);
                return palette;
            }, palette -> {
                if (cached == null || palette == null) update(palette);
            });
        } else {
            apply(fallback, false);
            Ui.cover(view, artwork, audioUri);
        }
    }

    private void update(ArtworkPalette palette) {
        if (palette == null) {
            apply(fallback, false);
            return;
        }
        int top = ColorUtils.blendARGB(palette.dominant, palette.darkVibrant, .35f);
        apply(new int[]{surface(top, dark ? .34f : .16f),
                surface(palette.muted, dark ? .15f : .08f), fallback[2]}, true);
    }

    private int surface(int artwork, float amount) {
        int base = fallback[2];
        int blended = ColorUtils.blendARGB(base, artwork, amount);
        int text = root.getContext().getColor(R.color.ds_muted);
        while (ColorUtils.calculateContrast(text, blended) < 4.5 && amount > .02f) {
            amount *= .82f;
            blended = ColorUtils.blendARGB(base, artwork, amount);
        }
        return blended;
    }

    private void apply(int[] next, boolean animate) {
        if (animation != null) {
            animation.cancel();
            animation = null;
        }
        if (!animate || !Ui.motionsEnabled() || !root.isShown()) {
            colors = next;
            gradient.setColors(next);
            return;
        }
        int[] start = colors;
        animation = ValueAnimator.ofFloat(0, 1);
        animation.setDuration(320);
        animation.addUpdateListener(value -> {
            float fraction = (float) value.getAnimatedValue();
            colors = new int[]{ColorUtils.blendARGB(start[0], next[0], fraction),
                    ColorUtils.blendARGB(start[1], next[1], fraction), next[2]};
            gradient.setColors(colors);
        });
        animation.start();
    }

    public void stop() {
        if (animation != null) {
            animation.end();
            animation = null;
        }
    }
}
