package com.example.nghenhac.ui.player;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.SeekBar;

import androidx.activity.EdgeToEdge;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.lyrics.LyricsRepository;
import com.example.nghenhac.databinding.ActivityAudioPlayerBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.library.LibraryViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class AudioPlayerActivity extends AppCompatActivity {
    private ActivityAudioPlayerBinding binding;
    private NativePlayback controller;
    private PlayerBackground background;
    private AdvancedPlaybackView advanced;
    private LyricsRepository lyrics;
    private MenuItem trackInfo;
    private MenuItem addToPlaylist;
    private MenuItem effectMenu, visualizerMenu, sleepMenu, downloadMenu;
    private String streamPermalink;
    private boolean dragging;
    private Boolean wasPlaying;
    private List<MusicTrack> localTracks = Collections.emptyList();
    private List<MusicTrack> favorites = Collections.emptyList();
    private String localKey;
    private MusicTrack favoriteTrack;
    private MusicTrack streamFavorite;
    private androidx.media3.common.MediaItem favoriteItem;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityAudioPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_nav_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        controller = MusicApplication.from(this).playback;
        advanced = new AdvancedPlaybackView(this, controller, binding.advancedControls);
        background = new PlayerBackground(binding.getRoot());
        lyrics = new LyricsRepository(this);
        trackInfo = binding.toolbar.getMenu().add(R.string.track_info);
        trackInfo.setEnabled(false);
        trackInfo.setOnMenuItemClickListener(item -> { showTrackInfo(); return true; });
        addToPlaylist = binding.toolbar.getMenu().add(R.string.personal_add_playlist);
        addToPlaylist.setEnabled(false);
        addToPlaylist.setOnMenuItemClickListener(item -> {
            if (favoriteTrack != null)
                com.example.nghenhac.ui.library.PlaylistDialogs.add(this, favoriteTrack);
            return true;
        });
        var tools = MusicApplication.from(this).playbackTools;
        effectMenu = binding.toolbar.getMenu().add(R.string.audio_equalizer);
        effectMenu.setOnMenuItemClickListener(item -> { EqualizerActivity.open(this); return true; });
        visualizerMenu = binding.toolbar.getMenu().add(R.string.music_visualizer);
        visualizerMenu.setOnMenuItemClickListener(item -> { VisualizerActivity.open(this); return true; });
        sleepMenu = binding.toolbar.getMenu().add(R.string.sleep_title);
        sleepMenu.setOnMenuItemClickListener(item -> { SleepTimerSheet.open(this, tools); return true; });
        effectMenu.setVisible(false);
        visualizerMenu.setVisible(false);
        sleepMenu.setVisible(false);
        // TASK15A: download for the SoundCloud track being streamed (capability decided on tap).
        downloadMenu = binding.toolbar.getMenu().add(R.string.sc_dl_action);
        downloadMenu.setOnMenuItemClickListener(item -> {
            if (streamPermalink != null)
                com.example.nghenhac.ui.download.SoundCloudDownloadAction.start(this, streamPermalink);
            return true;
        });
        downloadMenu.setVisible(false);
        binding.sleepStatus.setOnClickListener(v -> SleepTimerSheet.open(this, tools));
        tools.sleep().observe(this, timer -> {
            sleepMenu.setEnabled(timer.available);
            binding.sleepStatus.setVisibility(timer.active() ? View.VISIBLE : View.GONE);
            if (timer.active()) binding.sleepStatus.setText(SleepTimerSheet.status(this, timer));
        });
        binding.openLyrics.setEnabled(false);
        binding.openLyrics.setOnClickListener(v -> startActivity(new Intent(this, LyricsActivity.class)));
        var library = new ViewModelProvider(this).get(LibraryViewModel.class);
        library.tracks().observe(this, tracks -> {
            localTracks = tracks;
            renderFavorite();
        });
        library.favorites().observe(this, tracks -> {
            favorites = tracks;
            renderFavorite();
        });
        library.message().observe(this, message -> {
            if (message != null) {
                android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show();
                library.clearMessage();
            }
        });
        binding.favorite.setOnClickListener(v -> {
            if (favoriteTrack != null) library.setFavorite(favoriteTrack, !binding.favorite.isSelected());
        });
        library.refresh();
        binding.toggle.setOnClickListener(v -> controller.toggle());
        binding.next.setOnClickListener(v -> controller.next());
        binding.previous.setOnClickListener(v -> controller.previous());
        binding.shuffle.setEnabled(false);
        binding.repeat.setEnabled(false);
        binding.shuffle.setOnClickListener(v -> controller.toggleShuffle());
        binding.repeat.setOnClickListener(v -> controller.cycleRepeat());
        binding.openQueue.setOnClickListener(v -> startActivity(new Intent(this, QueueActivity.class)));
        controller.queue().observe(this, queue -> {
            binding.shuffle.setEnabled(true);
            binding.repeat.setEnabled(true);
            binding.shuffle.setSelected(queue.shuffle);
            binding.repeat.setSelected(queue.repeat != Player.REPEAT_MODE_OFF);
            binding.shuffle.setContentDescription(getString(queue.shuffle ? R.string.queue_shuffle_on : R.string.queue_shuffle_off));
            binding.repeat.setContentDescription(getString(queue.repeat == Player.REPEAT_MODE_ONE ? R.string.queue_repeat_one
                    : queue.repeat == Player.REPEAT_MODE_ALL ? R.string.queue_repeat_all : R.string.queue_repeat_off));
            binding.repeat.setImageResource(queue.repeat == Player.REPEAT_MODE_ONE ? R.drawable.ic_repeat_one
                    : R.drawable.ic_repeat);
        });
        binding.seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar bar) { dragging = true; }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                dragging = false;
                controller.seek(bar.getProgress());
            }
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                Ui.text(binding.time,getString(R.string.audio_time, Ui.time(AudioPlayerActivity.this, progress),
                        Ui.time(AudioPlayerActivity.this, bar.getMax())));
                if (!dragging) controller.seek(progress);
            }
        });
        binding.seek.setEnabled(false);
        binding.toggle.setEnabled(false);
        binding.previous.setEnabled(false);
        binding.next.setEnabled(false);
        Ui.cover(binding.artwork, null, null);
        controller.state().observe(this, this::render);
    }

    private void render(PlaybackState state) {
        advanced.render(state);
        var item = state.item;
        String key = QueueMedia.trackKey(item);
        if (favoriteItem != item || !Objects.equals(localKey, key)) {
            favoriteItem = item;
            streamFavorite = QueueMedia.soundCloudTrack(item);
            localKey = key;
            renderFavorite();
        }
        var metadata = item == null ? null : item.mediaMetadata;
        background.render(binding.artwork, metadata == null || metadata.artworkUri == null
                ? null : metadata.artworkUri.toString(), QueueMedia.uri(item));
        binding.openLyrics.setEnabled(key != null);
        trackInfo.setEnabled(key != null);
        boolean nativeItem = QueueMedia.isNative(QueueMedia.uri(item));
        effectMenu.setVisible(nativeItem);
        visualizerMenu.setVisible(key != null);
        sleepMenu.setVisible(nativeItem);
        streamPermalink = QueueMedia.isSoundCloudStream(QueueMedia.uri(item)) ? QueueMedia.uri(item) : null;
        downloadMenu.setVisible(streamPermalink != null);
        Ui.text(binding.title,Ui.or(this, metadata == null ? null : metadata.title, R.string.audio_empty));
        Ui.text(binding.artist,item == null ? "" : Ui.or(this, metadata.artist, R.string.unknown_artist));
        binding.toggle.setEnabled(item != null);
        if(wasPlaying==null || wasPlaying!=state.willPlay){
            binding.toggle.setContentDescription(getString(state.willPlay?R.string.pause:R.string.play));
            binding.toggle.setImageResource(state.willPlay?R.drawable.ic_pause:R.drawable.ic_play);
        }
        if (wasPlaying != null && wasPlaying != state.willPlay && Ui.motionsEnabled() && hasWindowFocus()) {
            binding.toggle.animate().cancel();
            binding.toggle.setScaleX(0.94f);
            binding.toggle.setScaleY(0.94f);
            binding.toggle.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
        }
        wasPlaying = state.willPlay;
        binding.previous.setEnabled(state.hasPrevious);
        binding.next.setEnabled(state.hasNext);
        binding.seek.setEnabled(state.canSeek && state.durationMs > 0);
        if (!dragging) {
            binding.seek.setMax((int) Math.max(1, Math.min(Integer.MAX_VALUE, state.durationMs)));
            binding.seek.setProgress((int) Math.max(0, Math.min(Integer.MAX_VALUE, state.positionMs)));
            Ui.text(binding.time,getString(R.string.audio_time, Ui.time(this, state.positionMs),
                    Ui.time(this, state.durationMs)));
        }
        Ui.text(binding.error,state.error ? getString(state.errorMessage)
                : state.interrupted ? getString(R.string.playback_interrupted)
                : state.buffering ? getString(R.string.queue_buffering) : "");
    }

    @OptIn(markerClass = UnstableApi.class)
    private void showTrackInfo() {
        var state = controller.state().getValue();
        if (state == null || state.item == null) return;
        String key = QueueMedia.trackKey(state.item);
        if (key == null) return;
        var metadata = state.item.mediaMetadata;
        var format = controller.audioFormat(state.item.mediaId);
        String mime = format == null ? null : format.sampleMimeType;
        if (mime == null) {
            try { mime = getContentResolver().getType(Uri.parse(QueueMedia.uri(state.item))); }
            catch (RuntimeException ignored) { /* The provider may no longer expose this item. */ }
            if (mime != null && !mime.startsWith("audio/")) mime = null;
        }
        String audio = Ui.or(this, mime, R.string.track_info_unknown);
        StringBuilder technical = new StringBuilder();
        if (format != null && format.averageBitrate > 0)
            technical.append('\n').append(getString(R.string.track_info_bitrate, format.averageBitrate / 1000));
        if (format != null && format.sampleRate > 0)
            technical.append('\n').append(getString(R.string.track_info_sample_rate, format.sampleRate));
        var dialog = new MaterialAlertDialogBuilder(this).setTitle(R.string.track_info)
                .setMessage(getString(R.string.lyrics_loading)).setPositiveButton(android.R.string.ok, null).show();
        lyrics.execute(() -> lyrics.load(key), (document, error) -> {
            if (isDestroyed() || !dialog.isShowing()) return;
            int status = error ? R.string.track_info_lyrics_error : document == null ? R.string.lyrics_missing
                    : document.synced() ? R.string.lyrics_sync_label : R.string.lyrics_plain_label;
            dialog.setMessage(getString(R.string.track_info_summary,
                    Ui.or(this, metadata.title, R.string.track_missing_title),
                    Ui.or(this, metadata.artist, R.string.unknown_artist),
                    Ui.or(this, metadata.albumTitle, R.string.track_info_unknown),
                    Ui.time(this, state.durationMs), getString(R.string.local_label), audio, getString(status))
                    + technical);
        });
    }

    private void renderFavorite() {
        favoriteTrack = streamFavorite;
        for (MusicTrack track : localTracks) {
            if (track.key.storageKey().equals(localKey)) {
                favoriteTrack = track;
                break;
            }
        }
        binding.favorite.setVisibility(favoriteTrack == null ? View.GONE : View.VISIBLE);
        addToPlaylist.setEnabled(favoriteTrack != null);
        Ui.favorite(binding.favorite, favoriteTrack != null
                && favorites.stream().anyMatch(track -> track.key.equals(favoriteTrack.key)));
    }

    @Override protected void onStart() { super.onStart(); controller.connect(); }
    @Override protected void onStop() {
        background.stop();
        controller.disconnect();
        super.onStop();
    }
}
