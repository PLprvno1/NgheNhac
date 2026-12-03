package com.example.nghenhac.ui;

import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.DiffUtil;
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
    public record LocalDetails(String subtitle, int origin) {}
    public interface Menu {
        void create(ContextMenu menu, MusicTrack track);
    }

    private final Consumer<MusicTrack> onTrack;
    private final Menu onMenu;
    private List<MusicTrack> tracks = Collections.emptyList();
    private boolean fixture;
    private String playingKey;
    private static final Object STATUS=new Object();
    private java.util.Set<com.example.nghenhac.domain.model.TrackKey> saved = java.util.Collections.emptySet();
    private java.util.function.BiConsumer<MusicTrack, Boolean> favorite;
    private Consumer<MusicTrack> bookmark;
    private java.util.function.Function<MusicTrack, LocalDetails> localDetails;

    public TrackAdapter(Consumer<MusicTrack> onTrack, Menu onMenu) {
        this.onTrack = onTrack;
        this.onMenu = onMenu;
    }

    public List<MusicTrack> tracks() { return tracks; }
    public void setLocalDetails(java.util.function.Function<MusicTrack, LocalDetails> details) { localDetails = details; }

    public void followPlayback(LifecycleOwner owner, NativePlayback playback) {
        playback.state().observe(owner, state -> {
            var identity = state.playing ? QueueMedia.identity(state.item) : null;
            String next = identity == null ? null : identity.storageKey();
            if (java.util.Objects.equals(playingKey, next)) return;
            String previous = playingKey;
            playingKey = next;
            for (int i = 0; i < tracks.size(); i++) {
                String key = tracks.get(i).key.storageKey();
                if (key.equals(previous) || key.equals(next)) notifyItemChanged(i,STATUS);
            }
        });
    }

    public void submit(List<MusicTrack> value, boolean fixture) {
        if (tracks == value && this.fixture == fixture) return;
        var old = tracks;
        boolean oldFixture = this.fixture;
        var diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return old.size(); }
            @Override public int getNewListSize() { return value.size(); }
            @Override public boolean areItemsTheSame(int a, int b) { return old.get(a).key.equals(value.get(b).key); }
            @Override public boolean areContentsTheSame(int a, int b) {
                MusicTrack before = old.get(a), after = value.get(b);
                return oldFixture == fixture && before.availability == after.availability
                        && java.util.Objects.equals(before.title, after.title)
                        && java.util.Objects.equals(before.artistOrChannel, after.artistOrChannel)
                        && java.util.Objects.equals(before.durationMs, after.durationMs)
                        && java.util.Objects.equals(before.artwork, after.artwork);
            }
        });
        tracks = value;
        this.fixture = fixture;
        diff.dispatchUpdatesTo(this);
    }

    public void setBookmarks(Consumer<MusicTrack> action) { bookmark = action; }

    // TASK16: optional multi-select (long-press to start, tap to toggle while active). Off unless a screen opts in.
    private com.example.nghenhac.ui.library.TrackSelection selection;
    public void setSelection(com.example.nghenhac.ui.library.TrackSelection value) { selection = value; }
    public void selectionChanged() { notifyItemRangeChanged(0, getItemCount()); }

    public void updateFavorites(List<MusicTrack> value, java.util.function.BiConsumer<MusicTrack, Boolean> action) {
        var previous = saved;
        var next = new java.util.HashSet<com.example.nghenhac.domain.model.TrackKey>();
        for (MusicTrack track : value) next.add(track.key);
        boolean first = favorite == null;
        favorite = action;
        saved = next;
        for (int i = 0; i < tracks.size(); i++) {
            var key = tracks.get(i).key;
            if (key.source != MusicSource.YOUTUBE && (first || previous.contains(key) != next.contains(key))) notifyItemChanged(i,STATUS);
        }
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(RowTrackBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        MusicTrack track = tracks.get(position);
        var row = holder.binding;
        var context = row.getRoot().getContext();
        boolean local = track.key.source == MusicSource.LOCAL;
        boolean soundCloud = track.key.source == MusicSource.SOUNDCLOUD;
        String artist = Ui.or(context, track.artistOrChannel, local ? R.string.unknown_artist : R.string.unknown_channel);
        String duration = track.durationMs == null ? context.getString(R.string.unknown_duration)
                : Ui.time(context, track.durationMs);
        row.trackTitle.setText(Ui.or(context, track.title, R.string.track_missing_title));
        LocalDetails detail = local && localDetails != null ? localDetails.apply(track) : null;
        if (fixture) {
            row.trackSubtitle.setText(context.getString(R.string.fixture_row, track.title, artist));
        } else if (local || soundCloud) {
            row.trackSubtitle.setText(detail == null ? context.getString(R.string.local_row_info, artist, duration) : detail.subtitle());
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
        row.artwork.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        row.trackSource.setText(fixture ? R.string.fixture_label : local ? R.string.local_label
                : soundCloud ? R.string.sc_source : R.string.youtube_label);
        if (detail != null) row.trackSource.setText(detail.origin());
        boolean playing = (local || soundCloud) && track.key.storageKey().equals(playingKey);
        if (playing) row.trackSource.setText(R.string.now_playing);
        row.trackSource.setTextColor(androidx.core.content.ContextCompat.getColor(context,
                playing ? R.color.ds_success : R.color.ds_muted));
        row.getRoot().setTag(track);
        boolean clickable = !fixture && track.availability != MusicTrack.Availability.UNAVAILABLE;
        row.getRoot().setOnClickListener(clickable ? v -> onTrack.accept(track) : null);
        row.getRoot().setClickable(clickable);
        boolean showHeart = (local || soundCloud) && !fixture && favorite != null;
        boolean showBookmark = !local && !fixture && bookmark != null && track.key.source == MusicSource.YOUTUBE;
        row.trackPersonal.setVisibility(showHeart || showBookmark ? android.view.View.VISIBLE : android.view.View.GONE);
        boolean liked = showHeart && saved.contains(track.key);
        row.trackPersonal.setSelected(liked);
        if (showHeart || showBookmark) {
            row.trackPersonal.setImageResource(showBookmark ? R.drawable.ic_bookmark
                    : liked ? R.drawable.ic_nav_heart : R.drawable.ic_favorite_outline);
            row.trackPersonal.setContentDescription(context.getString(showBookmark ? R.string.personal_save_link
                    : liked ? R.string.favorite_remove : R.string.favorite_add));
            row.trackPersonal.setOnClickListener(v -> {
                if (showBookmark) bookmark.accept(track);
                else {Ui.pulse(v);favorite.accept(track, !saved.contains(track.key));}
            });
        } else row.trackPersonal.setOnClickListener(null);
        row.trackOpen.setVisibility(clickable && !showBookmark && !(onMenu != null && (local || soundCloud))
                ? android.view.View.VISIBLE : android.view.View.GONE);
        if (onMenu != null && (local || soundCloud)) {
            row.getRoot().setOnCreateContextMenuListener((menu, v, info) -> onMenu.create(menu, track));
            row.trackMore.setVisibility(android.view.View.VISIBLE);
            row.trackMore.setOnClickListener(v -> row.getRoot().showContextMenu());
        } else {
            row.getRoot().setOnCreateContextMenuListener(null);
            row.getRoot().setLongClickable(false);
            row.trackMore.setVisibility(android.view.View.GONE);
            row.trackMore.setOnClickListener(null);
        }
        bindSelection(row, track, local, clickable);
    }

    private void bindSelection(RowTrackBinding row, MusicTrack track, boolean local, boolean clickable) {
        var context = row.getRoot().getContext();
        boolean selectable = selection != null && local && clickable && !fixture;
        boolean chosen = selectable && selection.active() && selection.contains(track);
        row.getRoot().setCardBackgroundColor(chosen ? androidx.core.graphics.ColorUtils.setAlphaComponent(
                androidx.core.content.ContextCompat.getColor(context, R.color.ds_primary), 48) : android.graphics.Color.TRANSPARENT);
        row.getRoot().setCheckable(selectable && selection.active());
        row.getRoot().setChecked(chosen);
        if (chosen) {
            row.trackSource.setText(context.getString(R.string.library_selected_row, context.getString(R.string.local_label)));
            row.trackSource.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.ds_primary));
        }
        if (!selectable) { row.getRoot().setOnLongClickListener(null); return; }
        row.getRoot().setOnClickListener(v -> {
            if (selection.active()) selection.toggle(track); // the selection listener rebinds rows
            else onTrack.accept(track);
        });
        row.getRoot().setOnLongClickListener(v -> {
            if (selection.active()) selection.toggle(track); else selection.start(track);
            return true; // the row's "more" button still opens the track menu
        });
    }

    @Override public void onBindViewHolder(@NonNull Holder holder,int position,@NonNull List<Object> payloads){
        if(payloads.isEmpty()){onBindViewHolder(holder,position);return;}
        var track=tracks.get(position);
        if(track.key.source!=MusicSource.LOCAL){onBindViewHolder(holder,position);return;}
        var row=holder.binding;var context=row.getRoot().getContext();
        boolean playing=track.key.storageKey().equals(playingKey);
        LocalDetails detail=localDetails==null?null:localDetails.apply(track);
        row.trackSource.setText(playing?R.string.now_playing:detail==null?R.string.local_label:detail.origin());
        row.trackSource.setTextColor(androidx.core.content.ContextCompat.getColor(context,playing?R.color.ds_success:R.color.ds_muted));
        boolean show=favorite!=null && !fixture;
        row.trackPersonal.setVisibility(show?android.view.View.VISIBLE:android.view.View.GONE);
        if(show){
            boolean liked=saved.contains(track.key);row.trackPersonal.setSelected(liked);
            row.trackPersonal.setImageResource(liked?R.drawable.ic_nav_heart:R.drawable.ic_favorite_outline);
            row.trackPersonal.setContentDescription(context.getString(liked?R.string.favorite_remove:R.string.favorite_add));
            row.trackPersonal.setOnClickListener(v->{Ui.pulse(v);favorite.accept(track,!saved.contains(track.key));});
        }
    }
    @Override public void onViewRecycled(@NonNull Holder holder){
        Ui.cancelCover(holder.binding.artwork);
        holder.binding.trackPersonal.animate().cancel();holder.binding.trackPersonal.setScaleX(1);holder.binding.trackPersonal.setScaleY(1);
        super.onViewRecycled(holder);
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
