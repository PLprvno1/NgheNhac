package com.example.nghenhac.ui;

import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.lifecycle.LifecycleOwner;

import com.example.nghenhac.R;
import com.example.nghenhac.databinding.RowTrackBinding;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public final class TrackAdapter extends RecyclerView.Adapter<TrackAdapter.Holder> {
    public interface Menu {
        void create(ContextMenu menu, MusicTrack track);
    }

    private final Consumer<MusicTrack> onTrack;
    private final Menu onMenu;
    private List<MusicTrack> tracks = Collections.emptyList();
    private boolean fixture;
    private String playingKey;

    public TrackAdapter(Consumer<MusicTrack> onTrack, Menu onMenu) {
        this.onTrack = onTrack;
        this.onMenu = onMenu;
    }

    public List<MusicTrack> tracks() { return tracks; }

    public void followPlayback(LifecycleOwner owner, NativePlayback playback) {
        playback.state().observe(owner, state -> {
            String next = state.playing ? QueueMedia.trackKey(state.item) : null;
            if (java.util.Objects.equals(playingKey, next)) return;
            String previous = playingKey;
            playingKey = next;
            for (int i = 0; i < tracks.size(); i++) {
                String key = tracks.get(i).key.storageKey();
                if (key.equals(previous) || key.equals(next)) notifyItemChanged(i);
            }
        });
    }

    @SuppressWarnings("NotifyDataSetChanged")
    public void submit(List<MusicTrack> value, boolean fixture) {
        if (tracks == value && this.fixture == fixture) return;
        tracks = value;
        this.fixture = fixture;
        notifyDataSetChanged();
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(RowTrackBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        MusicTrack track = tracks.get(position);
        var row = holder.binding;
        var context = row.getRoot().getContext();
        boolean local = track.key.source == MusicSource.LOCAL;
        String artist = Ui.or(context, track.artistOrChannel, local ? R.string.unknown_artist : R.string.unknown_channel);
        String duration = track.durationMs == null ? context.getString(R.string.unknown_duration)
                : Ui.time(context, track.durationMs);
        row.trackTitle.setText(Ui.or(context, track.title, R.string.track_missing_title));
        if (fixture) {
            row.trackSubtitle.setText(context.getString(R.string.fixture_row, track.title, artist));
        } else if (local) {
            row.trackSubtitle.setText(context.getString(R.string.local_row_info, artist, duration));
        } else {
            int availability;
            switch (track.availability) {
                case REGION_BLOCKED: availability = R.string.youtube_region_block; break;
                case EMBED_DISABLED: availability = R.string.youtube_embed_disabled; break;
                case AVAILABLE: availability = R.string.youtube_embed_candidate; break;
                case UNAVAILABLE: availability = R.string.online_video_unavailable; break;
                default: availability = R.string.youtube_embed_unknown;
            }
            row.trackSubtitle.setText(context.getString(R.string.video_details, artist, duration,
                    context.getString(availability)));
        }
        Ui.cover(row.artwork, track.artwork, local ? track.sourceUri : null);
        row.artwork.setScaleType(local ? android.widget.ImageView.ScaleType.CENTER_CROP
                : android.widget.ImageView.ScaleType.FIT_CENTER);
        row.trackSource.setText(fixture ? R.string.fixture_label : local ? R.string.local_label : R.string.youtube_label);
        boolean playing = local && track.key.storageKey().equals(playingKey);
        if (playing) row.trackSource.setText(R.string.now_playing);
        row.trackSource.setTextColor(androidx.core.content.ContextCompat.getColor(context,
                playing ? R.color.ds_success : R.color.ds_muted));
        row.getRoot().setTag(track);
        boolean clickable = !fixture && track.availability != MusicTrack.Availability.UNAVAILABLE;
        row.getRoot().setOnClickListener(clickable ? v -> onTrack.accept(track) : null);
        row.getRoot().setClickable(clickable);
        if (onMenu != null && local) {
            row.getRoot().setOnCreateContextMenuListener((menu, v, info) -> onMenu.create(menu, track));
            row.trackMore.setVisibility(android.view.View.VISIBLE);
            row.trackMore.setOnClickListener(v -> row.getRoot().showContextMenu());
        } else {
            row.getRoot().setOnCreateContextMenuListener(null);
            row.getRoot().setLongClickable(false);
            row.trackMore.setVisibility(android.view.View.GONE);
            row.trackMore.setOnClickListener(null);
        }
    }

    @Override public int getItemCount() { return tracks.size(); }

    static final class Holder extends RecyclerView.ViewHolder {
        final RowTrackBinding binding;
        Holder(RowTrackBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
