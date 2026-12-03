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
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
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
    private final PlaybackOwnership ownership=new PlaybackOwnership();
    private final MutableLiveData<OnlinePlaybackState> online=new MutableLiveData<>();
    public LiveData<OnlinePlaybackState> onlineState(){return online;}
    public PlaybackOwnership.Source activeSource(){return ownership.source();}
    public boolean nativeActive(){return !ownership.embedded();}
    public long enterEmbeddedPlayback(Object owner,PlaybackOwnership.Source source,Runnable stop){
        boolean same=embeddedOwner==owner;
        long generation=ownership.enter(owner,source);
        if(!same)enterEmbeddedPlaybackInternal(owner,stop);
        return generation;
    }
    public boolean publishOnline(Object owner,long token,OnlinePlaybackState value){
        if(!ownership.accepts(owner,token) || value.sessionId()!=token || value.source()!=ownership.source())return false;
        online.setValue(value);return true;
    }
    private Object embeddedOwner;
    private Runnable stopEmbedded;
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
                    while (!pending.isEmpty() && !isEmbeddedPlaybackActive()) pending.removeFirst().accept(connected);
                    publish();
                });
            } catch (ExecutionException | java.util.concurrent.CancellationException e) {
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
        var last=state.getValue();
        if(last!=null)state.setValue(new PlaybackState(last.item,last.positionMs,last.durationMs,false,false,false,
            false,false,false,0,last.speed,false,false,false,Player.STATE_IDLE));
    }

    public void play(List<MusicTrack> source, MusicTrack selected) {
        List<MediaItem> items = new ArrayList<>();
        int initialIndex = -1;
        boolean identityMatched=false;
        for (MusicTrack track : source) {
            MediaItem item = QueueMedia.fromTrack(track);
            if (item == null) continue;
            if(track==selected && !identityMatched){initialIndex=items.size();identityMatched=true;}
            else if(initialIndex<0 && track.key.equals(selected.key))initialIndex=items.size();
            items.add(item);
        }
        if (initialIndex < 0) return;
        playItems(items, initialIndex);
    }

    /** TASK15: replace the queue with prepared native items (e.g. SoundCloud stream items) and play. */
    public boolean playNativeItems(List<MediaItem> items, int start) {
        return playNativeItems(items, start, null);
    }

    public boolean playNativeItems(List<MediaItem> items, int start, Boolean shuffled) {
        if (items == null || start < 0 || start >= items.size()) return false;
        for (MediaItem item : items) if (!QueueMedia.isNative(QueueMedia.uri(item))) return false;
        // Callers such as the SoundCloud link activity hold no controller; borrow one until the command ran.
        boolean temporary = clients == 0;
        if (temporary) connect();
        boolean accepted = playItems(items, start, shuffled);
        if (temporary) {
            Runnable release = new Runnable() {
                private boolean done;
                @Override public void run() {
                    if (done) return;
                    done = true;
                    disconnect();
                }
            };
            if (accepted) withController(player -> handler.post(release));
            handler.postDelayed(release, 20_000);
        }
        return accepted;
    }

    boolean playItems(List<MediaItem> items, int start) {
        return playItems(items, start, null);
    }

    private boolean playItems(List<MediaItem> items, int start, Boolean shuffled) {
        selectNativeSource();
        return withController(player -> {
            if (shuffled != null) player.setShuffleModeEnabled(shuffled);
            player.setMediaItems(items, start, C.TIME_UNSET);
            player.prepare();
            player.play();
        });
    }

    public void playCollection(List<MusicTrack> tracks, int start, boolean shuffled) {
        List<MediaItem> items = new ArrayList<>();
        for (MusicTrack track : tracks) {
            MediaItem item = QueueMedia.fromTrack(track);
            if (item == null) return;
            items.add(item);
        }
        if (start < 0 || start >= items.size()) return;
        selectNativeSource();
        withController(player -> {
            player.setShuffleModeEnabled(shuffled);
            player.setMediaItems(items, start, C.TIME_UNSET);
            player.prepare();
            player.play();
        });
    }

    public void resumeItem(String mediaId) {
        if (!isCurrent(mediaId)) return;
        if (controller.getPlaybackState() == Player.STATE_ENDED) return;
        if (controller.getPlaybackState() == Player.STATE_IDLE) controller.prepare();
        controller.play();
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

    public void skipBy(String mediaId, int deltaMs) {
        if (!isCurrent(mediaId) || !QueueMedia.isNative(QueueMedia.uri(controller.getCurrentMediaItem()))) return;
        Bundle args = itemCommand(QueueEdit.SKIP_BY, mediaId);
        args.putInt(QueueEdit.DELTA, deltaMs);
        send(controller, args, null);
    }

    public void setSpeed(String mediaId, float speed) {
        if (isCurrent(mediaId) && PlaybackControls.SPEEDS.contains(speed)
                && QueueMedia.isNative(QueueMedia.uri(controller.getCurrentMediaItem()))
                && controller.isCommandAvailable(Player.COMMAND_SET_SPEED_AND_PITCH)) {
            controller.setPlaybackParameters(new PlaybackParameters(speed, 1f));
        }
    }

    public long positionInItem(String mediaId) {
        return isCurrent(mediaId) ? controller.getCurrentPosition() : -1;
    }

    public boolean seekInItem(String mediaId, long position) {
        if (!isCurrent(mediaId) || !controller.isCurrentMediaItemSeekable()
                || controller.getDuration() <= 0 || position >= controller.getDuration()) return false;
        controller.seekTo(Math.max(0, position));
        return true;
    }

    public Format audioFormat(String mediaId) {
        if (!isCurrent(mediaId)) return null;
        for (var group : controller.getCurrentTracks().getGroups()) {
            if (group.getType() != C.TRACK_TYPE_AUDIO) continue;
            for (int i = 0; i < group.length; i++) {
                if (group.isTrackSelected(i)) return group.getTrackFormat(i);
            }
        }
        return null;
    }

    private boolean isCurrent(String mediaId) {
        if (mediaId == null || controller == null || !ready || isEmbeddedPlaybackActive()) return false;
        MediaItem current = controller.getCurrentMediaItem();
        return current != null && current.mediaId.equals(mediaId);
    }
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

    private Runnable serviceSourceChanged;

    public void attachService(Runnable service, Runnable sourceChanged) {
        this.pauseService = service;
        this.serviceSourceChanged = sourceChanged;
    }

    public void enterEmbeddedPlayback(Object owner, Runnable stop) {
        enterEmbeddedPlayback(owner,PlaybackOwnership.Source.EMBEDDED,stop);
    }
    private void enterEmbeddedPlaybackInternal(Object owner,Runnable stop){
        if (embeddedOwner == owner) return;
        Runnable previous = stopEmbedded;
        embeddedOwner = owner;
        stopEmbedded = stop;
        if (previous != null) previous.run();
        if (serviceSourceChanged != null) serviceSourceChanged.run();
        pauseNativePlayback();
        if (ready) publish();
    }

    public void pauseNativePlayback() {
        pending.clear();
        if (pauseService != null) pauseService.run();
    }

    private void selectNativeSource(){
        Runnable previous=stopEmbedded;
        embeddedOwner=null;stopEmbedded=null;ownership.nativeSelected();online.setValue(null);
        if(previous!=null)previous.run();
        if(serviceSourceChanged!=null)serviceSourceChanged.run();
        if(ready)publish();
    }

    public void leaveEmbeddedPlayback(Object owner) {
        if (embeddedOwner != owner || !ownership.leave(owner)) return;
        online.setValue(null);
        embeddedOwner = null;
        stopEmbedded = null;
        if (serviceSourceChanged != null) serviceSourceChanged.run();
        if (ready) publish();
    }

    boolean isEmbeddedPlaybackActive() { return embeddedOwner != null; }

    private boolean withController(Consumer<MediaController> action) {
        if (isEmbeddedPlaybackActive()) return false;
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
        MediaItem item = controller.getCurrentMediaItem();
        boolean present = item != null;
        boolean localControls = ready && !isEmbeddedPlaybackActive() && QueueMedia.isNative(QueueMedia.uri(item));
        boolean seek = localControls && controller.isCurrentMediaItemSeekable();
        state.setValue(new PlaybackState(item, controller.getCurrentPosition(),
                controller.getDuration(), localControls && controller.isPlaying(),
                localControls && controller.getPlayWhenReady() && status != Player.STATE_ENDED,
                localControls && status == Player.STATE_BUFFERING, seek, localControls && present && (seek || controller.hasPreviousMediaItem()),
                localControls && controller.hasNextMediaItem(), errorMessage(controller.getPlayerError()),
                controller.getPlaybackParameters().speed,
                localControls && controller.isCommandAvailable(Player.COMMAND_SET_SPEED_AND_PITCH),
                localControls && seek && controller.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM),
                controller.getPlayWhenReady()
                        && controller.getPlaybackSuppressionReason() != Player.PLAYBACK_SUPPRESSION_REASON_NONE,status));
        if (clients>0 && localControls && controller.isPlaying()) handler.postDelayed(tick, 1000);
    }

    private static int errorMessage(PlaybackException error) {
        if (error == null) return 0;
        switch (error.errorCode) {
            case PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED:
            case PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT:
                return R.string.audio_network_error;
            case PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS:
                return R.string.audio_server_error;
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
                    false, false, false, R.string.queue_connection_error, 1f, false, false, false,Player.STATE_IDLE));
        }
        Log.w("NativePlayback", "MediaController unavailable");
    }
}
