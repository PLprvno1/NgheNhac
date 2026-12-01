package com.example.nghenhac.ui.player;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.data.lyrics.LyricsDocument;
import com.example.nghenhac.databinding.RowLyricsLineBinding;
import com.example.nghenhac.ui.Ui;

import java.util.function.IntConsumer;

final class LyricsAdapter extends RecyclerView.Adapter<LyricsAdapter.Holder> {
    private LyricsDocument document;
    private int active = -1;
    private boolean seekable;
    private final IntConsumer seek;

    LyricsAdapter(IntConsumer seek) {
        this.seek = seek;
    }

    void submit(LyricsDocument value) {
        if (document == value) return;
        int oldSize = getItemCount();
        document = value;
        active = -1;
        int newSize = getItemCount();
        int shared = Math.min(oldSize, newSize);
        if (shared > 0) notifyItemRangeChanged(0, shared);
        if (newSize > oldSize) notifyItemRangeInserted(oldSize, newSize - oldSize);
        if (oldSize > newSize) notifyItemRangeRemoved(newSize, oldSize - newSize);
    }

    int active() { return active; }

    void setActive(RecyclerView list, int next) {
        if (active == next) return;
        int previous = active;
        active = next;
        for (int i = 0; i < list.getChildCount(); i++) {
            Holder holder = (Holder) list.getChildViewHolder(list.getChildAt(i));
            int position = holder.getBindingAdapterPosition();
            if (position == RecyclerView.NO_POSITION) continue;
            if (position == previous || position == next || (position < previous) != (position < next)) {
                style(holder, position);
            }
        }
    }

    void setSeekable(RecyclerView list, boolean value) {
        if (seekable == value) return;
        seekable = value;
        for (int i = 0; i < list.getChildCount(); i++) {
            Holder holder = (Holder) list.getChildViewHolder(list.getChildAt(i));
            int position = holder.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION) style(holder, position);
        }
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(RowLyricsLineBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        var line = document.lines.get(position);
        holder.row.lyricText.setText(line.text.isEmpty() ? " " : line.text);
        holder.row.lyricTimestamp.setVisibility(document.synced() && !line.text.isEmpty() ? View.VISIBLE : View.GONE);
        if (document.synced()) {
            holder.row.lyricTimestamp.setText(Ui.time(holder.itemView.getContext(),
                    Math.max(0, document.playbackTime(position))));
        }
        style(holder, position);
    }

    private void style(Holder holder, int position) {
        if (document == null || position >= document.lines.size()) return;
        var row = holder.row;
        boolean current = document.synced() && position == active && !document.lines.get(position).text.isEmpty();
        holder.itemView.setSelected(current);
        holder.itemView.setBackgroundResource(current ? R.drawable.hero_panel : 0);
        row.lyricText.setTypeface(Typeface.DEFAULT, current ? Typeface.BOLD : Typeface.NORMAL);
        int ink = R.color.ds_ink;
        if (current) ink = R.color.ds_primary;
        else if (document.synced()) ink = position < active ? R.color.ds_lyric_past : R.color.ds_muted;
        row.lyricText.setTextColor(holder.itemView.getContext().getColor(ink));
        boolean clickable = seekable && document.synced() && !document.lines.get(position).text.isEmpty();
        holder.itemView.setClickable(clickable);
        holder.itemView.setFocusable(clickable);
    }

    @Override public int getItemCount() { return document == null ? 0 : document.lines.size(); }

    final class Holder extends RecyclerView.ViewHolder {
        final RowLyricsLineBinding row;

        Holder(RowLyricsLineBinding row) {
            super(row.getRoot());
            this.row = row;
            itemView.setOnClickListener(view -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) seek.accept(position);
            });
        }
    }
}
