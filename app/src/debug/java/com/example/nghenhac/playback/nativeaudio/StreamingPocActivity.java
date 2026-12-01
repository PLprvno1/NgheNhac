package com.example.nghenhac.playback.nativeaudio;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivityStreamingPocBinding;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.player.AudioPlayerActivity;
import com.google.android.material.button.MaterialButton;

import org.json.JSONException;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class StreamingPocActivity extends AppCompatActivity {
    private final ExecutorService searchWorker = Executors.newSingleThreadExecutor();
    private final WikimediaAudioProvider provider = new WikimediaAudioProvider();
    private final FixtureAudioResolver audioResolver = new FixtureAudioResolver();
    private ActivityStreamingPocBinding binding;
    private NativePlayback playback;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityStreamingPocBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        playback = MusicApplication.from(this).playback;
        binding.streamPocDirect.setOnClickListener(v -> play(provider.directFixtures(), 0));
        binding.streamPocLoopback.setOnClickListener(v -> {
            String artist = getString(R.string.stream_poc_synthetic);
            play(Arrays.asList(
                    QueueMedia.streamingFixture(QueueMedia.SHORT_TONE,
                            getString(R.string.stream_poc_short_tone), artist),
                    QueueMedia.streamingFixture(QueueMedia.LONG_TONE,
                            getString(R.string.stream_poc_long_tone), artist)), 0);
        });
        binding.streamPocSearch.setOnClickListener(v -> search());
        binding.streamPocResolver.setOnClickListener(v -> {
            String artist = getString(R.string.stream_poc_synthetic);
            AudioStreamDescriptor aac = audioResolver.resolve(FixtureAudioResolver.AAC);
            AudioStreamDescriptor opus = audioResolver.resolve(FixtureAudioResolver.OPUS);
            if (aac == null || opus == null) {
                binding.streamPocStatus.setText(R.string.stream_poc_not_found);
                return;
            }
            Log.i("AudioResolverPoc", aac.toString());
            Log.i("AudioResolverPoc", opus.toString());
            play(Arrays.asList(
                    fixtureItem(aac, R.string.stream_poc_aac, artist),
                    fixtureItem(opus, R.string.stream_poc_opus, artist)), 0);
        });
        binding.streamPocHome.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
        });
    }

    @Override protected void onStart() {
        super.onStart();
        playback.connect();
    }

    @Override protected void onStop() {
        playback.disconnect();
        super.onStop();
    }

    @Override protected void onDestroy() {
        searchWorker.shutdownNow();
        super.onDestroy();
    }

    private void search() {
        String query = binding.streamPocQuery.getText().toString().trim();
        if (query.isEmpty()) {
            binding.streamPocQuery.setError(getString(R.string.stream_poc_keyword));
            return;
        }
        binding.streamPocSearch.setEnabled(false);
        binding.streamPocResults.removeAllViews();
        binding.streamPocStatus.setText(R.string.stream_poc_searching);
        searchWorker.execute(() -> {
            try {
                List<MediaItem> matches = provider.search(query);
                Log.i("StreamingPoc", "Commons approved search results=" + matches.size());
                runOnUiThread(() -> showResults(matches));
            } catch (IOException | JSONException failure) {
                runOnUiThread(() -> showResults(null));
            }
        });
    }

    private void showResults(List<MediaItem> matches) {
        if (isDestroyed() || isFinishing()) return;
        binding.streamPocSearch.setEnabled(true);
        if (matches == null || matches.isEmpty()) {
            binding.streamPocStatus.setText(matches == null ? R.string.stream_poc_search_failed
                    : R.string.stream_poc_not_found);
            return;
        }
        binding.streamPocStatus.setText(R.string.stream_poc_choose);
        for (int index = 0; index < matches.size(); index++) {
            int selected = index;
            var metadata = matches.get(index).mediaMetadata;
            var row = new MaterialButton(this);
            row.setText(getString(R.string.stream_poc_track, metadata.title, metadata.artist));
            row.setOnClickListener(v -> play(matches, selected));
            binding.streamPocResults.addView(row);
        }
    }

    private void play(List<MediaItem> items, int index) {
        if (playback.playItems(items, index)) {
            startActivity(new Intent(this, AudioPlayerActivity.class));
        } else {
            binding.streamPocStatus.setText(R.string.queue_connection_error);
        }
    }

    private MediaItem fixtureItem(AudioStreamDescriptor stream, int title, String artist) {
        return QueueMedia.streamingFixture(stream.playbackUri(), getString(title), artist,
                stream.mimeType(), stream.durationMs());
    }
}
