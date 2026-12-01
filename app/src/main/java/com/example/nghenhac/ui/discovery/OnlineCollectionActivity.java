package com.example.nghenhac.ui.discovery;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.R;
import com.example.nghenhac.data.youtube.YouTubeCollection;
import com.example.nghenhac.data.youtube.YouTubeOptions;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.databinding.ActivityOnlineCollectionBinding;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;

public final class OnlineCollectionActivity extends AppCompatActivity {
    private ActivityOnlineCollectionBinding binding;
    private YouTubeCollection summary;
    private YouTubeCollection shown;
    private TrackAdapter tracks;

    public static void open(AppCompatActivity activity, YouTubeCollection selection) {
        activity.startActivity(new Intent(activity, OnlineCollectionActivity.class)
                .putExtra("kind", selection.kind().name()).putExtra("id", selection.id())
                .putExtra("title", selection.title()).putExtra("channel", selection.channel())
                .putExtra("artwork", selection.artwork()));
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        String id = getIntent().getStringExtra("id");
        String kind = getIntent().getStringExtra("kind");
        boolean channel = YouTubeOptions.Kind.CHANNEL.name().equals(kind);
        if (id == null || !id.matches("[A-Za-z0-9_-]{1,100}")
                || (!channel && !YouTubeOptions.Kind.PLAYLIST.name().equals(kind)) || !YouTubePrivacy.accepted(this)) {
            finish();
            return;
        }
        summary = new YouTubeCollection(channel ? YouTubeOptions.Kind.CHANNEL : YouTubeOptions.Kind.PLAYLIST,
                id, getIntent().getStringExtra("title"), getIntent().getStringExtra("channel"),
                getIntent().getStringExtra("artwork"), "", null, null);
        EdgeToEdge.enable(this);
        binding = ActivityOnlineCollectionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.collectionToolbar.setTitle(channel ? R.string.online_channel : R.string.online_playlist);
        binding.collectionToolbar.setNavigationOnClickListener(v -> finish());
        binding.collectionSection.setText(channel ? R.string.online_uploads : R.string.online_playlist_videos);
        binding.collectionBrand.getRoot().setContentDescription(getString(R.string.youtube_label));
        binding.collectionBrand.getRoot().setVisibility(View.VISIBLE);
        binding.collectionBrand.getRoot().setOnClickListener(v -> binding.collectionVideos.scrollToPosition(0));
        if (com.example.nghenhac.BuildConfig.DEBUG) {
            binding.collectionToolbar.getMenu().add(R.string.online_open_external).setOnMenuItemClickListener(item -> {
                Ui.openExternal(this, Uri.parse(summary.url()));
                return true;
            });
        }
        binding.collectionDescription.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(shown.title()).setMessage(shown.description())
                .setPositiveButton(android.R.string.ok, null).show());

        tracks = new TrackAdapter(track -> Ui.openOnlineTrack(this, track, tracks.tracks()), null);
        binding.collectionVideos.setLayoutManager(new LinearLayoutManager(this));
        binding.collectionVideos.setAdapter(tracks);
        var model = new ViewModelProvider(this).get(OnlineCollectionViewModel.class);
        binding.collectionMore.setOnClickListener(v -> model.loadMore());
        binding.collectionRetry.setOnClickListener(v -> model.retry());
        model.state().observe(this, this::render);
        model.start(summary);
    }

    private void render(OnlineCollectionViewModel.State state) {
        YouTubeCollection header = state.details == null ? summary : state.details;
        if (shown != header) {
            shown = header;
            binding.collectionTitle.setText(header.title());
            String subtitle = header.channel() != null && !header.channel().equals(header.title())
                    ? header.channel() : "";
            if (header.videoCount() != null) {
                String count = getResources().getQuantityString(R.plurals.online_video_count,
                        header.videoCount(), header.videoCount());
                subtitle = subtitle.isEmpty() ? count : subtitle + "\n" + count;
            }
            binding.collectionSubtitle.setText(subtitle);
            binding.collectionSubtitle.setVisibility(subtitle.isEmpty() ? View.GONE : View.VISIBLE);
            Ui.cover(binding.collectionArtwork, header.artwork(), null);
            binding.collectionDescription.setVisibility(header.description().isEmpty() ? View.GONE : View.VISIBLE);
        }
        tracks.submit(state.videos, false);
        binding.collectionProgress.setVisibility(state.loading ? View.VISIBLE : View.GONE);
        binding.collectionMore.setVisibility(!state.loading && state.failure == null && state.nextToken != null
                ? View.VISIBLE : View.GONE);
        binding.collectionRetry.setVisibility(state.failure != null && state.failure.retry() ? View.VISIBLE : View.GONE);
        int showStatus = state.failure != null || state.loading || state.videos.isEmpty() ? View.VISIBLE : View.GONE;
        binding.collectionStatus.setVisibility(showStatus);
        if (state.failure != null) binding.collectionStatus.setText(state.failure.message());
        else binding.collectionStatus.setText(state.loading ? R.string.online_loading : R.string.online_no_videos);
    }
}
