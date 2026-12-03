package com.example.nghenhac.playback.nativeaudio;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.core.content.ContextCompat;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.util.UnstableApi;
import android.net.Uri;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.HttpDataSource;
import androidx.media3.datasource.ResolvingDataSource;
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.audio.DefaultAudioSink;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;
import androidx.media3.session.SessionCommand;
import androidx.media3.session.SessionError;
import androidx.media3.session.SessionResult;

import com.example.nghenhac.R;
import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.data.database.ListeningEventEntity;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.soundcloud.SoundCloudStream;
import com.example.nghenhac.ui.player.AudioPlayerActivity;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.SettableFuture;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

@OptIn(markerClass = UnstableApi.class)
public class AudioPlaybackService extends MediaSessionService {
    private static final int SNAPSHOT_INTERVAL_MS = 5000;
    /** Bounded automatic re-resolve/re-prepare attempts per stream item before surfacing the error. */
    static final int MAX_STREAM_RECOVERY = 3;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable saveSoon = this::captureSnapshot;
    private final Runnable saveProgress = this::saveProgress;
    private final SettableFuture<Boolean> ready = SettableFuture.create();
    private MusicApplication app;
    private PlaybackSnapshot snapshots;
    private ExoPlayer player;
    private MediaSession session;
    private QueueEdit edits;
    private ListeningTracker listening;
    private LocalAudioTools tools;
    private boolean pausedByEnd;
    private int transition = -1;
    private String anchorAfterReplacement;
    private boolean restored;
    private boolean destroyed;
    private boolean streamingPoc;
    private SoundCloudStream streams;
    private final HashMap<String, Integer> streamRecovery = new HashMap<>();
    private int wakeMode = C.WAKE_MODE_LOCAL;

    @Override public void onCreate() {
        super.onCreate();
        app = MusicApplication.from(this);
        app.libraryWorker.execute(app.repository::closeInterruptedListening);
        listening = tracker(app.repository);
        var pcmSignal = new PlaybackPcmSignal(main);
        var renderers = new DefaultRenderersFactory(this) {
            @Override protected AudioSink buildAudioSink(android.content.Context context, boolean floatOutput,
                                                        boolean outputPlaybackParameters) {
                return new DefaultAudioSink.Builder(context).setEnableFloatOutput(floatOutput)
                        .setEnableAudioOutputPlaybackParameters(outputPlaybackParameters)
                        .setAudioProcessors(new AudioProcessor[]{pcmSignal}).build();
            }
        };
        var builder = new ExoPlayer.Builder(this, renderers);
        streams = SoundCloudStream.get(this);
        DataSource.Factory upstream;
        if (BuildConfig.DEBUG) {
            var http = new DefaultHttpDataSource.Factory().setUserAgent(QueueMedia.FIXTURE_USER_AGENT)
                    .setConnectTimeoutMs(15_000).setReadTimeoutMs(20_000);
            upstream = new DefaultDataSource.Factory(this, http);
        } else {
            upstream = new DefaultDataSource.Factory(this);
        }
        // TASK15: a SoundCloud permalink is swapped for its short-lived AAC HLS playlist only at load time,
        // on the loader thread of the item being prepared (stale items are cancelled by Media3 itself).
        var resolving = new ResolvingDataSource.Factory(upstream, this::resolveStream);
        builder.setMediaSourceFactory(new DefaultMediaSourceFactory(resolving)
                .setLoadErrorHandlingPolicy(new StreamLoadPolicy()));
        player = builder.build();
        edits = new QueueEdit(player);
        snapshots = snapshotStore(app.account.scope(), app.account.ready());
        app.account.addListener(accountSwitch);
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true);
        player.setHandleAudioBecomingNoisy(true);
        player.setWakeMode(C.WAKE_MODE_LOCAL);
        tools = new LocalAudioTools(this, app.playbackTools, app.playback, player, main, pcmSignal);
        app.playbackTools.attach(tools);
        app.playback.attachService(player::pause, tools::sync);
        player.addListener(new Player.Listener() {
            @Override public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                    pausedByEnd = true;
                }
                if (playWhenReady && app.playback.isEmbeddedPlaybackActive()) player.pause();
            }

            @Override public void onAudioSessionIdChanged(int id) { tools.sync(); }

            @Override public void onIsPlayingChanged(boolean playing) {
                Log.i("NativePlayback", "playing=" + playing);
                if (streamingPoc && playing) {
                    Log.i("StreamingPoc", "playing audio=" + player.getCurrentTracks().isTypeSelected(C.TRACK_TYPE_AUDIO)
                            + " video=" + player.getCurrentTracks().isTypeSelected(C.TRACK_TYPE_VIDEO)
                            + " seekable=" + player.isCurrentMediaItemSeekable()
                            + " bufferedMs=" + player.getBufferedPosition() + " durationMs=" + player.getDuration());
                    for (var group : player.getCurrentTracks().getGroups()) {
                        if (group.getType() != C.TRACK_TYPE_AUDIO) continue;
                        for (int track = 0; track < group.length; track++) {
                            if (group.isTrackSelected(track)) {
                                Log.i("StreamingPoc", "sampleMime=" + group.getTrackFormat(track).sampleMimeType);
                            }
                        }
                    }
                }
                main.removeCallbacks(saveProgress);
                if (playing) main.postDelayed(saveProgress, SNAPSHOT_INTERVAL_MS);
                MediaItem current = player.getCurrentMediaItem();
                if (playing && current != null) streamRecovery.remove(current.mediaId);
            }

            @Override public void onMediaItemTransition(MediaItem item, int reason) {
                transition = reason;
            }

            @Override public void onEvents(Player source, Player.Events events) {
                if(destroyed)return;
                if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_TIMELINE_CHANGED))
                    updateWakeMode();
                if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_TIMELINE_CHANGED,
                        Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED))
                    prefetchUpcomingMetadata();
                boolean atEnd = pausedByEnd;
                pausedByEnd = false;
                if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED)) {
                    MediaItem item = player.getCurrentMediaItem();
                    tools.onTransition(item == null ? null : item.mediaId, transition, atEnd);
                    tools.sync();
                }
                if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_POSITION_DISCONTINUITY,
                        Player.EVENT_PLAYBACK_PARAMETERS_CHANGED, Player.EVENT_MEDIA_METADATA_CHANGED)) {
                    MediaItem item = player.getCurrentMediaItem();
                    int reason = transition;
                    transition = -1;
                    listening.observe(historyTrack(item), item == null ? null : item.mediaId, player.isPlaying(),
                            reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
                                    || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT,
                            reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT,
                            player.getPlaybackState() == Player.STATE_ENDED || (atEnd && reason < 0),
                            player.getPlaybackParameters().speed);
                }
                if (!restored) return;
                if (events.contains(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED) && player.getShuffleModeEnabled()) {
                    MediaItem current = player.getCurrentMediaItem();
                    if (current != null) QueueEdit.anchorShuffle(player, current.mediaId);
                }
                if (events.contains(Player.EVENT_TIMELINE_CHANGED) && anchorAfterReplacement != null) {
                    String anchor = anchorAfterReplacement;
                    anchorAfterReplacement = null;
                    QueueEdit.anchorShuffle(player, anchor);
                }
                if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                        Player.EVENT_REPEAT_MODE_CHANGED, Player.EVENT_PLAYER_ERROR)) {
                    main.removeCallbacks(saveSoon);
                    main.postDelayed(saveSoon, 180);
                }
            }

            @Override public void onPlayerError(@NonNull PlaybackException error) {
                Log.w("NativePlayback", "Playback error " + error.getErrorCodeName());
                if (recoverStream(error)) return;
                player.pause();
            }
        });

        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, AudioPlayerActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        session = new MediaSession.Builder(this, player).setSessionActivity(open)
                .setCallback(new QueueCallback()).build();
        loadSnapshot(app.account.ready());
    }

    /**
     * TASK 19A: a tracker is bound to the repository of the account that was open when it was created, so an event
     * that started for account A is checkpointed and finished in A's database even if the write runs after a switch.
     */
    private ListeningTracker tracker(com.example.nghenhac.data.repository.MusicRepository repository) {
        return new ListeningTracker(new ListeningTracker.Store() {
            @Override public void begin(MusicTrack track, ListeningEventEntity event) {
                app.libraryWorker.execute(() -> repository.beginListening(track, event));
            }
            @Override public void update(ListeningEventEntity event) {
                app.libraryWorker.execute(() -> repository.checkpointListening(event));
            }
        }, SystemClock::elapsedRealtime, System::currentTimeMillis);
    }

    /** Restore the open account's queue (paused). Without a chosen account nothing personal is loaded. */
    /**
     * Queue store of the open space. After sign-out no space is open: there is no store, so clearing the player
     * can never overwrite the Guest queue (the signed-out state also uses the Guest scope id).
     */
    @androidx.annotation.Nullable
    private PlaybackSnapshot snapshotStore(com.example.nghenhac.account.AccountScope scope, boolean ready) {
        return ready ? new PlaybackSnapshot(this, scope.prefs("native_playback")) : null;
    }

    private void loadSnapshot(boolean ready) {
        PlaybackSnapshot store = snapshots;
        long generation = app.account.generation();
        if (!ready || store == null) {
            main.post(() -> restore(new PlaybackSnapshot.Data(java.util.Collections.emptyList(),
                    java.util.Collections.emptyList(), null, 0, false, Player.REPEAT_MODE_OFF, 0)));
            return;
        }
        app.snapshotWorker.execute(() -> {
            PlaybackSnapshot.Data data = store.read();
            main.post(() -> { if (app.account.current(generation)) restore(data); });
        });
    }

    /**
     * TASK 19A account switch on the single ExoPlayer/MediaSession: pause, finish the listening event in the old
     * account, save the old queue, clear the player; then bind tracker/snapshot to the new account and restore its
     * queue paused (never auto-play).
     */
    private final com.example.nghenhac.account.AccountSession.Listener accountSwitch =
            new com.example.nghenhac.account.AccountSession.Listener() {
        @Override public void beforeSwitch(@NonNull com.example.nghenhac.account.AccountScope from) {
            if (destroyed || player == null) return;
            player.pause();
            main.removeCallbacks(saveProgress);
            main.removeCallbacks(saveSoon);
            listening.close();
            captureSnapshot();
            restored = false;
            streamRecovery.clear();
            player.stop();
            player.clearMediaItems();
        }

        @Override public void afterSwitch(@NonNull com.example.nghenhac.account.AccountScope to, boolean ready) {
            if (destroyed || player == null) return;
            listening = tracker(app.repository);
            snapshots = snapshotStore(to, ready);
            app.libraryWorker.execute(app.repository::closeInterruptedListening);
            loadSnapshot(ready);
        }
    };

    private final class QueueCallback implements MediaSession.Callback {
        @NonNull @Override public MediaSession.ConnectionResult onConnect(@NonNull MediaSession session,
                @NonNull MediaSession.ControllerInfo controller) {
            if (isApp(controller)) {
                var commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                        .add(new SessionCommand(QueueEdit.COMMAND, Bundle.EMPTY)).build();
                return new MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commands).build();
            }
            var playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                    .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS).remove(Player.COMMAND_SET_MEDIA_ITEM).build();
            return new MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailablePlayerCommands(playerCommands).build();
        }

        @Override @NonNull public ListenableFuture<SessionResult> onCustomCommand(@NonNull MediaSession session,
                @NonNull MediaSession.ControllerInfo controller, @NonNull SessionCommand command,
                @NonNull Bundle args) {
            if (!isApp(controller) || !QueueEdit.COMMAND.equals(command.customAction)) {
                return Futures.immediateFuture(new SessionResult(SessionError.ERROR_PERMISSION_DENIED));
            }
            return Futures.transform(ready, opened -> {
                String action = args.getString(QueueEdit.ACTION);
                boolean success = Boolean.TRUE.equals(opened) && player != null && (QueueEdit.READY.equals(action)
                        || (!app.playback.isEmbeddedPlaybackActive() && edits.apply(args, streamingPoc)));
                return new SessionResult(success ? SessionResult.RESULT_SUCCESS : SessionError.ERROR_INVALID_STATE);
            }, ContextCompat.getMainExecutor(AudioPlaybackService.this));
        }

        @Override @NonNull public ListenableFuture<List<MediaItem>> onAddMediaItems(@NonNull MediaSession session,
                @NonNull MediaSession.ControllerInfo controller, @NonNull List<MediaItem> items) {
            boolean valid = canChangeQueue(controller) && !streamingPoc && validItems(items, false);
            return Futures.immediateFuture(valid ? items : Collections.emptyList());
        }

        @Override @NonNull public ListenableFuture<MediaSession.MediaItemsWithStartPosition> onSetMediaItems(
                @NonNull MediaSession session, @NonNull MediaSession.ControllerInfo controller,
                @NonNull List<MediaItem> items, int startIndex, long startPositionMs) {
            if (!canChangeQueue(controller) || startIndex < 0 || startIndex >= items.size()) {
                return Futures.immediateFailedFuture(new IllegalArgumentException("Invalid replacement queue"));
            }
            boolean fixtures = BuildConfig.DEBUG && validItems(items, true);
            if (!fixtures && !validItems(items, false)) {
                return Futures.immediateFailedFuture(new IllegalArgumentException("Invalid replacement queue items"));
            }
            if (fixtures != streamingPoc) {
                if (fixtures) captureSnapshot();
                streamingPoc = fixtures;
                wakeMode = fixtures ? C.WAKE_MODE_NETWORK : C.WAKE_MODE_LOCAL;
                player.setWakeMode(wakeMode);
            }
            if (player.getShuffleModeEnabled()) anchorAfterReplacement = items.get(startIndex).mediaId;
            player.setPlaybackParameters(PlaybackParameters.DEFAULT);
            return Futures.immediateFuture(new MediaSession.MediaItemsWithStartPosition(items, startIndex, startPositionMs));
        }

        private boolean canChangeQueue(MediaSession.ControllerInfo controller) {
            return restored && isApp(controller) && !app.playback.isEmbeddedPlaybackActive();
        }

        private boolean validItems(List<MediaItem> items, boolean fixtures) {
            var ids = new HashSet<String>();
            return items.stream().allMatch(item -> item.localConfiguration != null
                    && (fixtures ? QueueMedia.isStreamingFixture(QueueMedia.uri(item))
                                 : QueueMedia.isNative(QueueMedia.uri(item)))
                    && ids.add(item.mediaId));
        }

        @SuppressWarnings("deprecation")
        @Override public int onPlayerCommandRequest(@NonNull MediaSession session,
                @NonNull MediaSession.ControllerInfo controller, int command) {
            if (app.playback.isEmbeddedPlaybackActive()) {
                switch (command) {
                    case Player.COMMAND_PLAY_PAUSE:
                    case Player.COMMAND_CHANGE_MEDIA_ITEMS:
                    case Player.COMMAND_SET_MEDIA_ITEM:
                    case Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM:
                    case Player.COMMAND_SEEK_TO_DEFAULT_POSITION:
                    case Player.COMMAND_SEEK_TO_MEDIA_ITEM:
                    case Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM:
                    case Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM:
                    case Player.COMMAND_SEEK_TO_NEXT:
                    case Player.COMMAND_SEEK_TO_PREVIOUS:
                    case Player.COMMAND_SEEK_FORWARD:
                    case Player.COMMAND_SEEK_BACK:
                    case Player.COMMAND_SET_SPEED_AND_PITCH:
                        return SessionResult.RESULT_ERROR_PERMISSION_DENIED;
                    default:
                        break;
                }
            }
            if (command == Player.COMMAND_SEEK_TO_NEXT || command == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
                    || command == Player.COMMAND_SEEK_TO_PREVIOUS || command == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM) {
                tools.manualNavigation();
            }
            return SessionResult.RESULT_SUCCESS;
        }

        private boolean isApp(MediaSession.ControllerInfo controller) {
            return getPackageName().equals(controller.getPackageName());
        }
    }

    private DataSpec resolveStream(DataSpec spec) throws IOException {
        String uri = spec.uri.toString();
        if (!QueueMedia.isSoundCloudStream(uri)) return spec;
        var resolved = streams.resolveBlocking(uri, false);
        var track = resolved.track();
        main.post(() -> enrichStream(uri, track));
        return spec.withUri(Uri.parse(resolved.url()));
    }

    /**
     * TASK15B.1: apply resolver metadata to every queued item of this permalink still present (matched by URI on the
     * main thread, so a stale result for a removed item changes nothing). Only missing/fallback fields change; the
     * MediaItem's local configuration is untouched, so a playing item keeps playing.
     */
    private void enrichStream(String uri, SoundCloudStream.Track track) {
        if (destroyed || player == null || streamingPoc || track == null) return;
        for (int i = 0; i < player.getMediaItemCount(); i++) {
            MediaItem item = player.getMediaItemAt(i);
            if (!uri.equals(QueueMedia.uri(item))) continue;
            MediaItem next = QueueMedia.enriched(item, track.title(), track.artist(), track.artwork(), track.durationMs(), track.id());
            if (next != null) {
                player.replaceMediaItem(i, next);
                Log.i("TrackIdentity", "enriched " + QueueMedia.identity(next) + " origin=" + QueueMedia.metadataOrigin(next));
            }
        }
    }

    /** TASK15B.1: at most this many upcoming SoundCloud items get their metadata resolved ahead of playback. */
    static final int METADATA_PREFETCH = 2;
    private final java.util.List<Runnable> prefetches = new java.util.ArrayList<>();
    private final java.util.Set<String> prefetchTargets = new HashSet<>();

    /**
     * Resolve the next {@link #METADATA_PREFETCH} SoundCloud items that still lack duration, so Queue/Mini/Full Player
     * show real title, artwork and duration before they play. Previous prefetches are cancelled on every queue change
     * (stale guard); results apply through {@link #enrichStream}, which matches by URI on the main thread.
     */
    private void prefetchUpcomingMetadata() {
        // Only while the user is playing: a restored, idle queue never starts Python or touches the network.
        if (destroyed || player == null || streamingPoc || !SoundCloudStream.available() || !player.getPlayWhenReady()) return;
        var wanted = new java.util.LinkedHashSet<String>();
        var timeline = player.getCurrentTimeline();
        int index = player.getCurrentMediaItemIndex();
        for (int step = 0; step < timeline.getWindowCount() && index != C.INDEX_UNSET && wanted.size() < METADATA_PREFETCH; step++) {
            index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, player.getShuffleModeEnabled());
            if (index == C.INDEX_UNSET) break;
            MediaItem next = player.getMediaItemAt(index);
            String uri = QueueMedia.uri(next);
            if (QueueMedia.isSoundCloudStream(uri) && next.mediaMetadata.durationMs == null) wanted.add(uri);
        }
        if (wanted.equals(prefetchTargets)) return;
        for (Runnable cancel : prefetches) cancel.run();
        prefetches.clear();
        prefetchTargets.clear();
        prefetchTargets.addAll(wanted);
        for (String uri : wanted) {
            prefetches.add(streams.preflight(uri, resolved -> enrichStream(uri, resolved.track()),
                    code -> Log.i("TrackIdentity", "metadata prefetch skipped code=" + code)));
        }
    }

    private void updateWakeMode() {
        if (streamingPoc || player == null) return;
        int mode = QueueMedia.isSoundCloudStream(QueueMedia.uri(player.getCurrentMediaItem()))
                ? C.WAKE_MODE_NETWORK : C.WAKE_MODE_LOCAL;
        if (mode != wakeMode) {
            wakeMode = mode;
            player.setWakeMode(mode);
        }
    }

    static SoundCloudStream.StreamException streamError(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SoundCloudStream.StreamException) return (SoundCloudStream.StreamException) cause;
        }
        return null;
    }

    static int httpStatus(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof HttpDataSource.InvalidResponseCodeException) {
                return ((HttpDataSource.InvalidResponseCodeException) cause).responseCode;
            }
        }
        return 0;
    }

    /**
     * TASK15 stream recovery: drop the cached locator, then re-prepare at the same position (bounded). Unplayable
     * SoundCloud items (blocked/preview/removed) are skipped while the user intends to play. Never switches to an
     * embedded/hidden player and never reports PLAYING by itself.
     */
    private boolean recoverStream(PlaybackException error) {
        MediaItem item = player.getCurrentMediaItem();
        String uri = QueueMedia.uri(item);
        if (item == null || !QueueMedia.isSoundCloudStream(uri)) return false;
        streams.invalidate(uri);
        var stream = streamError(error);
        int status = httpStatus(error);
        Log.i("SoundCloudStream", "stream error code=" + (stream == null ? error.getErrorCodeName() : stream.code)
                + " http=" + status + " playWhenReady=" + player.getPlayWhenReady());
        if (stream != null && stream.permanent()) {
            app.playback.notice("PREVIEW_ONLY".equals(stream.code) ? R.string.soundcloud_stream_preview
                    : "BLOCKED".equals(stream.code) ? R.string.soundcloud_stream_blocked
                    : R.string.soundcloud_stream_unavailable);
            if (player.getPlayWhenReady() && player.hasNextMediaItem()) {
                player.seekToNextMediaItem();
                player.prepare();
                return true;
            }
            return false;
        }
        if (!player.getPlayWhenReady()) return false;
        int attempts = streamRecovery.merge(item.mediaId, 1, Integer::sum);
        if (attempts > MAX_STREAM_RECOVERY) {
            streamRecovery.remove(item.mediaId);
            app.playback.notice(R.string.soundcloud_stream_retry_exhausted);
            return false;
        }
        boolean network = error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                || error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                || stream != null && stream.code.startsWith("NETWORK");
        long delay = stream != null && "RATE_LIMITED".equals(stream.code) ? 10_000L
                : network ? 3_000L * attempts : 500L;
        String id = item.mediaId;
        main.postDelayed(() -> {
            if (destroyed || player == null) return;
            MediaItem current = player.getCurrentMediaItem();
            if (current != null && id.equals(current.mediaId) && player.getPlayerError() != null
                    && player.getPlayWhenReady()) {
                Log.i("SoundCloudStream", "re-prepare attempt=" + attempts + " positionMs=" + player.getCurrentPosition());
                player.prepare();
            }
        }, delay);
        return true;
    }

    /** Fail fast on permanent resolver refusals and on expired/denied signed URLs so recovery can re-resolve. */
    private static final class StreamLoadPolicy extends DefaultLoadErrorHandlingPolicy {
        StreamLoadPolicy() { super(6); }
        @Override public long getRetryDelayMsFor(@NonNull LoadErrorInfo info) {
            var stream = streamError(info.exception);
            if (stream != null) return stream.permanent() || info.errorCount > 1 ? C.TIME_UNSET : 2_000L;
            int status = httpStatus(info.exception);
            if (status == 401 || status == 403 || status == 410) return C.TIME_UNSET;
            return super.getRetryDelayMsFor(info);
        }
    }

    private void restore(PlaybackSnapshot.Data data) {
        if (destroyed || player == null) return;
        player.setPlaybackParameters(PlaybackParameters.DEFAULT);
        if (!data.items.isEmpty()) {
            player.setMediaItems(data.items, data.currentIndex(), data.position);
            QueueEdit.applyOrder(player, data.shuffled);
            player.setShuffleModeEnabled(data.shuffle);
            player.setRepeatMode(data.repeat);
            // A restored stream item stays IDLE until the user plays it (play prepares an IDLE player), so service
            // start never resolves a SoundCloud locator, starts Python or touches the network on its own.
            if (!QueueMedia.isSoundCloudStream(QueueMedia.uri(player.getCurrentMediaItem()))) player.prepare();
        } else {
            player.setShuffleModeEnabled(data.shuffle);
            player.setRepeatMode(data.repeat);
        }
        // Mark restored after the initial Player.Listener callback batch, so restored ordering stays exact.
        main.post(() -> {
            if (player == null) return;
            restored = true;
            ready.set(true);
            if (data.skipped > 0) {
                app.playback.notice(R.string.queue_restore_skipped);
                captureSnapshot();
            }
            if (!data.items.isEmpty() || data.skipped > 0) {
                Log.i("NativePlayback", "snapshot restored items=" + data.items.size() + " skipped=" + data.skipped);
            }
        });
    }

    private void saveProgress() {
        captureSnapshot();
        listening.checkpoint();
        if (player != null && player.isPlaying()) main.postDelayed(saveProgress, SNAPSHOT_INTERVAL_MS);
    }

    private void captureSnapshot() {
        if (!restored || player == null || streamingPoc) return;
        PlaybackSnapshot.Data data = PlaybackSnapshot.capture(player);
        PlaybackSnapshot store = snapshots; // TASK 19A: the account that owns this queue, not the one open later
        if (store == null) return;
        app.snapshotWorker.execute(() -> store.write(data));
    }

    /**
     * TASK15 FINAL: the listened track for history/statistics. LOCAL content as before; a SoundCloud native stream by
     * its permalink identity (a downloaded file keeps its own LOCAL identity, nothing is matched by title). While a
     * stream still shows the permalink-slug fallback it returns null, so no event starts until real metadata arrives
     * (the item keeps its mediaId, so the session is not counted twice).
     */
    private MusicTrack historyTrack(MediaItem item) {
        String uri = QueueMedia.uri(item);
        if (!QueueMedia.isSoundCloudStream(uri)) return localTrack(item);
        if (QueueMedia.ORIGIN_FALLBACK.equals(QueueMedia.metadataOrigin(item))) return null;
        var metadata = item.mediaMetadata;
        return com.example.nghenhac.playback.soundcloud.SoundCloudIdentity.track(uri,
                metadata.title == null ? null : metadata.title.toString(),
                metadata.artist == null ? null : metadata.artist.toString(),
                metadata.artworkUri == null ? null : metadata.artworkUri.toString(),
                // TASK 21A: box explicitly; "long : Long" unboxed a null durationMs (NPE) for tracks without a duration.
                player.getDuration() > 0 ? Long.valueOf(player.getDuration()) : metadata.durationMs);
    }

    private MusicTrack localTrack(MediaItem item) {
        if (!QueueMedia.isLocal(QueueMedia.uri(item)) || item.localConfiguration == null) return null;
        var metadata = item.mediaMetadata;
        return LocalMusicProvider.track(item.localConfiguration.uri,
                metadata.title == null ? null : metadata.title.toString(),
                metadata.artist == null ? null : metadata.artist.toString(),
                metadata.albumTitle == null ? null : metadata.albumTitle.toString(),
                player.getDuration() > 0 ? player.getDuration() : null);
    }

    @Override public MediaSession onGetSession(@NonNull MediaSession.ControllerInfo controllerInfo) {
        return session;
    }

    @Override public void onDestroy() {
        destroyed=true;
        app.account.removeListener(accountSwitch);
        main.removeCallbacksAndMessages(null);
        tools.close();
        listening.close();
        captureSnapshot();
        ready.set(false);
        app.playback.attachService(null, null);
        if (session != null) session.release();
        if (player != null) player.release();
        player = null;
        super.onDestroy();
    }
}
