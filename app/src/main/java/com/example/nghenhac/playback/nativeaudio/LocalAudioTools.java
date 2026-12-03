package com.example.nghenhac.playback.nativeaudio;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.audiofx.Visualizer;
import android.os.Handler;
import android.os.SystemClock;

import androidx.annotation.OptIn;
import androidx.core.content.ContextCompat;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;

import com.example.nghenhac.R;
import com.example.nghenhac.playback.nativeaudio.PlaybackTools.CaptureStatus;

@OptIn(markerClass = UnstableApi.class)
final class LocalAudioTools {
    private final Context context;
    private final PlaybackTools bridge;
    private final NativePlayback playback;
    private final ExoPlayer player;
    private final Handler main;
    private final PlaybackPcmSignal pcm;
    private final PlaybackPcmSignal.Listener pcmListener = this::onPcm;
    private final Runnable checkCapture = this::checkCapture;
    private final SleepTimer timer = new SleepTimer(SystemClock::elapsedRealtime);
    private final Runnable tick = this::onTick;
    final SessionEqualizer equalizer;
    private Visualizer visualizer;
    private PlaybackTools.SignalObserver signal;
    private CaptureStatus lastCapture;
    private int activeCaptureSession;
    private long lastPlatformEnergy;
    private boolean pcmActive, platformFrames;
    private boolean oldPauseAtEnd, localAvailable;

    LocalAudioTools(Context context, PlaybackTools bridge, NativePlayback playback, ExoPlayer player, Handler main,
                    PlaybackPcmSignal pcm) {
        this.context = context;
        this.bridge = bridge;
        this.playback = playback;
        this.player = player;
        this.main = main;
        this.pcm = pcm;
        equalizer = new SessionEqualizer(context, bridge.equalizer::setValue);
    }

    void sync() {
        boolean local = QueueMedia.isNative(QueueMedia.uri(player.getCurrentMediaItem())) && !playback.isEmbeddedPlaybackActive();
        if (localAvailable != local) {
            localAvailable = local;
            if (!local && (timer.timed() || timer.item() != null)) {
                cancelTimer();
                playback.notice(R.string.sleep_cancelled_source);
            }
            publishSleep();
        }
        int id = local ? player.getAudioSessionId() : 0;
        equalizer.session(id > 0 ? id : 0);
        refreshCapture(id);
        if (timer.expired()) onTick();
    }

    void startSleep(long duration) {
        if (!localAvailable) return;
        disarmEnd();
        timer.start(duration);
        onTick();
    }

    void endOfItem() {
        if (!localAvailable || player.getPlaybackState() == Player.STATE_ENDED) return;
        var item = player.getCurrentMediaItem();
        if (item == null) return;
        cancelTimer();
        oldPauseAtEnd = player.getPauseAtEndOfMediaItems();
        timer.endOf(item.mediaId);
        player.setPauseAtEndOfMediaItems(true);
        publishSleep();
    }

    void onTransition(String mediaId, int reason, boolean endPause) {
        String expected = timer.item();
        if (expected == null) return;
        if (endPause || player.getPlaybackState() == Player.STATE_ENDED) {
            cancelTimer();
        } else if (!expected.equals(mediaId) || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
            cancelTimer();
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK
                    || reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
                playback.notice(R.string.sleep_cancelled_item);
        }
    }

    void manualNavigation() {
        if (timer.item() == null) return;
        cancelTimer();
        playback.notice(R.string.sleep_cancelled_item);
    }

    void cancelTimer() {
        disarmEnd();
        timer.clear();
        main.removeCallbacks(tick);
        publishSleep();
    }

    private void disarmEnd() {
        if (timer.item() != null) player.setPauseAtEndOfMediaItems(oldPauseAtEnd);
    }

    private void onTick() {
        main.removeCallbacks(tick);
        if (timer.expired()) {
            timer.clear();
            player.pause();
        } else if (timer.timed()) main.postDelayed(tick, Math.min(timer.remaining(), 1000));
        publishSleep();
    }

    private void publishSleep() {
        bridge.sleep.setValue(new PlaybackTools.SleepState(localAvailable, timer.item() != null, timer.remaining()));
    }

    void capture(PlaybackTools.SignalObserver next) {
        if (signal != next) {
            stopCapture();
            lastCapture = null;
        }
        signal = next;
        refreshCapture(localAvailable ? player.getAudioSessionId() : 0);
    }

    private void refreshCapture(int id) {
        if (signal == null || !player.isPlaying() || id <= 0
                || ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) {
            stopCapture();
            status(CaptureStatus.WAITING);
            return;
        }
        if (id == activeCaptureSession) return;
        stopCapture();
        activeCaptureSession = id;
        lastPlatformEnergy = SystemClock.elapsedRealtime();
        pcm.listen(pcmListener);
        status(CaptureStatus.WAITING);
        main.postDelayed(checkCapture, 1200);
        try {
            visualizer = new Visualizer(id);
            int[] sizes = Visualizer.getCaptureSizeRange();
            int size = Math.max(sizes[0], Math.min(1024, sizes[1]));
            if (visualizer.setCaptureSize(size) != Visualizer.SUCCESS
                    || visualizer.setScalingMode(Visualizer.SCALING_MODE_AS_PLAYED) != Visualizer.SUCCESS
                    || visualizer.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                        @Override public void onWaveFormDataCapture(Visualizer source, byte[] bytes, int rate) {
                            if (source != visualizer || signal == null) return;
                            for (byte value : bytes) {
                                if (Math.abs((value & 255) - 128) <= 1) continue;
                                lastPlatformEnergy = SystemClock.elapsedRealtime();
                                break;
                            }
                            platformFrames = true;
                            status(CaptureStatus.CAPTURING);
                            signal.frame(bytes, rate / 1000, false);
                        }
                        @Override public void onFftDataCapture(Visualizer source, byte[] bytes, int rate) {
                            if (source == visualizer && signal != null) signal.frame(bytes, rate / 1000, true);
                        }
                    }, Math.min(25_000, Visualizer.getMaxCaptureRate()), true, true) != Visualizer.SUCCESS
                    || visualizer.setEnabled(true) != Visualizer.SUCCESS) {
                releasePlatform();
            }
        } catch (RuntimeException failure) { releasePlatform(); }
    }

    private void onPcm(byte[] wave, byte[] fft, int rate, int peak) {
        if (activeCaptureSession <= 0 || signal == null) return;
        if (!pcmActive && (visualizer == null
                || (peak > 2 && SystemClock.elapsedRealtime() - lastPlatformEnergy >= 800))) {
            pcmActive = true;
            releasePlatform();
        }
        if (pcmActive) {
            status(CaptureStatus.CAPTURING);
            signal.frame(wave, rate, false);
            signal.frame(fft, rate, true);
        }
    }

    private void checkCapture() {
        if (!pcmActive && !platformFrames) status(CaptureStatus.NOT_SUPPORTED);
    }

    private void status(CaptureStatus next) {
        if (signal != null && lastCapture != next) {
            lastCapture = next;
            signal.status(next);
        }
    }

    private void releasePlatform() {
        if (visualizer != null) {
            Visualizer old = visualizer;
            visualizer = null;
            try { old.setEnabled(false); } catch (RuntimeException ignored) {}
            old.release();
        }
    }

    private void stopCapture() {
        releasePlatform();
        pcm.listen(null);
        main.removeCallbacks(checkCapture);
        activeCaptureSession = 0;
        pcmActive = false;
        platformFrames = false;
    }

    void close() {
        cancelTimer();
        stopCapture();
        signal = null;
        equalizer.release();
        bridge.detach(this);
    }
}
