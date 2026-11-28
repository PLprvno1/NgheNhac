package com.example.nghenhac.ui.discovery;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.databinding.RowOnlineCardBinding;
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
        var binding = RowOnlineCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        if (horizontal) {
            var params = binding.getRoot().getLayoutParams();
            params.width = parent.getResources().getDimensionPixelSize(R.dimen.discovery_card_width);
            binding.getRoot().setLayoutParams(params);
        }
        return new Holder(binding);
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        Card<T> card = getItem(position);
        holder.binding.onlineTitle.setText(card.title());
        holder.binding.onlineSubtitle.setText(card.subtitle());
        Ui.cover(holder.binding.onlineArtwork, card.artwork(), null);
        holder.binding.getRoot().setOnClickListener(v -> click.accept(card.item()));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final RowOnlineCardBinding binding;

        Holder(RowOnlineCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
