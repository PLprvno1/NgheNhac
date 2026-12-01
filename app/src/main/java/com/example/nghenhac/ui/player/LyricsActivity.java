package com.example.nghenhac.ui.player;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSmoothScroller;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.lyrics.LyricsDocument;
import com.example.nghenhac.data.lyrics.LyricsDocument.Format;
import com.example.nghenhac.data.lyrics.LyricsRepository;
import com.example.nghenhac.databinding.ActivityLyricsBinding;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Objects;

public final class LyricsActivity extends AppCompatActivity {
    private ActivityLyricsBinding binding;
    private NativePlayback playback;
    private PlaybackState current;
    private LyricsRepository repository;
    private LyricsAdapter adapter;
    private LinearLayoutManager layout;
    private PlayerBackground background;
    private AdvancedPlaybackView advanced;
    private LyricsDocument document;
    private String trackKey, pickerTrack;
    private Format pickerFormat;
    private long request;
    private boolean initialized, loading, failed, started;
    private boolean following = true;
    private final Runnable update = this::refreshPosition;
    private final androidx.activity.result.ActivityResultLauncher<String[]> picker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                String key = pickerTrack;
                Format format = pickerFormat;
                pickerTrack = null;
                pickerFormat = null;
                if (uri != null && key != null && format != null) {
                    mutate(key, () -> repository.importFile(key, uri, format));
                }
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityLyricsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        if (state != null) {
            pickerTrack = state.getString("pickerTrack");
            String format = state.getString("pickerFormat");
            if (format != null) pickerFormat = Format.valueOf(format);
        }
        repository = new LyricsRepository(this);
        playback = MusicApplication.from(this).playback;
        advanced = new AdvancedPlaybackView(this, playback, binding.advancedControls);
        background = new PlayerBackground(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_nav_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        adapter = new LyricsAdapter(this::seekLine);
        layout = new LinearLayoutManager(this);
        binding.lyricsLines.setLayoutManager(layout);
        binding.lyricsLines.setAdapter(adapter);
        binding.lyricsLines.setItemAnimator(null);
        binding.lyricsLines.addOnLayoutChangeListener((view, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (b - t == oldB - oldT) return;
            updateListPadding();
        });
        binding.lyricsLines.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrollStateChanged(RecyclerView list, int state) {
                if (state == RecyclerView.SCROLL_STATE_DRAGGING && document != null && document.synced()) {
                    following = false;
                    binding.lyricsFollow.setVisibility(View.VISIBLE);
                }
            }
        });
        binding.lyricsFollow.setOnClickListener(v -> {
            following = true;
            binding.lyricsFollow.setVisibility(View.GONE);
            scrollToActive();
        });
        binding.lyricsAdd.setOnClickListener(v -> chooseImport());
        binding.lyricsToggle.setOnClickListener(v -> playback.toggle());
        binding.lyricsPrevious.setOnClickListener(v -> playback.previous());
        binding.lyricsNext.setOnClickListener(v -> playback.next());
        renderDocument();
        playback.state().observe(this, this::renderPlayback);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("pickerTrack", pickerTrack);
        out.putString("pickerFormat", pickerFormat == null ? null : pickerFormat.name());
        super.onSaveInstanceState(out);
    }

    @Override protected void onStart() {
        super.onStart();
        started = true;
        playback.connect();
        refreshPosition();
    }

    @Override protected void onStop() {
        started = false;
        binding.lyricsLines.removeCallbacks(update);
        binding.lyricsLines.stopScroll();
        background.stop();
        playback.disconnect();
        super.onStop();
    }

    private void renderPlayback(PlaybackState state) {
        current = state;
        advanced.render(state);
        String key = QueueMedia.trackKey(state.item);
        var metadata = state.item == null ? null : state.item.mediaMetadata;
        binding.lyricsTrack.setText(Ui.or(this, metadata == null ? null : metadata.title, R.string.audio_empty));
        binding.lyricsArtist.setText(metadata == null ? "" : Ui.or(this, metadata.artist, R.string.unknown_artist));
        background.render(binding.lyricsArt, metadata == null || metadata.artworkUri == null
                ? null : metadata.artworkUri.toString(), QueueMedia.uri(state.item));
        binding.lyricsToggle.setEnabled(state.item != null);
        binding.lyricsToggle.setImageResource(state.willPlay ? R.drawable.ic_pause : R.drawable.ic_play);
        binding.lyricsToggle.setContentDescription(getString(state.willPlay ? R.string.pause : R.string.play));
        binding.lyricsPrevious.setEnabled(state.hasPrevious);
        binding.lyricsNext.setEnabled(state.hasNext);
        adapter.setSeekable(binding.lyricsLines, state.canSeek && state.durationMs > 0);
        if (!initialized || !Objects.equals(key, trackKey)) {
            initialized = true;
            trackKey = key;
            document = null;
            failed = false;
            following = true;
            loading = key != null;
            long id = ++request;
            renderDocument();
            if (key != null) repository.execute(() -> repository.load(key),
                    (value, error) -> complete(id, value, error, false));
        }
        refreshPosition();
    }

    private void complete(long id, LyricsDocument value, boolean error, boolean preserveOnError) {
        if (request != id || isDestroyed()) return;
        loading = false;
        failed = error;
        if (!error || !preserveOnError) document = value;
        else Toast.makeText(this, R.string.lyrics_error, Toast.LENGTH_LONG).show();
        renderDocument();
        refreshPosition();
    }

    private void mutate(String key, LyricsRepository.Operation operation) {
        if (!Objects.equals(key, trackKey) || !initialized) {
            repository.execute(operation, (value, error) -> {
                if (isDestroyed()) return;
                if (error) Toast.makeText(this, R.string.lyrics_error, Toast.LENGTH_LONG).show();
                else if (key.equals(trackKey)) {
                    long id = ++request;
                    repository.execute(() -> repository.load(key), (loaded, loadError) ->
                            complete(id, loaded, loadError, true));
                }
            });
            return;
        }
        loading = true;
        long id = ++request;
        renderDocument();
        repository.execute(operation, (value, error) -> complete(id, value, error, true));
    }

    private void renderDocument() {
        adapter.submit(document);
        boolean hasLyrics = document != null;
        binding.lyricsLines.setVisibility(hasLyrics ? View.VISIBLE : View.GONE);
        binding.lyricsState.setVisibility(hasLyrics ? View.GONE : View.VISIBLE);
        binding.lyricsMode.setVisibility(hasLyrics ? View.VISIBLE : View.GONE);
        binding.lyricsFollow.setVisibility(hasLyrics && document.synced() && !following ? View.VISIBLE : View.GONE);
        binding.lyricsAdd.setVisibility(trackKey != null && !loading ? View.VISIBLE : View.GONE);
        binding.lyricsHint.setVisibility(trackKey != null && !loading && !failed ? View.VISIBLE : View.GONE);
        binding.lyricsStatus.setText(loading ? R.string.lyrics_loading : failed ? R.string.lyrics_error
                : trackKey == null ? R.string.lyrics_no_track : R.string.lyrics_missing);
        if (hasLyrics) {
            String mode = getString(document.synced() ? R.string.lyrics_sync_label : R.string.lyrics_plain_label);
            if (document.synced() && document.userOffsetMs != 0) {
                mode += " · " + getString(R.string.lyrics_offset_summary, document.userOffsetMs / 1000f);
            }
            binding.lyricsMode.setText(mode);
            if (!document.synced()) following = true;
        }
        updateListPadding();
        var menu = binding.toolbar.getMenu();
        menu.clear();
        if (trackKey == null || loading) return;
        menu.add(hasLyrics ? R.string.lyrics_replace : R.string.lyrics_import)
                .setOnMenuItemClickListener(item -> { chooseImport(); return true; });
        if (hasLyrics && document.synced()) menu.add(R.string.lyrics_sync)
                .setOnMenuItemClickListener(item -> { chooseOffset(); return true; });
        if (hasLyrics || failed) menu.add(R.string.lyrics_remove)
                .setOnMenuItemClickListener(item -> { confirmDelete(); return true; });
    }

    private void updateListPadding() {
        var list = binding.lyricsLines;
        int bottom = document != null && document.synced() ? list.getHeight() / 2
                : getResources().getDimensionPixelSize(R.dimen.space_24);
        if (bottom != list.getPaddingBottom()) {
            list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(), bottom);
        }
    }

    private void refreshPosition() {
        binding.lyricsLines.removeCallbacks(update);
        if (!started || current == null || current.item == null) return;
        long position = playback.positionInItem(current.item.mediaId);
        if (position < 0) position = current.positionMs;
        String time = getString(R.string.audio_time, Ui.time(this, position), Ui.time(this, current.durationMs));
        if (!TextUtils.equals(binding.lyricsTime.getText(), time)) binding.lyricsTime.setText(time);
        int next = document == null ? -1 : document.activeLine(position);
        if (next != adapter.active()) {
            adapter.setActive(binding.lyricsLines, next);
            if (following) scrollToActive();
        }
        if (current.playing && document != null && document.synced()) binding.lyricsLines.postDelayed(update, 125);
    }

    private void scrollToActive() {
        int active = adapter.active();
        if (active < 0) return;
        var list = binding.lyricsLines;
        list.stopScroll();
        int first = layout.findFirstVisibleItemPosition();
        int last = layout.findLastVisibleItemPosition();
        boolean distant = first != RecyclerView.NO_POSITION && (active < first - 2 || active > last + 2);
        if (!Ui.motionsEnabled() || distant) {
            layout.scrollToPositionWithOffset(active, list.getHeight() / 3);
            return;
        }
        LinearSmoothScroller scroll = new LinearSmoothScroller(this) {
            @Override public int calculateDtToFit(int start, int end, int boxStart, int boxEnd, int snapPreference) {
                return list.getHeight() / 2 - (start + end) / 2;
            }

            @Override protected int calculateTimeForScrolling(int distance) {
                return Math.min(220, super.calculateTimeForScrolling(distance));
            }
        };
        scroll.setTargetPosition(active);
        layout.startSmoothScroll(scroll);
    }

    private void seekLine(int position) {
        if (document == null || !document.synced() || current == null || current.item == null
                || !Objects.equals(trackKey, QueueMedia.trackKey(current.item))) return;
        if (!playback.seekInItem(current.item.mediaId, document.playbackTime(position))) {
            Toast.makeText(this, R.string.lyrics_unseekable, Toast.LENGTH_SHORT).show();
            return;
        }
        following = true;
        binding.lyricsFollow.setVisibility(View.GONE);
        refreshPosition();
        scrollToActive();
    }

    private void chooseImport() {
        String key = trackKey;
        if (key == null || loading) return;
        new MaterialAlertDialogBuilder(this).setTitle(document == null ? R.string.lyrics_import : R.string.lyrics_replace)
                .setItems(new String[]{getString(R.string.lyrics_lrc), getString(R.string.lyrics_txt),
                        getString(R.string.lyrics_paste)}, (dialog, which) -> {
                    if (which == 2) {
                        paste(key);
                    } else {
                        pickerTrack = key;
                        pickerFormat = which == 0 ? Format.LRC : Format.TXT;
                        picker.launch(new String[]{"*/*"});
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void paste(String key) {
        EditText input = new EditText(this);
        input.setHint(R.string.lyrics_paste_hint);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(
                com.example.nghenhac.data.lyrics.LyricsParser.MAX_BYTES)});
        input.setMinLines(4);
        input.setMaxLines(8);
        new MaterialAlertDialogBuilder(this).setTitle(R.string.lyrics_paste).setView(input)
                .setPositiveButton(R.string.lyrics_save, (dialog, which) -> {
                    String content = input.getText().toString();
                    mutate(key, () -> repository.save(key, content, Format.TXT, LyricsDocument.Source.PASTE));
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void chooseOffset() {
        String key = trackKey;
        if (key == null || document == null) return;
        new MaterialAlertDialogBuilder(this).setTitle(R.string.lyrics_sync)
                .setMessage(getString(R.string.lyrics_offset_dialog, document.userOffsetMs / 1000f, document.fileOffsetMs))
                .setNegativeButton(R.string.lyrics_earlier, (dialog, which) ->
                        mutate(key, () -> repository.adjust(key, -500)))
                .setPositiveButton(R.string.lyrics_later, (dialog, which) ->
                        mutate(key, () -> repository.adjust(key, 500)))
                .setNeutralButton(R.string.lyrics_reset, (dialog, which) ->
                        mutate(key, () -> repository.adjust(key, null))).show();
    }

    private void confirmDelete() {
        String key = trackKey;
        if (key == null) return;
        new MaterialAlertDialogBuilder(this).setTitle(R.string.lyrics_remove).setMessage(R.string.lyrics_remove_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) ->
                        mutate(key, () -> repository.delete(key))).show();
    }
}
