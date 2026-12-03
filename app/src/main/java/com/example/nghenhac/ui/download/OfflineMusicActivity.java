package com.example.nghenhac.ui.download;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.media3.common.util.UnstableApi;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.DownloadTask;
import com.example.nghenhac.data.download.DownloadSourceResolver;
import com.example.nghenhac.data.local.LocalFileInfo;
import com.example.nghenhac.data.local.LocalMediaObserver;
import com.example.nghenhac.databinding.ActivityOfflineMusicBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.library.LibraryText;
import com.example.nghenhac.ui.player.AudioPlayerActivity;
import com.example.nghenhac.ui.player.NativeTrackMenu;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@OptIn(markerClass = UnstableApi.class)
public final class OfflineMusicActivity extends AppCompatActivity {
    private ActivityOfflineMusicBinding binding;
    private MusicApplication app;
    private TrackAdapter adapter;
    private LocalMediaObserver media;
    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable refreshSoon = this::reload;
    private List<MusicTrack> tracks = Collections.emptyList();
    private Map<String, DownloadTask> managed = Collections.emptyMap();
    private Map<String, LocalFileInfo> fileInfo = Collections.emptyMap();
    private String target, term = "", miniId;
    private int scope, sort, generation;
    private boolean hideAlerts, started;

    private final androidx.activity.result.ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> reload());
    private final androidx.activity.result.ActivityResultLauncher<String[]> documents = registerForActivityResult(
            new ActivityResultContracts.OpenMultipleDocuments(), uris -> importFiles(uris, null));
    private final androidx.activity.result.ActivityResultLauncher<Uri> folder = registerForActivityResult(
            new ActivityResultContracts.OpenDocumentTree(), uri -> { if (uri != null) importFiles(Collections.emptyList(), uri); });
    private final androidx.activity.result.ActivityResultLauncher<androidx.activity.result.IntentSenderRequest> deleteExternal =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> reload());

    public static void open(AppCompatActivity host, String target, boolean scanner) {
        host.startActivity(new Intent(host, OfflineMusicActivity.class).putExtra("target", target).putExtra("scanner", scanner));
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        EdgeToEdge.enable(this);
        binding = ActivityOfflineMusicBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        app = MusicApplication.from(this);
        media = new LocalMediaObserver(this, this::reload);
        target = saved == null ? getIntent().getStringExtra("target") : saved.getString("target");
        scope = saved == null ? 0 : saved.getInt("scope");
        sort = getPreferences(MODE_PRIVATE).getInt("sort", 0);
        hideAlerts = getPreferences(MODE_PRIVATE).getBoolean("hideAlerts", false);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        menu();
        var nativeMenu = new NativeTrackMenu(this, binding.getRoot(), this::play);
        nativeMenu.setFileDetails(track -> {
            var info = fileInfo.get(track.sourceUri);
            return info == null ? getString(R.string.download_size_unknown) : getString(R.string.download_file_info,
                    info.name() == null ? track.title : info.name(), info.format(), DownloadUi.size(this, info.size()));
        });
        adapter = new TrackAdapter(this::play, (menu, track) -> {
            nativeMenu.create(menu, track);
            menu.add(R.string.download_share).setOnMenuItemClickListener(item -> {
                var info = fileInfo.get(track.sourceUri);
                DownloadUi.shareFile(this, Uri.parse(track.sourceUri), info == null ? null : info.mime());
                return true;
            });
            var record = managed.get(track.sourceUri);
            var details = fileInfo.get(track.sourceUri);
            if (record != null) menu.add(R.string.download_mp3_info).setOnMenuItemClickListener(item -> {
                DownloadUi.showMp3Info(this, track, details);
                return true;
            });
            if (details != null && DownloadSourceResolver.supportsConversion(details.name())) {
                menu.add(R.string.download_convert).setOnMenuItemClickListener(item -> {
                    var source = DownloadSourceResolver.localFile(Uri.parse(track.sourceUri), details.name());
                    app.downloads.resolve(source.key(), old -> {
                        if (isFinishing() || isDestroyed()) return;
                        if (old != null && DownloadTask.COMPLETED.equals(old.state)) open(this, old.trackKey, false);
                        else if (old != null && old.pending()) DownloadManagerActivity.open(this);
                        else if (old == null || app.downloads.canRetryWithAddress(old)) DownloadUi.confirm(this, source);
                        else Snackbar.make(binding.getRoot(), R.string.download_state_failed, Snackbar.LENGTH_SHORT).show();
                    });
                    return true;
                });
            }
            if (record != null) menu.add(R.string.download_remove).setOnMenuItemClickListener(item -> {
                remove(record);
                return true;
            });
            else if (Build.VERSION.SDK_INT >= 30
                    && android.provider.MediaStore.AUTHORITY.equals(Uri.parse(track.sourceUri).getAuthority())) {
                menu.add(R.string.download_remove_device).setOnMenuItemClickListener(item -> {
                    removeExternal(track);
                    return true;
                });
            }
        });
        adapter.setLocalDetails(track -> {
            var info = fileInfo.get(track.sourceUri);
            String duration = track.durationMs == null ? getString(R.string.unknown_duration) : Ui.time(this, track.durationMs);
            String format = info == null || info.format().isEmpty() ? getString(R.string.download_format_unknown) : info.format();
            String detail = getString(R.string.download_file_info, Ui.or(this, track.artistOrChannel, R.string.unknown_artist),
                    getString(R.string.download_file_more, format, duration), DownloadUi.size(this, info == null ? -1 : info.size()));
            return new TrackAdapter.LocalDetails(detail, managed.containsKey(track.sourceUri)
                    ? R.string.download_managed : R.string.download_from_device);
        });
        nativeMenu.follow(adapter);
        adapter.followPlayback(this, app.playback);
        binding.tracks.setLayoutManager(new LinearLayoutManager(this));
        binding.tracks.setAdapter(adapter);
        int[] labels = {R.string.personal_all, R.string.download_managed, R.string.download_from_device};
        for (int i = 0; i < labels.length; i++) {
            int value = i;
            Ui.choice(binding.filters, getString(labels[i]), scope == i, () -> { scope = value; render(); });
        }
        LibraryText.watch(binding.query, query -> { term = query; render(); });
        binding.playAll.setOnClickListener(v -> playAll(false));
        binding.shuffle.setOnClickListener(v -> playAll(true));
        binding.refresh.setOnClickListener(v -> reload());
        binding.limited.setOnClickListener(v -> permission.launch(audioPermission()));
        binding.miniTitle.setOnClickListener(v -> full());
        binding.miniToggle.setOnClickListener(v -> app.playback.toggle());
        binding.miniNext.setOnClickListener(v -> app.playback.next());
        app.playback.state().observe(this, state -> {
            var item = state.item;
            boolean local = app.playback.nativeActive() && QueueMedia.trackKey(item) != null;
            binding.mini.setVisibility(local ? View.VISIBLE : View.GONE);
            if (!local) { miniId = null; return; }
            if (!Objects.equals(miniId, item.mediaId)) {
                miniId = item.mediaId;
                binding.miniTitle.setText(Ui.or(this, item.mediaMetadata.title, R.string.track_missing_title));
                Ui.cover(binding.miniCover, item.mediaMetadata.artworkUri == null ? null
                        : item.mediaMetadata.artworkUri.toString(), QueueMedia.uri(item));
            }
            binding.miniToggle.setImageResource(state.willPlay ? R.drawable.ic_pause : R.drawable.ic_play);
            binding.miniToggle.setContentDescription(getString(state.willPlay ? R.string.pause : R.string.play));
            binding.miniNext.setEnabled(state.hasNext);
        });
        app.downloads.tasks().observe(this, list -> {
            List<String> complete = list.stream().filter(row -> DownloadTask.COMPLETED.equals(row.state))
                    .map(row -> row.localUri).collect(java.util.stream.Collectors.toList());
            if (!complete.equals(completed)) {
                completed = complete;
                main.removeCallbacks(refreshSoon);
                main.postDelayed(refreshSoon, 250);
            }
        });
        if (saved == null && getIntent().getBooleanExtra("scanner", false) && !readPermission())
            permission.launch(audioPermission());
    }

    private List<String> completed = Collections.emptyList();

    private void menu() {
        var menu = binding.toolbar.getMenu();
        menu.add(R.string.download_manager).setOnMenuItemClickListener(i -> { DownloadManagerActivity.open(this); return true; });
        menu.add(R.string.download_scan_permission).setOnMenuItemClickListener(i -> { permission.launch(audioPermission()); return true; });
        menu.add(R.string.import_audio).setOnMenuItemClickListener(i -> { documents.launch(new String[]{"audio/*"}); return true; });
        menu.add(R.string.download_import_folder).setOnMenuItemClickListener(i -> { folder.launch(null); return true; });
        menu.add(R.string.download_hide_alerts).setCheckable(true).setChecked(hideAlerts).setOnMenuItemClickListener(i -> {
            hideAlerts = !hideAlerts;
            i.setChecked(hideAlerts);
            getPreferences(MODE_PRIVATE).edit().putBoolean("hideAlerts", hideAlerts).apply();
            render();
            return true;
        });
        var submenu = menu.addSubMenu(R.string.personal_sort);
        int[] items = {R.string.personal_sort_title, R.string.personal_sort_artist, R.string.download_sort_added,
                R.string.download_sort_duration, R.string.download_sort_size};
        for (int i = 0; i < items.length; i++) {
            int order = i;
            submenu.add(1, i, 0, items[i]).setCheckable(true).setChecked(i == sort).setOnMenuItemClickListener(item -> {
                sort = order;
                item.setChecked(true);
                getPreferences(MODE_PRIVATE).edit().putInt("sort", sort).apply();
                render();
                return true;
            });
        }
        submenu.setGroupCheckable(1, true, true);
    }

    @Override protected void onStart() {
        super.onStart();
        started = true;
        app.playback.connect();
        media.start();
    }
    @Override protected void onResume() { super.onResume(); reload(); }
    @Override protected void onStop() {
        started = false;
        generation++;
        media.stop();
        main.removeCallbacks(refreshSoon);
        app.playback.disconnect();
        super.onStop();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("target", target);
        out.putInt("scope", scope);
    }

    private void reload() {
        if (!started) return;
        binding.limited.setVisibility(readPermission() ? View.GONE : View.VISIBLE);
        int request = ++generation;
        app.libraryWorker.execute(() -> {
            var result = app.repository.localTracks();
            var sources = new HashMap<String, DownloadTask>();
            for (DownloadTask row : app.sharedDatabase.downloads().completed()) {
                if (row.localUri != null) sources.put(row.localUri, row);
            }
            var metadata = new HashMap<String, LocalFileInfo>();
            for (MusicTrack track : result) metadata.put(track.sourceUri, LocalFileInfo.read(this, track.sourceUri));
            runOnUiThread(() -> {
                if (!started || isDestroyed() || generation != request) return;
                tracks = result;
                fileInfo = metadata;
                managed = sources;
                render();
                if (target != null) {
                    String wanted = target;
                    target = null;
                    for (MusicTrack track : tracks) {
                        if (wanted.equals(track.key.storageKey())) { play(track); return; }
                    }
                    Snackbar.make(binding.getRoot(), R.string.download_missing_file, Snackbar.LENGTH_LONG).show();
                }
            });
        });
    }

    private void render() {
        long bytes = 0;
        boolean hasSize = false;
        var rows = new ArrayList<MusicTrack>();
        for (MusicTrack track : tracks) {
            var info = fileInfo.get(track.sourceUri);
            if (hideAlerts && info.alert()) continue;
            boolean downloaded = managed.containsKey(track.sourceUri);
            if ((scope == 1 && !downloaded) || (scope == 2 && downloaded) || !LibraryText.matches(term, track)) continue;
            rows.add(track);
            if (info.size() >= 0) { bytes += info.size(); hasSize = true; }
        }
        Comparator<MusicTrack> order = switch (sort) {
            case 1 -> Comparator.comparing(track -> LibraryText.normalize(track.artistOrChannel));
            case 2 -> Comparator.comparingLong((MusicTrack track) -> fileInfo.get(track.sourceUri).addedAt()).reversed();
            case 3 -> Comparator.comparingLong((MusicTrack track) -> track.durationMs == null ? -1 : track.durationMs).reversed();
            case 4 -> Comparator.comparingLong((MusicTrack track) -> fileInfo.get(track.sourceUri).size()).reversed();
            default -> LibraryText.byTitle();
        };
        rows.sort(order.thenComparing(LibraryText.byTitle()).thenComparing(track -> track.sourceUri));
        adapter.submit(rows, false);
        adapter.notifyItemRangeChanged(0, rows.size());
        binding.count.setText(getResources().getQuantityString(R.plurals.offline_count, rows.size(), rows.size()));
        binding.size.setVisibility(hasSize ? View.VISIBLE : View.GONE);
        binding.size.setText(getString(R.string.download_size_total, DownloadUi.size(this, bytes)));
        binding.empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        binding.playAll.setEnabled(!rows.isEmpty());
        binding.shuffle.setEnabled(!rows.isEmpty());
    }

    private void play(MusicTrack track) {
        if (adapter.tracks().contains(track)) app.playback.play(adapter.tracks(), track);
        else app.playback.play(Collections.singletonList(track), track);
        full();
    }

    private void playAll(boolean shuffled) {
        List<MusicTrack> visible = adapter.tracks();
        if (visible.isEmpty()) return;
        int first = shuffled ? java.util.concurrent.ThreadLocalRandom.current().nextInt(visible.size()) : 0;
        app.playback.playCollection(visible, first, shuffled);
        full();
    }

    private void full() { startActivity(new Intent(this, AudioPlayerActivity.class)); }

    private void remove(DownloadTask row) {
        if (!canRemove(row.trackKey)) return;
        new MaterialAlertDialogBuilder(this).setTitle(R.string.download_remove).setMessage(R.string.download_remove_confirm)
                .setNegativeButton(R.string.cancel_action, null).setPositiveButton(R.string.download_remove, (dialog, which) -> {
                    if (!canRemove(row.trackKey)) return;
                    app.downloads.delete(row, success -> {
                        if (isDestroyed()) return;
                        if (success) reload();
                        else Snackbar.make(binding.getRoot(), R.string.download_error_storage, Snackbar.LENGTH_LONG).show();
                    });
                }).show();
    }

    private boolean canRemove(String key) {
        var queue = app.playback.queue().getValue();
        if (key != null && queue != null && queue.ordered.stream().noneMatch(item -> key.equals(QueueMedia.trackKey(item))))
            return true;
        Snackbar.make(binding.getRoot(), R.string.download_in_queue, Snackbar.LENGTH_LONG).show();
        return false;
    }

    @androidx.annotation.RequiresApi(30)
    private void removeExternal(MusicTrack track) {
        if (!canRemove(track.key.storageKey())) return;
        try {
            var request = android.provider.MediaStore.createDeleteRequest(getContentResolver(),
                    Collections.singletonList(Uri.parse(track.sourceUri)));
            deleteExternal.launch(new androidx.activity.result.IntentSenderRequest.Builder(request).build());
        } catch (IllegalArgumentException | SecurityException failure) {
            Snackbar.make(binding.getRoot(), R.string.download_error_storage, Snackbar.LENGTH_LONG).show();
        }
    }

    private void importFiles(List<Uri> files, Uri tree) {
        if (files.isEmpty() && tree == null) return;
        app.libraryWorker.execute(() -> {
            boolean success = true;
            if (tree != null) {
                try { success = app.repository.importFolder(tree) > 0; }
                catch (SecurityException | IOException failure) { success = false; }
            } else {
                for (Uri uri : files) {
                    try { app.repository.importTrack(uri); }
                    catch (SecurityException | IOException failure) { success = false; }
                }
            }
            boolean result = success;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                reload();
                Snackbar.make(binding.getRoot(), result ? R.string.library_imported : R.string.library_import_failed,
                        Snackbar.LENGTH_SHORT).show();
            });
        });
    }

    private static String audioPermission() {
        return Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private boolean readPermission() {
        return ContextCompat.checkSelfPermission(this, audioPermission()) == PackageManager.PERMISSION_GRANTED;
    }
}

