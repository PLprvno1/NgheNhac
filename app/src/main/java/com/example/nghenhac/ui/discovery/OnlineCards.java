package com.example.nghenhac.ui.discovery;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.ui.Ui;

import java.util.function.Consumer;

public final class OnlineCards<T> extends ListAdapter<OnlineCards.Card<T>, OnlineCards.Holder> {
    public static final class Card<T> {
        private final String id;
        private final String title;
        private final String subtitle;
        private final String artwork;
        private final T item;

        public Card(String id, String title, String subtitle, String artwork, T item) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.artwork = artwork;
            this.item = item;
        }

        public String id() { return id; }
        public String title() { return title; }
        public String subtitle() { return subtitle; }
        public String artwork() { return artwork; }
        public T item() { return item; }
    }
    private final Consumer<T> click;
    private final boolean horizontal;
    private Consumer<T> bookmarkAction;
    private Consumer<T> downloadAction;
    private java.util.function.Predicate<T> downloadable;
    private java.util.function.Function<T, MusicTrack> favoriteTrack;
    private java.util.function.BiConsumer<MusicTrack, Boolean> favoriteAction;
    private java.util.Set<TrackKey> favoriteKeys = java.util.Set.of();
    private java.util.function.BiConsumer<View, T> moreAction;

    public OnlineCards(boolean horizontal, Consumer<T> click) {
        super(new DiffUtil.ItemCallback<Card<T>>() {
            @Override public boolean areItemsTheSame(@NonNull Card<T> before, @NonNull Card<T> after) {
                return before.id().equals(after.id());
            }

            @Override public boolean areContentsTheSame(@NonNull Card<T> before, @NonNull Card<T> after) {
                return java.util.Objects.equals(before.title(), after.title())
                        && java.util.Objects.equals(before.subtitle(), after.subtitle())
                        && java.util.Objects.equals(before.artwork(), after.artwork())
                        && java.util.Objects.equals(before.item(), after.item());
            }
        });
        this.horizontal = horizontal;
        this.click = click;
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = horizontal ? R.layout.row_online_card : R.layout.row_online_result;
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        Card<T> card = getItem(position);
        holder.title.setText(card.title());
        holder.subtitle.setText(card.subtitle());
        Ui.cover(holder.artwork, card.artwork(), null);
        holder.itemView.setOnClickListener(v -> click.accept(card.item()));
        if (holder.bookmark != null) {
            boolean enabled = bookmarkAction != null;
            holder.bookmark.setVisibility(enabled ? View.VISIBLE : View.GONE);
            holder.arrow.setVisibility(enabled || moreAction != null ? View.GONE : View.VISIBLE);
            holder.bookmark.setOnClickListener(enabled ? v -> bookmarkAction.accept(card.item()) : null);
        }
        if (holder.more != null) {
            holder.more.setVisibility(moreAction == null ? View.GONE : View.VISIBLE);
            holder.more.setOnClickListener(moreAction == null ? null : v -> moreAction.accept(v, card.item()));
        }
        if (holder.download != null) {
            boolean enabled = downloadAction != null && (downloadable == null || downloadable.test(card.item()));
            holder.download.setVisibility(enabled ? View.VISIBLE : View.GONE);
            holder.download.setOnClickListener(enabled ? v -> downloadAction.accept(card.item()) : null);
        }
        if (holder.favorite != null) {
            MusicTrack track = favoriteTrack == null ? null : favoriteTrack.apply(card.item());
            holder.favorite.setVisibility(track == null ? View.GONE : View.VISIBLE);
            Ui.favorite(holder.favorite, track != null && favoriteKeys.contains(track.key));
            holder.favorite.setOnClickListener(track == null ? null : v ->
                    favoriteAction.accept(track, !favoriteKeys.contains(track.key)));
        }
    }

    @Override public void onViewRecycled(@NonNull Holder holder){
        Ui.cancelCover(holder.artwork);super.onViewRecycled(holder);
    }

    public void setBookmarkAction(Consumer<T> action) { bookmarkAction = action; }
    public void setMoreAction(java.util.function.BiConsumer<View, T> action) { moreAction = action; }

    public void setFavoriteAction(java.util.function.Function<T, MusicTrack> track,
                                  java.util.function.BiConsumer<MusicTrack, Boolean> action) {
        favoriteTrack = track;
        favoriteAction = action;
    }

    public void updateFavorites(java.util.List<MusicTrack> tracks) {
        var previous = favoriteKeys;
        favoriteKeys = tracks.stream().map(track -> track.key).collect(java.util.stream.Collectors.toSet());
        if (favoriteTrack == null || previous.equals(favoriteKeys)) return;
        for (int i = 0; i < getItemCount(); i++) {
            MusicTrack track = favoriteTrack.apply(getItem(i).item());
            if (track != null && previous.contains(track.key) != favoriteKeys.contains(track.key)) notifyItemChanged(i);
        }
    }

    /** TASK15A: per-row download entry (capability is decided on tap, the predicate only hides ineligible rows). */
    public void setDownloadAction(Consumer<T> action, java.util.function.Predicate<T> eligible) {
        downloadAction = action;
        downloadable = eligible;
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final ImageView artwork;
        final View bookmark, arrow, download, more;
        final ImageView favorite;

        Holder(View row) {
            super(row);
            title = row.findViewById(R.id.online_title);
            subtitle = row.findViewById(R.id.online_subtitle);
            artwork = row.findViewById(R.id.online_artwork);
            bookmark = row.findViewById(R.id.online_bookmark);
            arrow = row.findViewById(R.id.online_open);
            download = row.findViewById(R.id.online_download);
            favorite = row.findViewById(R.id.online_favorite);
            more = row.findViewById(R.id.online_more);
        }
    }
}
