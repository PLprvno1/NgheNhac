package com.example.nghenhac.data.local;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;

/** Bundles a burst of MediaStore notifications into one library refresh. */
public final class LocalMediaObserver {
    private final Context context;
    private final Runnable refresh;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean registered;
    private final ContentObserver observer = new ContentObserver(main) {
        @Override public void onChange(boolean selfChange) {
            main.removeCallbacks(refresh);
            main.postDelayed(refresh, 500);
        }
    };

    public LocalMediaObserver(Context context, Runnable refresh) {
        this.context = context;
        this.refresh = refresh;
    }

    public void start() {
        if (registered) return;
        try {
            context.getContentResolver().registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer);
            registered = true;
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                for (String volume : MediaStore.getExternalVolumeNames(context)) {
                    context.getContentResolver().registerContentObserver(
                            MediaStore.Audio.Media.getContentUri(volume), true, observer);
                }
            }
        } catch (SecurityException ignored) {
            // The activity still refreshes on resume and after a user grant.
        }
    }

    public void stop() {
        if (registered) context.getContentResolver().unregisterContentObserver(observer);
        registered = false;
        main.removeCallbacks(refresh);
    }
}

