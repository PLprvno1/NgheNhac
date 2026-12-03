package com.example.nghenhac.ui.player;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.view.ViewCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivityQueueBinding;
import com.example.nghenhac.databinding.RowQueueBinding;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.playback.nativeaudio.QueueState;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

@OptIn(markerClass = UnstableApi.class)
public final class QueueActivity extends AppCompatActivity {
    private ActivityQueueBinding binding;
    private NativePlayback playback;
    private Rows rows;
    private ItemTouchHelper touchHelper;
    private QueueState latest;
    private String movedId;
    private String anchorId;
    private boolean insertAfter;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityQueueBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        playback = MusicApplication.from(this).playback;
        rows = new Rows();
        binding.queueRows.setLayoutManager(new LinearLayoutManager(this));
        binding.queueRows.setAdapter(rows);
        setupDrag();
        binding.clearUpcoming.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setMessage(latest != null && latest.repeat == Player.REPEAT_MODE_ALL && latest.current > 0
                        ? R.string.queue_clear_editable_question : R.string.queue_clear_question)
                .setNegativeButton(R.string.cancel_action, null)
                .setPositiveButton(R.string.queue_clear, (dialog, which) -> playback.clearUpcoming(accepted ->
                        feedback(accepted ? R.string.queue_cleared : R.string.queue_edit_error))).show());
        playback.queue().observe(this, queue -> {
            latest = queue;
            if (movedId == null) render(queue);
        });
        playback.state().observe(this, stateUpdate -> {
            binding.queueError.setVisibility(stateUpdate.error ? View.VISIBLE : View.GONE);
            if (stateUpdate.error && !Integer.valueOf(stateUpdate.errorMessage).equals(binding.queueError.getTag())) {
                binding.queueError.setTag(stateUpdate.errorMessage);
                binding.queueError.setText(stateUpdate.errorMessage);
            }
        });
    }

    private void render(QueueState state) {
        if (state == null) return;
        int count = state.ordered.size();
        int start = Math.max(0, state.current + 1);
        int following = state.repeat == Player.REPEAT_MODE_ALL ? Math.max(0, state.current) : 0;
        int upcoming = state.repeat == Player.REPEAT_MODE_ONE ? 0 : count - start + following;
        String summary = getResources().getQuantityString(R.plurals.queue_upcoming_count, upcoming, upcoming);
        if (upcoming > 0) {
            long total = 0;
            boolean known = true;
            for (int i = 0; i < count; i++) {
                if (i < start && i >= following) continue;
                Long duration = state.ordered.get(i).mediaMetadata.durationMs;
                if (duration == null || duration <= 0) { known = false; break; }
                total += duration;
            }
            if (known) summary = getString(R.string.queue_upcoming_time, summary, Ui.time(this, total));
        }
        binding.queueCount.setText(summary);
        String order = getString(state.shuffle ? R.string.queue_shuffled : R.string.queue_original);
        if (state.repeat == Player.REPEAT_MODE_ONE && state.current >= 0) {
            order += "\n" + getString(R.string.queue_repeat_current_hint);
        }
        binding.order.setText(order);
        binding.order.setVisibility(count == 0 ? View.GONE : View.VISIBLE);
        binding.queueEmpty.setText(R.string.queue_empty);
        binding.queueEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        binding.clearUpcoming.setVisibility(state.current >= 0 && state.current < count - 1 ? View.VISIBLE : View.GONE);
        rows.replace(state);
    }

    private void setupDrag() {
        touchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override public boolean isLongPressDragEnabled() { return false; }

            @Override public int getDragDirs(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder holder) {
                return rows.isUpcoming(holder.getBindingAdapterPosition()) ? super.getDragDirs(list, holder) : 0;
            }

            @Override public boolean onMove(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder origin,
                                            @NonNull RecyclerView.ViewHolder target) {
                int from = origin.getBindingAdapterPosition();
                int to = target.getBindingAdapterPosition();
                if (!rows.isUpcoming(from) || !rows.isUpcoming(to)) return false;
                if (movedId == null) movedId = rows.items.get(from).item.mediaId;
                anchorId = rows.items.get(to).item.mediaId;
                insertAfter = to > from;
                rows.items.add(to, rows.items.remove(from));
                rows.notifyItemMoved(from, to);
                return true;
            }

            @Override public void clearView(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder holder) {
                super.clearView(list, holder);
                if (movedId == null) return;
                String id = movedId;
                String anchor = anchorId;
                boolean after = insertAfter;
                movedId = null;
                anchorId = null;
                list.post(() -> {
                    render(latest);
                    playback.move(id, anchor, after, QueueActivity.this::editResult);
                });
            }

            @Override public void onSwiped(@NonNull RecyclerView.ViewHolder holder, int direction) {}
        });
        touchHelper.attachToRecyclerView(binding.queueRows);
    }

    private void editResult(boolean success) {
        if (!success) feedback(R.string.queue_edit_error);
    }

    private void feedback(int text) {
        if (binding.getRoot().isAttachedToWindow()) {
            Snackbar.make(binding.getRoot(), text, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override protected void onStart() { super.onStart(); playback.connect(); }
    @Override protected void onStop() { playback.disconnect(); super.onStop(); }

    private static final class Entry {
        final int section;
        final MediaItem item;

        Entry(int section, MediaItem item) {
            this.section = section;
            this.item = item;
        }
    }

    private final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<Entry> items = new ArrayList<>();

        void replace(QueueState state) {
            List<Entry> before = new ArrayList<>(items);
            List<Entry> after = new ArrayList<>();
            if (state.current >= 0) {
                section(after, state, R.string.queue_section_current, state.current, state.current + 1);
                section(after, state, R.string.queue_section_upcoming, state.current + 1, state.ordered.size());
                section(after, state, state.repeat == Player.REPEAT_MODE_ALL
                        ? R.string.queue_section_wrap : R.string.queue_previous, 0, state.current);
            } else {
                section(after, state, R.string.queue_section_upcoming, 0, state.ordered.size());
            }
            var diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
                @Override public int getOldListSize() { return before.size(); }
                @Override public int getNewListSize() { return after.size(); }
                @Override public boolean areItemsTheSame(int oldPosition, int newPosition) {
                    Entry old = before.get(oldPosition), next = after.get(newPosition);
                    if (old.item == null || next.item == null) return old.item == next.item && old.section == next.section;
                    return old.item.mediaId.equals(next.item.mediaId);
                }
                @Override public boolean areContentsTheSame(int oldPosition, int newPosition) {
                    Entry old = before.get(oldPosition), next = after.get(newPosition);
                    if (old.item == null) return old.section == next.section;
                    return old.section == next.section && old.item.mediaMetadata.equals(next.item.mediaMetadata)
                            && canMove(before, oldPosition) == canMove(after, newPosition);
                }
            });
            items.clear();
            items.addAll(after);
            diff.dispatchUpdatesTo(this);
        }

        private void section(List<Entry> target, QueueState state, int title, int start, int end) {
            if (start >= end) return;
            target.add(new Entry(title, null));
            for (int index = start; index < end; index++) target.add(new Entry(title, state.ordered.get(index)));
        }

        private boolean isUpcoming(List<Entry> entries, int index) {
            return index >= 0 && index < entries.size() && entries.get(index).item != null
                    && entries.get(index).section == R.string.queue_section_upcoming;
        }

        boolean isUpcoming(int index) { return isUpcoming(items, index); }

        private boolean canMove(List<Entry> entries, int index) {
            return isUpcoming(entries, index) && (isUpcoming(entries, index - 1) || isUpcoming(entries, index + 1));
        }

        @Override public int getItemViewType(int position) { return items.get(position).item == null ? 0 : 1; }

        @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            if (viewType == 0) return new SectionHolder(inflater.inflate(R.layout.row_queue_section, parent, false));
            return new Holder(RowQueueBinding.inflate(inflater, parent, false));
        }

        @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Entry entry = items.get(position);
            if (entry.item == null) {
                ((TextView) holder.itemView).setText(entry.section);
                return;
            }
            Holder song = (Holder) holder;
            MediaItem item = entry.item;
            var row = song.binding;
            var metadata = item.mediaMetadata;
            boolean current = entry.section == R.string.queue_section_current;
            // TASK 18A: the section heading already says "Đang phát"/"Phát tiếp theo"; repeat the
            // badge only for sections whose rows need the extra hint.
            boolean redundant = current || isUpcoming(position);
            row.queueBadge.setVisibility(redundant ? View.GONE : View.VISIBLE);
            if (!redundant) row.queueBadge.setText(entry.section);
            androidx.core.view.ViewCompat.setStateDescription(row.details, current ? getString(R.string.queue_current)
                    : redundant ? getString(R.string.queue_upcoming) : null);
            row.queueItemTitle.setText(Ui.or(QueueActivity.this, metadata.title, R.string.track_missing_title));
            row.queueItemTitle.setTextColor(getColor(current ? R.color.ds_primary : R.color.ds_ink));
            row.queueNowIcon.setVisibility(current ? View.VISIBLE : View.GONE);
            row.queueItemCaption.setText(getString(R.string.queue_track_caption,
                    Ui.or(QueueActivity.this, metadata.artist, R.string.unknown_artist),
                    metadata.durationMs == null ? getString(R.string.unknown_duration)
                            : Ui.time(QueueActivity.this, metadata.durationMs)));
            if (!item.mediaId.equals(song.artworkId)) {
                song.artworkId = item.mediaId;
                Ui.cover(row.queueArtwork, metadata.artworkUri == null ? null : metadata.artworkUri.toString(),
                        QueueMedia.uri(item));
            }
            row.details.setOnClickListener(v -> playback.select(item.mediaId, QueueActivity.this::editResult));
            row.queueOptions.setVisibility(current ? View.GONE : View.VISIBLE);
            row.queueOptions.setOnClickListener(v -> showActions(song, v));
            row.queueDrag.setVisibility(canMove(items, position) ? View.VISIBLE : View.GONE);
            row.queueDrag.setOnDragStart(()->touchHelper.startDrag(song));
            row.queueDrag.setOnClickListener(v -> showActions(song, v));
        }

        private void showActions(Holder holder, View anchor) {
            int position = holder.getBindingAdapterPosition();
            if (position < 0 || position >= items.size()) return;
            Entry entry = items.get(position);
            if (entry.item == null || entry.section == R.string.queue_section_current) return;
            String id = entry.item.mediaId;
            PopupMenu menu = new PopupMenu(QueueActivity.this, anchor);
            menu.getMenu().add(R.string.queue_play_now).setOnMenuItemClickListener(action -> {
                playback.select(id, QueueActivity.this::editResult);
                return true;
            });
            if (canMove(items, position)) {
                if (isUpcoming(position - 1)) addMovement(menu, R.string.queue_move_up, id, position - 1, false);
                if (isUpcoming(position + 1)) addMovement(menu, R.string.queue_move_down, id, position + 1, true);
            }
            if (QueueMedia.trackKey(entry.item) != null) {
                var metadata = entry.item.mediaMetadata;
                var track = com.example.nghenhac.data.local.LocalMusicProvider.track(
                        android.net.Uri.parse(QueueMedia.uri(entry.item)),
                        metadata.title == null ? null : metadata.title.toString(),
                        metadata.artist == null ? null : metadata.artist.toString(),
                        metadata.albumTitle == null ? null : metadata.albumTitle.toString(), metadata.durationMs);
                menu.getMenu().add(R.string.personal_add_playlist).setOnMenuItemClickListener(action -> {
                    com.example.nghenhac.ui.library.PlaylistDialogs.add(QueueActivity.this, track);
                    return true;
                });
            }
            menu.getMenu().add(R.string.queue_remove).setOnMenuItemClickListener(action -> {
                playback.remove(id, QueueActivity.this::editResult);
                return true;
            });
            menu.show();
        }

        private void addMovement(PopupMenu menu, int label, String id, int target, boolean after) {
            String anchorId = items.get(target).item.mediaId;
            menu.getMenu().add(label).setOnMenuItemClickListener(action -> {
                playback.move(id, anchorId, after, QueueActivity.this::editResult);
                return true;
            });
        }

        @Override public int getItemCount() { return items.size(); }
    }

    private static final class SectionHolder extends RecyclerView.ViewHolder {
        SectionHolder(View view) {
            super(view);
            ViewCompat.setAccessibilityHeading(view, true);
        }
    }

    private static final class Holder extends RecyclerView.ViewHolder {
        final RowQueueBinding binding;
        String artworkId;
        Holder(RowQueueBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
