package com.example.nghenhac.ui.library;

import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.data.database.PlaylistEntity;
import com.example.nghenhac.databinding.RowPersonalBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class PersonalRows extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public static final class Row {
        final String id, title, detail;
        MusicTrack track;
        PlaylistEntity playlist;
        boolean heading, unavailable, selected, favorite;
        Boolean checkbox;
        int icon, iconTint;

        public Row(String id, String title, String detail) {
            this.id = id;
            this.title = title;
            this.detail = detail;
        }

        public Row track(MusicTrack value) { track = value; return this; }
        /** Shortcut rows (Downloads, Favorites…) show their own symbol, matching the Home quick tiles. */
        public Row icon(int drawable, int tint) { icon = drawable; iconTint = tint; return this; }
        public Row playlist(PlaylistEntity value) { playlist = value; return this; }
        public long playlistId() { return playlist.id; }
    }

    public interface Menu { void open(View view, Row row); }

    private final Consumer<Row> click;
    private final Menu menu;
    private final List<Row> rows = new ArrayList<>();
    private Consumer<RecyclerView.ViewHolder> drag;
    private boolean reorder;

    public PersonalRows(Consumer<Row> click, Menu menu) { this.click = click; this.menu = menu; }

    public void submit(List<Row> next, boolean canDrag) {
        var old = new ArrayList<>(rows);
        boolean previousDrag = reorder;
        reorder = canDrag;
        var diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return old.size(); }
            @Override public int getNewListSize() { return next.size(); }
            @Override public boolean areItemsTheSame(int i, int j) { return old.get(i).id.equals(next.get(j).id); }
            @Override public boolean areContentsTheSame(int i, int j) {
                Row a = old.get(i), b = next.get(j);
                return previousDrag == reorder && a.title.equals(b.title) && Objects.equals(a.detail, b.detail)
                        && a.selected == b.selected && a.favorite == b.favorite
                        && a.unavailable == b.unavailable && Objects.equals(a.checkbox, b.checkbox)
                        && Objects.equals(a.track == null ? null : a.track.artwork,
                            b.track == null ? null : b.track.artwork)
                        && Objects.equals(a.playlist == null ? null : a.playlist.updatedAt,
                            b.playlist == null ? null : b.playlist.updatedAt);
            }
        });
        rows.clear();
        rows.addAll(next);
        diff.dispatchUpdatesTo(this);
    }

    void setDrag(Consumer<RecyclerView.ViewHolder> handle) { drag = handle; }
    List<Row> snapshot() { return new ArrayList<>(rows); }
    void move(int from, int to) { rows.add(to, rows.remove(from)); notifyItemMoved(from, to); }

    @Override public int getItemViewType(int position) { return rows.get(position).heading ? 1 : 0; }

    @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        var inflater = LayoutInflater.from(parent.getContext());
        if (type == 1) {
            View heading = inflater.inflate(R.layout.row_queue_section, parent, false);
            ViewCompat.setAccessibilityHeading(heading, true);
            return new RecyclerView.ViewHolder(heading) {};
        }
        return new Holder(RowPersonalBinding.inflate(inflater, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row model = rows.get(position);
        if (model.heading) {
            ((android.widget.TextView) holder.itemView).setText(model.title);
            return;
        }
        Holder bound = (Holder) holder;
        var row = bound.binding;
        row.name.setText(model.title);
        row.name.setTextColor(holder.itemView.getContext().getColor(model.selected ? R.color.ds_primary : R.color.ds_ink));
        var context = holder.itemView.getContext();
        var heart = model.favorite ? androidx.appcompat.content.res.AppCompatResources.getDrawable(context, R.drawable.ic_nav_heart) : null;
        if (heart != null) {
            heart = heart.mutate();
            int size = Math.round(16 * row.name.getResources().getDisplayMetrics().density);
            heart.setBounds(0, 0, size, size);
            heart.setTint(context.getColor(R.color.ds_primary));
        }
        row.name.setCompoundDrawablesRelative(null, null, heart, null);
        row.name.setContentDescription(model.favorite
                ? context.getString(R.string.personal_duration, model.title, context.getString(R.string.nav_favorites)) : null);
        row.detail.setText(model.detail);
        row.detail.setVisibility(model.detail == null || model.detail.isEmpty() ? View.GONE : View.VISIBLE);
        if (model.icon != 0) {
            int pad = Math.round(14 * context.getResources().getDisplayMetrics().density);
            row.artwork.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            row.artwork.setPadding(pad, pad, pad, pad);
            row.artwork.setTag(null); // drop any cover load still pending for a recycled row
            row.artwork.setImageResource(model.icon);
            row.artwork.setImageTintList(context.getColorStateList(model.iconTint));
            row.artwork.setBackgroundResource(R.drawable.mini_panel);
            row.artwork.setBackgroundTintList(context.getColorStateList(R.color.ds_raised));
        } else {
            row.artwork.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            row.artwork.setPadding(0, 0, 0, 0);
            row.artwork.setImageTintList(null);
            row.artwork.setBackgroundResource(R.drawable.artwork_mask);
            row.artwork.setBackgroundTintList(null);
        }
        if (model.icon == 0 && model.playlist != null) PlaylistArtwork.bind(row.artwork, model.playlist);
        else if (model.icon == 0) Ui.cover(row.artwork, model.track == null ? null : model.track.artwork,
                model.track == null ? null : model.track.sourceUri);
        row.checked.setVisibility(model.checkbox == null ? View.GONE : View.VISIBLE);
        row.checked.setChecked(Boolean.TRUE.equals(model.checkbox));
        holder.itemView.setOnClickListener(model.unavailable || click == null ? null : v -> {
            int index = holder.getBindingAdapterPosition();
            if (index != RecyclerView.NO_POSITION) click.accept(rows.get(index));
        });
        row.more.setVisibility(menu == null ? View.GONE : View.VISIBLE);
        row.more.setOnClickListener(menu == null ? null : v -> {
            int index = holder.getBindingAdapterPosition();
            if (index != RecyclerView.NO_POSITION) menu.open(v, rows.get(index));
        });
        holder.itemView.setOnCreateContextMenuListener(menu == null ? null : (popup, view, info) -> {
            int index = holder.getBindingAdapterPosition();
            if (index != RecyclerView.NO_POSITION) {
                popup.add(R.string.queue_options).setOnMenuItemClickListener(item -> {
                    menu.open(view, rows.get(index));
                    return true;
                });
            }
        });
        row.drag.setVisibility(reorder && drag != null ? View.VISIBLE : View.GONE);
        row.drag.setOnDragStart(reorder && drag!=null?()->drag.accept(holder):null);
        row.drag.setOnClickListener(v -> row.more.performClick());
    }

    @Override public int getItemCount() { return rows.size(); }

    private static final class Holder extends RecyclerView.ViewHolder {
        final RowPersonalBinding binding;
        Holder(RowPersonalBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
}
