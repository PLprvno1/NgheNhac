package com.example.nghenhac.ui.home;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.databinding.FragmentHomeBinding;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.discovery.OnlineCards;
import com.example.nghenhac.ui.discovery.Topics;
import com.example.nghenhac.ui.library.LibraryViewModel;
import com.example.nghenhac.ui.player.NativeTrackMenu;

import java.util.stream.Collectors;

public final class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private TrackAdapter recent;
    private OnlineCards<MusicTrack> featured;
    private HomeViewModel model;

    public HomeFragment() { super(R.layout.fragment_home); }

    @Override public void onViewCreated(@NonNull View view, Bundle saved) {
        binding = FragmentHomeBinding.bind(view);
        MainActivity activity = (MainActivity) requireActivity();
        var playback = MusicApplication.from(activity).playback;
        model = new ViewModelProvider(activity).get(HomeViewModel.class);

        binding.browse.setOnClickListener(v -> binding.homeScroll.smoothScrollTo(0, binding.topicSections.getTop()));
        binding.quickSearch.setOnClickListener(v -> activity.navigateTo(R.id.nav_search));
        binding.openLibrary.setOnClickListener(v -> activity.navigateTo(R.id.nav_library));
        binding.openFavorites.setOnClickListener(v -> activity.navigateTo(R.id.nav_favorites));
        binding.homeImport.setOnClickListener(v -> activity.importAudio());
        Topics.show(binding.marketTopics, new Topics[]{Topics.VPOP, Topics.USUK, Topics.KPOP}, activity::discover);
        Topics.show(binding.genreTopics, new Topics[]{Topics.EDM, Topics.REMIX, Topics.LOFI, Topics.ACOUSTIC}, activity::discover);
        Topics.show(binding.moodTopics, new Topics[]{Topics.CHILL, Topics.STUDY, Topics.RELAX, Topics.WORKOUT, Topics.SAD},
                activity::discover);

        featured = new OnlineCards<>(true, track -> Ui.openOnlineTrack(activity, track, model.state().getValue().videos));
        binding.featuredVideos.setLayoutManager(new LinearLayoutManager(activity, LinearLayoutManager.HORIZONTAL, false));
        binding.featuredVideos.setAdapter(featured);
        Ui.linkYouTubeBrand(activity, binding.featuredBrand.getRoot());
        binding.featuredAction.setOnClickListener(v -> YouTubePrivacy.requireConsent(activity, () -> model.load(true)));
        model.state().observe(getViewLifecycleOwner(), this::renderFeatured);

        recent = new TrackAdapter(track -> playback.play(recent.tracks(), track),
                new NativeTrackMenu(this, track -> playback.play(recent.tracks(), track)));
        binding.tracks.setLayoutManager(new LinearLayoutManager(activity));
        binding.tracks.setAdapter(recent);
        recent.followPlayback(getViewLifecycleOwner(), playback);
        new ViewModelProvider(activity).get(LibraryViewModel.class).recent()
                .observe(getViewLifecycleOwner(), rows -> {
                    binding.empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                    recent.submit(rows.subList(0, Math.min(4, rows.size())), false);
                });
    }

    @Override public void onResume() {
        super.onResume();
        if (YouTubePrivacy.accepted(requireContext())) model.load(false);
        else model.clear();
    }

    private void renderFeatured(HomeViewModel.State state) {
        boolean hasVideos = !state.videos.isEmpty();
        binding.featuredVideos.setVisibility(hasVideos ? View.VISIBLE : View.GONE);
        binding.featuredBrand.getRoot().setVisibility(hasVideos ? View.VISIBLE : View.GONE);
        binding.featuredProgress.setVisibility(state.loading ? View.VISIBLE : View.GONE);
        binding.featuredStatus.setVisibility(hasVideos ? View.GONE : View.VISIBLE);
        boolean needsConsent = !state.requested && !YouTubePrivacy.accepted(requireContext())
                && !BuildConfig.YOUTUBE_API_KEY.isEmpty();
        boolean retry = state.failure != null && state.failure.retry();
        binding.featuredAction.setVisibility(needsConsent || retry ? View.VISIBLE : View.GONE);
        binding.featuredAction.setText(needsConsent ? R.string.home_featured_enable : R.string.retry);
        if (state.failure != null) binding.featuredStatus.setText(state.failure.message());
        else if (state.loading || (!state.requested && !needsConsent)) {
            binding.featuredStatus.setText(BuildConfig.YOUTUBE_API_KEY.isEmpty() ? R.string.missing_key
                    : R.string.online_loading);
        } else if (needsConsent) binding.featuredStatus.setText(R.string.home_featured_consent);
        else binding.featuredStatus.setText(R.string.home_featured_empty);

        featured.submitList(state.videos.stream().map(track -> new OnlineCards.Card<>(track.key.id,
                Ui.or(requireContext(), track.title, R.string.track_missing_title),
                getString(R.string.online_featured_caption,
                        Ui.or(requireContext(), track.artistOrChannel, R.string.unknown_channel),
                        track.durationMs == null ? getString(R.string.unknown_duration) : Ui.time(requireContext(), track.durationMs),
                        getString(availability(track))), track.artwork, track)).collect(Collectors.toList()));
    }

    private static int availability(MusicTrack track) {
        switch (track.availability) {
            case AVAILABLE: return R.string.online_can_embed;
            case REGION_BLOCKED: return R.string.youtube_region_block;
            case EMBED_DISABLED: return R.string.youtube_embed_disabled;
            default: return R.string.online_check_embed;
        }
    }

    @Override public void onDestroyView() {
        binding.tracks.setAdapter(null);
        binding.featuredVideos.setAdapter(null);
        binding = null;
        recent = null;
        featured = null;
        super.onDestroyView();
    }
}
