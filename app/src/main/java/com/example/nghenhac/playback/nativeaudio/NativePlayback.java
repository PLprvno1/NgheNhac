package com.example.nghenhac.playback.nativeaudio;

import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.OptIn;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionCommand;
import androidx.media3.session.SessionResult;
import androidx.media3.session.SessionToken;

import com.example.nghenhac.R;
import com.example.nghenhac.domain.model.MusicTrack;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

@OptIn(markerClass = UnstableApi.class)
public final class NativePlayback {
    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final MutableLiveData<PlaybackState> state = new MutableLiveData<>();
    private final MutableLiveData<QueueState> queue = new MutableLiveData<>();
    private final MutableLiveData<Integer> notice = new MutableLiveData<>();
    private final Runnable tick = this::publish;
    private final ArrayDeque<Consumer<MediaController>> pending = new ArrayDeque<>();
    private ListenableFuture<MediaController> connection;
    private MediaController controller;
    private boolean ready;
    private int clients;
    private boolean videoActive;
    private Runnable pauseService;

    public NativePlayback(Context context) {
        this.context = context.getApplicationContext();
    }

    public LiveData<PlaybackState> state() { return state; }
    public LiveData<QueueState> queue() { return queue; }
    public LiveData<Integer> notices() { return notice; }
    public void notice(Integer message) { notice.setValue(message); }

    public void connect() {
        clients++;
        if (connection == null) openController();
    }

    private void openController() {
        SessionToken token = new SessionToken(context, new ComponentName(context, AudioPlaybackService.class));
        var requested = new MediaController.Builder(context, token).setListener(new MediaController.Listener() {
            @Override public void onDisconnected(MediaController disconnected) {
                if (controller != disconnected) return;
                closeController();
                if (clients > 0) openController();
            }
        }).buildAsync();
        connection = requested;
        requested.addListener(() -> {
            if (connection != requested) return;
            try {
                MediaController connected = requested.get();
                controller = connected;
                controller.addListener(new Player.Listener() {
                    @Override public void onEvents(Player player, Player.Events events) {
                        if (controller != player) return;
                        if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                                Player.EVENT_REPEAT_MODE_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) {
                            queue.setValue(QueueState.read(player));
                        }
                        publish();
                    }
                });
                send(connected, command(QueueEdit.READY), accepted -> {
                    if (controller != connected) return;
                    if (!accepted) { connectionError(); return; }
                    ready = true;
                    queue.setValue(QueueState.read(connected));
                    while (!pending.isEmpty() && !videoActive) pending.removeFirst().accept(connected);
                    publish();
                });
            } catch (ExecutionException e) {
                connectionError();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                connectionError();
            }
        }, ContextCompat.getMainExecutor(context));
    }

    public void disconnect() {
        if (clients > 0 && --clients == 0) closeController();
    }

    private void closeController() {
        handler.removeCallbacks(tick);
        var future = connection;
        connection = null;
        controller = null;
        ready = false;
        pending.clear();
        if (future != null) MediaController.releaseFuture(future);
    }

    public void play(List<MusicTrack> source, MusicTrack selected) {
        List<MediaItem> items = new ArrayList<>();
        int initialIndex = -1;
        for (MusicTrack track : source) {
            MediaItem item = QueueMedia.fromTrack(track);
            if (item == null) continue;
            if (track == selected || (initialIndex < 0 && track.key.equals(selected.key))) initialIndex = items.size();
            items.add(item);
        }
        if (initialIndex < 0) return;
        int start = initialIndex;
        withController(player -> {
            player.setMediaItems(items, start, C.TIME_UNSET);
            player.prepare();
            player.play();
        });
    }

    public void toggle() {
        withController(player -> {
            if (player.getCurrentMediaItem() == null) return;
            if (player.getPlaybackState() == Player.STATE_ENDED) {
                player.seekToDefaultPosition();
                player.play();
            } else if (player.getPlayWhenReady()) {
                player.pause();
            } else {
                if (player.getPlaybackState() == Player.STATE_IDLE) player.prepare();
                player.play();
            }
        });
    }

    public void seek(long position) { withController(player -> player.seekTo(position)); }
    public void next() { withController(Player::seekToNextMediaItem); }
    public void previous() { withController(Player::seekToPrevious); }

    public void enqueue(MusicTrack track, boolean next, Consumer<Boolean> done) {
        MediaItem item = QueueMedia.fromTrack(track);
        if (item == null) { done.accept(false); return; }
        Bundle args = command(next ? QueueEdit.NEXT : QueueEdit.ADD);
        args.putBundle(QueueEdit.ITEM, item.toBundleIncludeLocalConfiguration());
        edit(args, done);
    }

    public void remove(String id, Consumer<Boolean> done) { edit(itemCommand(QueueEdit.REMOVE, id), done); }
    public void select(String id, Consumer<Boolean> done) { edit(itemCommand(QueueEdit.SELECT, id), done); }
    public void clearUpcoming(Consumer<Boolean> done) { edit(command(QueueEdit.CLEAR), done); }
    public void toggleShuffle() { edit(command(QueueEdit.SHUFFLE), null); }
    public void cycleRepeat() { edit(command(QueueEdit.REPEAT), null); }

    public void move(String id, String anchor, boolean after, Consumer<Boolean> done) {
        Bundle args = itemCommand(QueueEdit.MOVE, id);
        args.putString(QueueEdit.ANCHOR, anchor);
        args.putBoolean(QueueEdit.AFTER, after);
        edit(args, done);
    }

    private static Bundle command(String action) {
        Bundle args = new Bundle();
        args.putString(QueueEdit.ACTION, action);
        return args;
    }

    private static Bundle itemCommand(String action, String id) {
        Bundle args = command(action);
        args.putString(QueueEdit.ID, id);
        return args;
    }

    private void edit(Bundle args, Consumer<Boolean> done) {
        if (!withController(player -> send(player, args, done)) && done != null) done.accept(false);
    }

    private void send(MediaController player, Bundle args, Consumer<Boolean> done) {
        var result = player.sendCustomCommand(new SessionCommand(QueueEdit.COMMAND, Bundle.EMPTY), args);
        if (done == null) return;
        result.addListener(() -> {
            boolean success = false;
            try {
                success = result.get().resultCode == SessionResult.RESULT_SUCCESS;
            } catch (ExecutionException | java.util.concurrent.CancellationException ignored) {
                // Treat a lost connection as a failed command.
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            done.accept(success);
        }, ContextCompat.getMainExecutor(context));
    }

    public void attachService(Runnable service) { this.pauseService = service; }

    public void enterVideo() {
        videoActive = true;
        pauseForYouTube();
    }

    public void pauseForYouTube() {
        pending.clear();
        if (pauseService != null) pauseService.run();
    }

    public void leaveVideo() { videoActive = false; }
    boolean isVideoActive() { return videoActive; }

    private boolean withController(Consumer<MediaController> action) {
        if (videoActive) return false;
        if (controller != null && ready) {
            action.accept(controller);
            return true;
        }
        if (clients > 0 && pending.size() < 16) {
            pending.addLast(action);
            if (connection == null) openController();
            return true;
        }
        notice(R.string.queue_connection_error);
        return false;
    }

    private void publish() {
        handler.removeCallbacks(tick);
        if (controller == null) return;
        int status = controller.getPlaybackState();
        boolean present = controller.getCurrentMediaItem() != null;
        boolean seek = controller.isCurrentMediaItemSeekable();
        state.setValue(new PlaybackState(controller.getCurrentMediaItem(), controller.getCurrentPosition(),
                controller.getDuration(), controller.isPlaying(),
                controller.getPlayWhenReady() && status != Player.STATE_ENDED,
                status == Player.STATE_BUFFERING, seek, present && (seek || controller.hasPreviousMediaItem()),
                controller.hasNextMediaItem(), errorMessage(controller.getPlayerError())));
        if (controller.isPlaying()) handler.postDelayed(tick, 1000);
    }

    private static int errorMessage(PlaybackException error) {
        if (error == null) return 0;
        switch (error.errorCode) {
            case PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND:
            case PlaybackException.ERROR_CODE_IO_NO_PERMISSION:
                return R.string.queue_source_missing;
            case PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED:
            case PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES:
            case PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED:
                return R.string.queue_codec_error;
            default:
                return R.string.audio_error;
        }
    }

    private void connectionError() {
        closeController();
        notice(R.string.queue_connection_error);
        if (state.getValue() == null) {
            state.setValue(new PlaybackState(null, 0, 0, false, false, false,
                    false, false, false, R.string.queue_connection_error));
        }
        Log.w("NativePlayback", "MediaController unavailable");
    }
}
