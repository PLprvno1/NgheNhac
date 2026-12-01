package com.example.nghenhac.data.download;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.lifecycle.Observer;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.download.DownloadManagerActivity;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class TransferService extends Service {
    private static final String CHANNEL = "download_progress";
    private static final int NOTIFICATION = 1707;
    private final Set<String> jobs = ConcurrentHashMap.newKeySet();
    private final Observer<List<DownloadTask>> changes = this::showProgress;
    private DownloadRepository repository;
    private NotificationManager notifications;
    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
    private int requests, lastStart;
    private volatile boolean destroyed;

    @Override public void onCreate() {
        super.onCreate();
        repository = MusicApplication.from(this).downloads;
        notifications = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(new NotificationChannel(CHANNEL,
                    getString(R.string.download_manager), NotificationManager.IMPORTANCE_LOW));
        }
        repository.tasks().observeForever(changes);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        lastStart = startId;
        ServiceCompat.startForeground(this, NOTIFICATION, notification().build(),
                Build.VERSION.SDK_INT >= 29 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC : 0);
        if (intent == null || intent.getStringExtra("key") == null) {
            if (requests == 0) stopSelfResult(startId);
            return START_NOT_STICKY;
        }
        requests++;
        var source = repository.resolver.resolve(intent.getStringExtra("key"));
        if (source == null) source = new DownloadSourceResolver.Source(intent.getStringExtra("key"), intent.getStringExtra("title"),
                intent.getStringExtra("url"));
        repository.submit(source, id -> {
            jobs.add(id);
            if (destroyed) repository.cancel(id);
        }, () -> main.post(() -> {
            if (--requests == 0) stopSelfResult(lastStart);
        }),intent.getStringExtra("refreshNonce"));
        return START_NOT_STICKY;
    }

    private NotificationCompat.Builder notification() {
        var open = new Intent(this, DownloadManagerActivity.class);
        var click = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_file_download)
                .setContentTitle(getString(R.string.download_manager)).setOngoing(true).setOnlyAlertOnce(true)
                .setContentIntent(click).setProgress(0, 0, true);
    }

    private void showProgress(List<DownloadTask> rows) {
        if (requests == 0) return;
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        DownloadTask current = rows.stream().filter(row -> jobs.contains(row.id) && row.pending()).findFirst().orElse(null);
        if (current == null) return;
        var notice = notification().setContentText(current.title);
        boolean converting = DownloadTask.CONVERTING.equals(current.state);
        if (converting) notice.setContentTitle(getString(R.string.download_converting));
        if (current.total > 0 && (converting || DownloadTask.DOWNLOADING.equals(current.state))) {
            notice.setProgress(100, (int) Math.min(100, current.bytes * 100 / current.total), false);
        }
        notifications.notify(NOTIFICATION, notice.build());
    }

    @Override public void onTimeout(int startId, int foregroundServiceType) { stopSelf(); }

    @Override public void onDestroy() {
        destroyed = true;
        repository.tasks().removeObserver(changes);
        for (String id : jobs) repository.cancel(id);
        super.onDestroy();
    }

    @Nullable @Override public IBinder onBind(Intent intent) { return null; }
}

