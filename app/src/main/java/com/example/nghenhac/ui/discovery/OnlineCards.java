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
            holder.arrow.setVisibility(enabled ? View.GONE : View.VISIBLE);
            holder.bookmark.setOnClickListener(enabled ? v -> bookmarkAction.accept(card.item()) : null);
        }
    }

    @Override public void onViewRecycled(@NonNull Holder holder){
        Ui.cancelCover(holder.artwork);super.onViewRecycled(holder);
    }

    public void setBookmarkAction(Consumer<T> action) { bookmarkAction = action; }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final ImageView artwork;
        final View bookmark, arrow;

        Holder(View row) {
            super(row);
            title = row.findViewById(R.id.online_title);
            subtitle = row.findViewById(R.id.online_subtitle);
            artwork = row.findViewById(R.id.online_artwork);
            bookmark = row.findViewById(R.id.online_bookmark);
            arrow = row.findViewById(R.id.online_open);
        }
    }
}
