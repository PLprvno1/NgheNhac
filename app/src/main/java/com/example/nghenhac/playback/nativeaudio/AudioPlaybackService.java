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
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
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
import com.example.nghenhac.ui.player.AudioPlayerActivity;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.SettableFuture;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;

@OptIn(markerClass = UnstableApi.class)
public class AudioPlaybackService extends MediaSessionService {
    private static final int SNAPSHOT_INTERVAL_MS = 5000;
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

    @Override public void onCreate() {
        super.onCreate();
        app = MusicApplication.from(this);
        app.libraryWorker.execute(app.repository::closeInterruptedListening);
        listening = new ListeningTracker(new ListeningTracker.Store() {
            @Override public void begin(MusicTrack track, ListeningEventEntity event) {
                app.libraryWorker.execute(() -> app.repository.beginListening(track, event));
            }
            @Override public void update(ListeningEventEntity event) {
                app.libraryWorker.execute(() -> app.repository.checkpointListening(event));
            }
        }, SystemClock::elapsedRealtime, System::currentTimeMillis);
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
        if (BuildConfig.DEBUG) {
            var http = new DefaultHttpDataSource.Factory().setUserAgent(QueueMedia.FIXTURE_USER_AGENT);
            builder.setMediaSourceFactory(new DefaultMediaSourceFactory(new DefaultDataSource.Factory(this, http)));
        }
        player = builder.build();
        edits = new QueueEdit(player);
        snapshots = new PlaybackSnapshot(this);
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
            }

            @Override public void onMediaItemTransition(MediaItem item, int reason) {
                transition = reason;
            }

            @Override public void onEvents(Player source, Player.Events events) {
                if(destroyed)return;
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
                        Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)) {
                    MediaItem item = player.getCurrentMediaItem();
                    int reason = transition;
                    transition = -1;
                    listening.observe(localTrack(item), item == null ? null : item.mediaId, player.isPlaying(),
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
                player.pause();
            }
        });

        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, AudioPlayerActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        session = new MediaSession.Builder(this, player).setSessionActivity(open)
                .setCallback(new QueueCallback()).build();
        app.snapshotWorker.execute(() -> {
            PlaybackSnapshot.Data data = snapshots.read();
            main.post(() -> restore(data));
        });
    }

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
                player.setWakeMode(fixtures ? C.WAKE_MODE_NETWORK : C.WAKE_MODE_LOCAL);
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
                                 : QueueMedia.isLocal(QueueMedia.uri(item)))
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

    private void restore(PlaybackSnapshot.Data data) {
        if (destroyed || player == null) return;
        player.setPlaybackParameters(PlaybackParameters.DEFAULT);
        if (!data.items.isEmpty()) {
            player.setMediaItems(data.items, data.currentIndex(), data.position);
            QueueEdit.applyOrder(player, data.shuffled);
            player.setShuffleModeEnabled(data.shuffle);
            player.setRepeatMode(data.repeat);
            player.prepare();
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
        app.snapshotWorker.execute(() -> snapshots.write(data));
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
