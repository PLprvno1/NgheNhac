package com.example.nghenhac.ui.player;

import android.app.ActivityOptions;
import android.content.Intent;
import android.text.TextUtils;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.MiniPlayerBarBinding;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.library.LibraryViewModel;
import java.util.function.Consumer;

public final class MiniPlayerBar {
    private final AppCompatActivity host;
    private final MiniPlayerBarBinding binding;
    private final NativePlayback playback;
    private final Consumer<Boolean> visibility;
    private boolean hidden;
    private String miniMediaId;
    private String miniAudioUri, miniArtworkUri;
    private androidx.media3.common.MediaItem miniFavoriteItem;
    private com.example.nghenhac.domain.model.MusicTrack miniFavorite;
    private java.util.Set<com.example.nghenhac.domain.model.TrackKey> favoriteKeys = java.util.Set.of();

    private void renderMiniFavorite() {
        binding.miniFavorite.setVisibility(miniFavorite == null ? View.GONE : View.VISIBLE);
        Ui.favorite(binding.miniFavorite, miniFavorite != null && favoriteKeys.contains(miniFavorite.key));
    }

    public MiniPlayerBar(AppCompatActivity host, MiniPlayerBarBinding binding, Consumer<Boolean> visibility) {
        this.host = host;
        this.binding = binding;
        this.visibility = visibility;
        playback = MusicApplication.from(host).playback;
        var library = new ViewModelProvider(host).get(LibraryViewModel.class);
        library.favorites().observe(host, tracks -> {
            favoriteKeys = tracks.stream().map(track -> track.key).collect(java.util.stream.Collectors.toSet());
            renderMiniFavorite();
        });
        binding.miniFavorite.setOnClickListener(v -> {
            if (miniFavorite != null) library.setFavorite(miniFavorite, !favoriteKeys.contains(miniFavorite.key));
        });
        binding.miniDetails.setOnClickListener(v -> {
            Intent intent = new Intent(host, AudioPlayerActivity.class);
            View artwork = binding.miniArtwork;
            if (Ui.motionsEnabled() && artwork.isLaidOut()) {
                host.startActivity(intent, ActivityOptions.makeScaleUpAnimation(artwork, 0, 0,
                        artwork.getWidth(), artwork.getHeight()).toBundle());
            } else {
                host.startActivity(intent);
            }
        });
        binding.getRoot().setOnClickListener(v -> binding.miniDetails.performClick());
        binding.miniToggle.setOnClickListener(v -> playback.toggle());
        binding.miniNext.setOnClickListener(v -> playback.next());
        playback.state().observe(host, this::render);
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
        var current = playback.state().getValue();
        if (current != null) render(current);
    }

    private void render(PlaybackState current) {
        var item = current.item;
        boolean showMini = item != null && playback.nativeActive() && !hidden;
        boolean appeared = showMini && binding.getRoot().getVisibility() != View.VISIBLE;
        binding.getRoot().setVisibility(showMini ? View.VISIBLE : View.GONE);
        if (miniFavoriteItem != item) {
            miniFavoriteItem = item;
            miniFavorite = QueueMedia.soundCloudTrack(item);
            renderMiniFavorite();
        }
        visibility.accept(showMini);
        if (item != null) {
            String title = Ui.or(host, item.mediaMetadata.title, R.string.track_missing_title);
            String artist = Ui.or(host, item.mediaMetadata.artist, R.string.unknown_artist);
            if (!TextUtils.equals(binding.miniTitle.getText(), title)
                    || !TextUtils.equals(binding.miniArtist.getText(), artist)) {
                binding.miniTitle.setText(title);
                binding.miniArtist.setText(artist);
                binding.miniDetails.setContentDescription(host.getString(R.string.mini_open, title, artist));
            }
            binding.miniToggle.setContentDescription(host.getString(current.willPlay ? R.string.pause : R.string.play));
            binding.miniToggle.setImageResource(current.willPlay ? R.drawable.ic_pause : R.drawable.ic_play);
            binding.miniNext.setVisibility(current.hasNext ? View.VISIBLE : View.GONE);
            binding.miniProgress.setProgress(current.durationMs <= 0 ? 0 : (int) Math.min(
                    1000, 1000.0 * current.positionMs / current.durationMs));
            String artwork = item.mediaMetadata.artworkUri == null ? null : item.mediaMetadata.artworkUri.toString();
            String audio = QueueMedia.uri(item);
            if (miniMediaId == null || !TextUtils.equals(miniAudioUri, audio)
                    || !TextUtils.equals(miniArtworkUri, artwork)) {
                miniAudioUri = audio;
                miniArtworkUri = artwork;
                Ui.cover(binding.miniArtwork, artwork, audio);
            }
            miniMediaId = item.mediaId;
            if (appeared && Ui.motionsEnabled()) {
                binding.getRoot().setAlpha(0f);
                binding.getRoot().animate().alpha(1f).setDuration(180).start();
            }
        } else {
            miniMediaId = null;
        }
    }
}
