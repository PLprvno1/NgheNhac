package com.example.nghenhac.ui.download;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.DownloadSourceResolver;
import com.example.nghenhac.data.download.DownloadTask;
import com.example.nghenhac.databinding.ActivityDownloadManagerBinding;
import com.example.nghenhac.databinding.RowDownloadTaskBinding;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DownloadManagerActivity extends AppCompatActivity {
    private MusicApplication app;
    private ActivityDownloadManagerBinding binding;
    private com.example.nghenhac.data.local.LocalMediaObserver media;
    private final androidx.activity.result.ActivityResultLauncher<String[]> documents = registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                try {
                    getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    var info = com.example.nghenhac.data.local.LocalFileInfo.read(this, uri.toString());
                    choose(DownloadSourceResolver.localFile(uri, info.name()));
                } catch (IllegalArgumentException | SecurityException failure) {
                    Snackbar.make(binding.getRoot(), R.string.download_error_source, Snackbar.LENGTH_LONG).show();
                }
            });

    public static void open(AppCompatActivity host) {
        host.startActivity(new Intent(host, DownloadManagerActivity.class));
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        EdgeToEdge.enable(this);
        binding = ActivityDownloadManagerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        app = MusicApplication.from(this);
        media = new com.example.nghenhac.data.local.LocalMediaObserver(this, app.downloads::reconcileFiles);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.offline.setOnClickListener(v -> OfflineMusicActivity.open(this, null, false));
        binding.addUrl.setOnClickListener(v -> prompt());
        binding.sample.setOnClickListener(v -> catalog());
        binding.pickConversionFile.setOnClickListener(v -> documents.launch(new String[]{"audio/*", "application/ogg", "video/mp4"}));
        var rows = new Rows();
        binding.tasks.setLayoutManager(new LinearLayoutManager(this));
        binding.tasks.setAdapter(rows);
        app.downloads.tasks().observe(this, tasks -> {
            binding.empty.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
            rows.show(tasks);
        });
    }

    @Override protected void onStart() { super.onStart(); media.start(); }
    @Override protected void onResume() { super.onResume(); app.downloads.reconcileFiles(); }
    @Override protected void onStop() { media.stop(); super.onStop(); }

    private void catalog() {
        var sources = app.downloads.resolver.catalog();
        String[] names = sources.stream().map(row -> getString(R.string.download_catalog_item, row.title(),
                row.format(), row.rights())).toArray(String[]::new);
        new MaterialAlertDialogBuilder(this).setTitle(R.string.download_catalog)
                .setItems(names, (dialog, index) -> catalogItem(sources.get(index))).show();
    }

    private void catalogItem(DownloadSourceResolver.Source source) {
        boolean youtube = source.key().startsWith("YOUTUBE:");
        boolean soundCloud = com.example.nghenhac.BuildConfig.DEBUG && source.key().startsWith("SOUNDCLOUD:");
        if (!youtube && !soundCloud) { choose(source); return; }
        new MaterialAlertDialogBuilder(this).setTitle(source.title())
                .setItems(new CharSequence[]{getText(R.string.download_mp3), getText(R.string.download_open_player)},
                        (dialog, action) -> {
                            if (action == 0) choose(source);
                            else if (youtube) {
                                var key = new com.example.nghenhac.domain.model.TrackKey(
                                        com.example.nghenhac.domain.model.MusicSource.YOUTUBE, source.key().substring(8));
                                var track = new com.example.nghenhac.domain.model.MusicTrack(key, source.title(),
                                        source.artist(), null, null, null, null,
                                        com.example.nghenhac.domain.model.MusicTrack.Availability.UNKNOWN);
                                Ui.openOnlineTrack(this, track, java.util.Collections.singletonList(track));
                            } else com.example.nghenhac.playback.soundcloud.SoundCloudDiscoveryActivity.openPublicLink(
                                    this, source.key().substring("SOUNDCLOUD:".length()), false);
                        }).show();
    }

    private void prompt() {
        var input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(R.string.download_url_hint);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        var container = new android.widget.FrameLayout(this);
        int padding = getResources().getDimensionPixelSize(R.dimen.screen_padding);
        container.setPadding(padding, 0, padding, 0);
        container.addView(input, new android.widget.FrameLayout.LayoutParams(-1, -2));
        var dialog = new MaterialAlertDialogBuilder(this).setTitle(R.string.download_add_url)
                .setMessage(R.string.download_url_explain).setView(container).setNegativeButton(R.string.cancel_action, null)
                .setPositiveButton(android.R.string.ok, null).show();
        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                var source = app.downloads.resolver.independentFile(input.getText().toString());
                dialog.dismiss();
                choose(source);
            } catch (IllegalArgumentException failure) { input.setError(getString(R.string.download_url_invalid)); }
        });
    }

    private void choose(DownloadSourceResolver.Source source) {
        app.downloads.resolve(source.key(), row -> {
            if (isFinishing() || isDestroyed()) return;
            if (row != null && DownloadTask.COMPLETED.equals(row.state)) OfflineMusicActivity.open(this, row.trackKey, false);
            else if (row != null && row.pending()) Snackbar.make(binding.getRoot(), R.string.download_working, Snackbar.LENGTH_SHORT).show();
            else if (row == null || app.downloads.canRetryWithAddress(row)) DownloadUi.confirm(this, source);
            else Snackbar.make(binding.getRoot(), R.string.download_state_failed, Snackbar.LENGTH_SHORT).show();
        });
    }

    private static int group(DownloadTask task) {
        return switch (task.state) {
            case DownloadTask.QUEUED -> 0;
            case DownloadTask.CONNECTING, DownloadTask.DOWNLOADING -> 1;
            case DownloadTask.VALIDATING, DownloadTask.VALIDATING_INPUT, DownloadTask.CONVERTING,
                    DownloadTask.VALIDATING_OUTPUT, DownloadTask.SAVING -> 2;
            case DownloadTask.COMPLETED -> 3;
            default -> 4;
        };
    }

    private final class Rows extends RecyclerView.Adapter<Row> {
        private final int[] headings = {R.string.download_state_queue, R.string.download_working,
                R.string.download_state_processing, R.string.download_group_complete, R.string.polish_download_incomplete};
        private List<DownloadTask> values = java.util.Collections.emptyList();
        private final java.util.Set<String> active = new java.util.HashSet<>();

        void show(List<DownloadTask> tasks) {
            var ordered = new ArrayList<>(tasks);
            ordered.sort(Comparator.comparingInt(DownloadManagerActivity::group));
            var nextActive = new java.util.HashSet<String>();
            for (DownloadTask task : tasks) if (task.pending()) nextActive.add(task.id);
            boolean newActive = !active.containsAll(nextActive);
            active.clear();
            active.addAll(nextActive);
            var old = values;
            values = ordered;
            androidx.recyclerview.widget.DiffUtil.calculateDiff(new androidx.recyclerview.widget.DiffUtil.Callback() {
                @Override public int getOldListSize() { return old.size(); }
                @Override public int getNewListSize() { return values.size(); }
                @Override public boolean areItemsTheSame(int a, int b) { return old.get(a).id.equals(values.get(b).id); }
                @Override public boolean areContentsTheSame(int a, int b) {
                    var left = old.get(a);
                    var right = values.get(b);
                    return left.state.equals(right.state) && left.bytes == right.bytes && left.total == right.total
                            && left.attempts == right.attempts && left.title.equals(right.title)
                            && (a == 0 || group(old.get(a - 1)) != group(left)) == (b == 0 || group(values.get(b - 1)) != group(right));
                }
            }).dispatchUpdatesTo(this);
            if (newActive) binding.tasks.scrollToPosition(0);
        }

        @NonNull @Override public Row onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Row(RowDownloadTaskBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override public void onBindViewHolder(@NonNull Row holder, int index) {
            var row = values.get(index);
            var item = holder.binding;
            boolean complete = DownloadTask.COMPLETED.equals(row.state);
            item.group.setVisibility(index == 0 || group(values.get(index - 1)) != group(row) ? View.VISIBLE : View.GONE);
            item.group.setText(headings[group(row)]);
            item.title.setText(row.title);
            item.status.setText(DownloadUi.state(row.state));
            item.status.setTextColor(getColor(complete ? R.color.ds_primary : R.color.ds_muted));
            int error = DownloadUi.failure(row.failure);
            int percent = row.total > 0 ? (int) Math.min(100, row.bytes * 100 / row.total) : 0;
            String current = DownloadUi.size(DownloadManagerActivity.this, row.bytes);
            boolean converting = DownloadTask.CONVERTING.equals(row.state);
            item.bytes.setVisibility(converting && row.total <= 0 ? View.GONE : View.VISIBLE);
            item.bytes.setText(error != 0 ? getString(error) : converting
                    ? getString(R.string.download_convert_percent, percent) : row.total > 0 && row.pending()
                    ? getString(R.string.download_progress_percent,
                            getString(R.string.download_progress_pair, current, DownloadUi.size(DownloadManagerActivity.this, row.total)), percent)
                    : current);
            boolean indeterminate = row.total <= 0;
            if (item.progress.isIndeterminate() != indeterminate) {
                item.progress.setVisibility(View.INVISIBLE);
                item.progress.setIndeterminate(indeterminate);
            }
            if (!indeterminate) item.progress.setProgressCompat(percent, false);
            item.progress.setVisibility(row.pending() ? View.VISIBLE : View.GONE);
            Ui.cover(item.cover, null, complete ? row.localUri : null);
            item.action.setVisibility(row.pending() || complete || app.downloads.canRetry(row) ? View.VISIBLE : View.GONE);
            item.action.setIconResource(complete ? R.drawable.ic_download_done : 0);
            if (complete) item.action.setIconTintResource(R.color.ds_primary);
            item.action.setText(complete ? R.string.download_play_offline : row.pending() ? R.string.cancel_action : R.string.retry);
            item.action.setOnClickListener(v -> {
                if (complete) play(row);
                else if (row.pending()) app.downloads.cancel(row.id);
                else try {
                    app.downloads.retry(DownloadManagerActivity.this, row);
                } catch (IllegalStateException | SecurityException failure) {
                    Snackbar.make(binding.getRoot(), R.string.download_error_interrupted, Snackbar.LENGTH_SHORT).show();
                }
            });
            item.item.setOnClickListener(complete ? v -> play(row) : row.pending() ? null : v -> {
                var dialog = new MaterialAlertDialogBuilder(DownloadManagerActivity.this)
                        .setTitle(row.title).setMessage(R.string.download_dismiss_failure_message)
                        .setNegativeButton(R.string.cancel_action, null)
                        .setNeutralButton(R.string.download_dismiss_failure, (d, which) ->
                                app.downloads.dismissFailure(row.id, removed -> {
                                    if (!removed && !isDestroyed()) Snackbar.make(binding.getRoot(),
                                            R.string.download_error_interrupted, Snackbar.LENGTH_SHORT).show();
                                }));
                if (app.downloads.canRetry(row)) dialog.setPositiveButton(R.string.retry,
                        (d, which) -> app.downloads.retry(DownloadManagerActivity.this, row));
                dialog.show();
            });
        }

        private void play(DownloadTask row) {
            app.downloads.resolve(row.sourceKey, current -> {
                if (isFinishing() || isDestroyed()) return;
                if (current != null && DownloadTask.COMPLETED.equals(current.state)) OfflineMusicActivity.open(DownloadManagerActivity.this, current.trackKey, false);
                else Snackbar.make(binding.getRoot(), R.string.download_missing_file, Snackbar.LENGTH_LONG).show();
            });
        }

        @Override public int getItemCount() { return values.size(); }
    }

    private static final class Row extends RecyclerView.ViewHolder {
        final RowDownloadTaskBinding binding;
        Row(RowDownloadTaskBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
}

