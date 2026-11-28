package com.example.nghenhac.ui.player;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.media3.common.MediaItem;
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
        binding.clearUpcoming.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage(R.string.queue_clear_question)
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
        binding.queueCount.setText(getResources().getQuantityString(R.plurals.queue_count, count, count));
        binding.order.setText(state.shuffle ? R.string.queue_shuffled : R.string.queue_original);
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
                if (movedId == null) movedId = rows.items.get(from).mediaId;
                anchorId = rows.items.get(to).mediaId;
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

    private final class Rows extends RecyclerView.Adapter<Holder> {
        private final List<MediaItem> items = new ArrayList<>();
        private int current = -1;

        void replace(QueueState state) {
            List<MediaItem> before = new ArrayList<>(items);
            int previous = current;
            var diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
                @Override public int getOldListSize() { return before.size(); }
                @Override public int getNewListSize() { return state.ordered.size(); }
                @Override public boolean areItemsTheSame(int oldPosition, int newPosition) {
                    return before.get(oldPosition).mediaId.equals(state.ordered.get(newPosition).mediaId);
                }
                @Override public boolean areContentsTheSame(int oldPosition, int newPosition) {
                    return oldPosition == newPosition && previous == state.current
                            && before.size() == state.ordered.size()
                            && before.get(oldPosition).mediaMetadata.equals(state.ordered.get(newPosition).mediaMetadata);
                }
            });
            items.clear();
            items.addAll(state.ordered);
            current = state.current;
            diff.dispatchUpdatesTo(this);
        }

        boolean isUpcoming(int index) { return current >= 0 && index > current && index < items.size(); }

        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(RowQueueBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
            MediaItem item = items.get(position);
            var row = holder.binding;
            var metadata = item.mediaMetadata;
            int status = position == current ? R.string.queue_current
                    : isUpcoming(position) ? R.string.queue_upcoming : R.string.queue_previous;
            row.queueBadge.setText(getString(R.string.queue_position, position + 1, getString(status)));
            row.queueItemTitle.setText(Ui.or(QueueActivity.this, metadata.title, R.string.track_missing_title));
            row.queueItemCaption.setText(getString(R.string.queue_track_caption,
                    Ui.or(QueueActivity.this, metadata.artist, R.string.unknown_artist),
                    metadata.durationMs == null ? getString(R.string.unknown_duration)
                            : Ui.time(QueueActivity.this, metadata.durationMs)));
            Ui.cover(row.queueArtwork, metadata.artworkUri == null ? null : metadata.artworkUri.toString(),
                    QueueMedia.uri(item));
            row.details.setOnClickListener(v -> playback.select(item.mediaId, QueueActivity.this::editResult));
            row.editActions.setVisibility(position == current ? View.GONE : View.VISIBLE);
            row.queueRemove.setOnClickListener(v -> playback.remove(item.mediaId, QueueActivity.this::editResult));
            boolean canMove = isUpcoming(position) && items.size() - current > 2;
            row.queueDrag.setVisibility(canMove ? View.VISIBLE : View.GONE);
            row.queueOptions.setVisibility(canMove ? View.VISIBLE : View.GONE);
            row.queueDrag.setOnTouchListener((view, motion) -> {
                if (motion.getActionMasked() == MotionEvent.ACTION_DOWN) touchHelper.startDrag(holder);
                return false;
            });
            row.queueDrag.setOnClickListener(v -> showMovement(holder, v, item.mediaId));
            row.queueOptions.setOnClickListener(v -> showMovement(holder, v, item.mediaId));
        }

        private void showMovement(Holder holder, View anchor, String id) {
            int position = holder.getBindingAdapterPosition();
            if (!isUpcoming(position) || !items.get(position).mediaId.equals(id)) return;
            PopupMenu menu = new PopupMenu(QueueActivity.this, anchor);
            if (isUpcoming(position - 1)) addMovement(menu, R.string.queue_move_up, id, position - 1, false);
            if (isUpcoming(position + 1)) addMovement(menu, R.string.queue_move_down, id, position + 1, true);
            menu.show();
        }

        private void addMovement(PopupMenu menu, int label, String id, int target, boolean after) {
            String anchorId = items.get(target).mediaId;
            menu.getMenu().add(label).setOnMenuItemClickListener(action -> {
                playback.move(id, anchorId, after, QueueActivity.this::editResult);
                return true;
            });
        }

        @Override public int getItemCount() { return items.size(); }
    }

    private static final class Holder extends RecyclerView.ViewHolder {
        final RowQueueBinding binding;
        Holder(RowQueueBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
