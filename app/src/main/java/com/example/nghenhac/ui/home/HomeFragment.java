package com.example.nghenhac.ui.home;

import android.os.Bundle;
import android.content.Intent;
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
import com.example.nghenhac.playback.soundcloud.SoundCloudDiscoveryActivity;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.discovery.OnlineCards;
import com.example.nghenhac.ui.discovery.Topics;
import com.example.nghenhac.ui.library.LibraryViewModel;
import com.example.nghenhac.ui.library.ListeningHistoryActivity;
import com.example.nghenhac.ui.library.PersonalRows;
import com.example.nghenhac.ui.library.PersonalViewModel;
import com.example.nghenhac.ui.library.PlaylistDialogs;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.playback.nativeaudio.PlaybackState;
import com.example.nghenhac.ui.player.NativeTrackMenu;

import java.util.stream.Collectors;

public final class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private TrackAdapter recent;
    private TrackAdapter discovery;
    private DiscoveryViewModel discoveryModel;
    private OnlineCards<MusicTrack> featured;
    private HomeViewModel model;
    private com.example.nghenhac.ui.personal.PersonalizationModel recommendations;
    private boolean offline;
    private String spotlightId;
    private String continueId;
    private boolean continueReadable;

    public HomeFragment() { super(R.layout.fragment_home); }

    @Override public void onViewCreated(@NonNull View view, Bundle saved) {
        binding = FragmentHomeBinding.bind(view);
        MainActivity activity = (MainActivity) requireActivity();
        var app = MusicApplication.from(activity);
        var playback = app.playback;
        model = new ViewModelProvider(activity).get(HomeViewModel.class);
        recommendations=new ViewModelProvider(activity).get(com.example.nghenhac.ui.personal.PersonalizationModel.class);
        offline=recommendations.prefs().getBoolean("home_offline",false);
        binding.homeFilter.check(offline?R.id.filter_offline:R.id.filter_all);
        binding.homeFilter.setOnCheckedStateChangeListener((group,ids)->{
            offline=ids.contains(R.id.filter_offline);
            recommendations.prefs().edit().putBoolean("home_offline",offline).apply();
            if(offline)model.clear();else{if(YouTubePrivacy.accepted(activity))model.load(false);discoveryModel.start();}
            renderOffline();
        });
        binding.moodChill.setOnClickListener(v -> MoodActivity.open(activity, MusicMood.CHILL));
        binding.moodViet.setOnClickListener(v -> MoodActivity.open(activity, MusicMood.VIET));
        binding.moodEdm.setOnClickListener(v -> MoodActivity.open(activity, MusicMood.EDM));
        binding.moodStudy.setOnClickListener(v -> MoodActivity.open(activity, MusicMood.STUDY));
        binding.moodMelancholy.setOnClickListener(v -> MoodActivity.open(activity, MusicMood.MELANCHOLY));
        binding.moodEnergy.setOnClickListener(v -> MoodActivity.open(activity, MusicMood.ENERGY));
        binding.dailyMix.setOnClickListener(v->com.example.nghenhac.ui.personal.PersonalizationActivity.open(activity,0));
        binding.quickFavorites.setOnClickListener(v->activity.navigateTo(R.id.nav_favorites));
        binding.quickDownloads.setOnClickListener(v->com.example.nghenhac.ui.download.OfflineMusicActivity.open(activity,null,false));
        binding.quickRecent.setOnClickListener(v->ListeningHistoryActivity.open(activity));
        binding.smartPlaylists.setOnClickListener(v->com.example.nghenhac.ui.personal.PersonalizationActivity.choose(activity));
        binding.homeScan.setOnClickListener(v->com.example.nghenhac.ui.download.OfflineMusicActivity.open(activity,null,true));
        binding.homeWrapped.setOnClickListener(v->com.example.nghenhac.ui.personal.WrappedActivity.open(activity));
        recommendations.data.observe(getViewLifecycleOwner(),data->{
            binding.personalPanel.setVisibility(data.enabled()?View.VISIBLE:View.GONE);
            binding.dailyMix.setVisibility(data.enabled()?View.VISIBLE:View.GONE);
            binding.homeScan.setVisibility(data.library().isEmpty()?View.VISIBLE:View.GONE);
            binding.personalHint.setText(data.library().isEmpty()?getString(R.string.polish_home_import)
                :data.history().isEmpty()?getString(R.string.polish_cold_start)
                :getResources().getQuantityString(R.plurals.polish_daily_count,data.mixes().get(
                    com.example.nghenhac.ui.personal.RecommendationEngine.Mix.DAILY).size(),
                    data.mixes().get(com.example.nghenhac.ui.personal.RecommendationEngine.Mix.DAILY).size()));
        });


        binding.browse.setOnClickListener(v -> {
            var state = model.state().getValue();
            if (state != null && !state.videos.isEmpty() && state.videos.get(0).capabilities.embeddedVideo) {
                Ui.openOnlineTrack(activity, state.videos.get(0), state.videos);
            } else {
                binding.homeScroll.smoothScrollTo(0, binding.topicSections.getTop());
            }
        });
        binding.quickSearch.setOnClickListener(v -> activity.navigateTo(R.id.nav_search));
        binding.openSoundcloud.setOnClickListener(v ->
                startActivity(new Intent(activity, SoundCloudDiscoveryActivity.class)));
        binding.recentAll.setOnClickListener(v -> ListeningHistoryActivity.open(activity));
        Topics.show(binding.marketTopics, new Topics[]{Topics.VPOP, Topics.USUK, Topics.KPOP}, activity::discover);
        Topics.show(binding.genreTopics, new Topics[]{Topics.EDM, Topics.REMIX, Topics.LOFI, Topics.ACOUSTIC}, activity::discover);
        Topics.show(binding.moodTopics, new Topics[]{Topics.CHILL, Topics.STUDY, Topics.RELAX, Topics.WORKOUT, Topics.SAD},
                activity::discover);

        featured = new OnlineCards<>(true, track -> Ui.openOnlineTrack(activity, track, model.state().getValue().videos));
        binding.featuredVideos.setLayoutManager(new LinearLayoutManager(activity, LinearLayoutManager.HORIZONTAL, false));
        binding.featuredVideos.setAdapter(featured);
        binding.featuredBrand.getRoot().setOnClickListener(v -> activity.navigateTo(R.id.nav_search));
        binding.featuredAction.setOnClickListener(v -> YouTubePrivacy.requireConsent(activity, () -> model.load(true)));
        model.state().observe(getViewLifecycleOwner(), this::renderFeatured);

        var contextMenu = new NativeTrackMenu(this, track -> playback.play(recent.tracks(), track));
        // TASK15 FINAL: recent rows can be SoundCloud; MixedQueue keeps local-first and profile limits.
        recent = new TrackAdapter(track -> new ViewModelProvider(activity).get(PersonalViewModel.class)
                .playMixed(activity, recent.tracks(), recent.tracks().indexOf(track), false), contextMenu);
        contextMenu.follow(recent);
        binding.tracks.setLayoutManager(Ui.staticRows(activity));
        binding.tracks.setAdapter(recent);
        recent.followPlayback(getViewLifecycleOwner(), playback);
        new ViewModelProvider(activity).get(LibraryViewModel.class).recent()
                .observe(getViewLifecycleOwner(), rows -> {
                    binding.empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                    recent.submit(rows.subList(0, Math.min(4, rows.size())), false);
                });
        var personal = new ViewModelProvider(activity).get(PersonalViewModel.class);
        var collections = new PersonalRows(row -> PlaylistDialogs.open(activity, row.playlistId()), null);
        binding.homePlaylists.setLayoutManager(Ui.staticRows(activity));
        binding.homePlaylists.setAdapter(collections);
        app.personal.playlists().observe(getViewLifecycleOwner(), rows -> {
            binding.homePlaylistsPanel.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
            var items = new java.util.ArrayList<PersonalRows.Row>();
            for (int i = 0; i < Math.min(rows.size(), 3); i++) {
                var entry = rows.get(i);
                items.add(new PersonalRows.Row("p:" + entry.playlist.id, entry.playlist.name,
                        getResources().getQuantityString(R.plurals.track_count, entry.trackCount, entry.trackCount))
                        .playlist(entry.playlist));
            }
            collections.submit(items, false);
        });
        // TASK 21A: "Khám phá hôm nay". A tap queues the whole list from the tapped row (MixedQueue: local-first,
        // native SoundCloud when available, Standard keeps its Widget limits); the queue ends with the list.
        discoveryModel = new ViewModelProvider(activity).get(DiscoveryViewModel.class);
        var discoveryMenu = new NativeTrackMenu(this, track -> personal.playMixed(activity, discovery.tracks(),
                discovery.tracks().indexOf(track), false));
        discovery = new TrackAdapter(track -> personal.playMixed(activity, discovery.tracks(),
                discovery.tracks().indexOf(track), false), discoveryMenu);
        discoveryMenu.follow(discovery);
        binding.discoveryTracks.setLayoutManager(Ui.staticRows(activity));
        binding.discoveryTracks.setAdapter(discovery);
        discovery.followPlayback(getViewLifecycleOwner(), playback);
        binding.discoveryPlayAll.setOnClickListener(v -> personal.playMixed(activity, discovery.tracks(), -1, false));
        binding.discoveryShuffle.setOnClickListener(v -> personal.playMixed(activity, discovery.tracks(), -1, true));
        binding.discoveryRefresh.setOnClickListener(v -> discoveryModel.refresh());
        discoveryModel.state().observe(getViewLifecycleOwner(), this::renderDiscovery);
        binding.continuePlay.setOnClickListener(v -> playback.resumeItem(continueId));
        playback.state().observe(getViewLifecycleOwner(), state -> {
            var item = state.item;
            String uri = QueueMedia.uri(item);
            String id = QueueMedia.trackKey(item) == null ? null : item.mediaId;
            if (!java.util.Objects.equals(continueId, id)) {
                continueId = id;
                continueReadable = false;
                if (id != null) {
                    var meta = item.mediaMetadata;
                    binding.continueTitle.setText(Ui.or(activity, meta.title, R.string.track_missing_title));
                    binding.continueArtist.setText(Ui.or(activity, meta.artist, R.string.unknown_artist));
                    Ui.cover(binding.continueArtwork, meta.artworkUri == null ? null : meta.artworkUri.toString(), uri);
                    var local = com.example.nghenhac.data.local.LocalMusicProvider.track(android.net.Uri.parse(uri),
                            meta.title == null ? null : meta.title.toString(), null, null, null);
                    personal.run(() -> app.repository.isReadable(local), readable -> {
                        if (binding == null || !id.equals(continueId)) return;
                        continueReadable = Boolean.TRUE.equals(readable);
                        renderContinue(playback.state().getValue());
                    });
                }
            }
            renderContinue(state);
        });
    }

    private void renderContinue(PlaybackState state) {
        boolean show = state != null && continueId != null && continueReadable && !state.willPlay && !state.error
                && state.canSeek && state.positionMs > 0 && state.positionMs < state.durationMs - 250;
        binding.continuePanel.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) binding.continueProgress.setProgress((int) (1000.0 * state.positionMs / state.durationMs));
    }

    private void renderDiscovery(DiscoveryViewModel.State state) {
        if (binding == null || state == null) return;
        boolean has = !state.rows.isEmpty();
        var labels = new java.util.ArrayList<String>();
        for (Topics topic : state.topics) labels.add(getString(topic.label));
        binding.discoveryCaption.setText(labels.isEmpty() ? getString(R.string.home_discover_caption_empty)
                : getString(R.string.home_discover_caption, String.join(", ", labels)));
        binding.discoveryProgress.setVisibility(state.loading ? View.VISIBLE : View.GONE);
        binding.discoveryActions.setVisibility(has ? View.VISIBLE : View.GONE);
        binding.discoveryRefresh.setEnabled(!state.loading);
        int message = state.message != 0 ? state.message : !has && state.loading ? R.string.home_discover_loading : 0;
        binding.discoveryStatus.setVisibility(message == 0 ? View.GONE : View.VISIBLE);
        if (message != 0) binding.discoveryStatus.setText(message);
        discovery.submit(DailyDiscovery.tracks(state.rows), false);
    }

    @Override public void onResume() {
        super.onResume();
        recommendations.refresh();
        if (!offline) discoveryModel.start();
        if (!offline && YouTubePrivacy.accepted(requireContext())) model.load(false);
        else model.clear();
        renderOffline();
    }

    private void renderFeatured(HomeViewModel.State state) {
        boolean hasVideos = !state.videos.isEmpty();
        var spotlight = hasVideos ? state.videos.get(0) : null;
        String id = spotlight == null ? "" : spotlight.key.id;
        if (!id.equals(spotlightId)) {
            spotlightId = id;
            binding.spotlightTitle.setText(spotlight == null ? getString(R.string.home_discovery_title)
                    : Ui.or(requireContext(), spotlight.title, R.string.track_missing_title));
            binding.spotlightArtist.setText(spotlight == null ? getString(R.string.home_discovery_description)
                    : getString(R.string.home_spotlight_artist,
                    Ui.or(requireContext(), spotlight.artistOrChannel, R.string.unknown_channel)));
            binding.browse.setText(spotlight != null && spotlight.capabilities.embeddedVideo
                    ? R.string.home_play_spotlight : R.string.home_open_topics);
            Ui.cover(binding.spotlightArt, spotlight == null ? null : spotlight.artwork, null);
        }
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

        featured.submitList(state.videos.stream().skip(state.videos.size() > 1 ? 1 : 0)
                .map(track -> new OnlineCards.Card<>(track.key.id,
                Ui.or(requireContext(), track.title, R.string.track_missing_title),
                getString(R.string.online_featured_caption,
                        Ui.or(requireContext(), track.artistOrChannel, R.string.unknown_channel),
                        track.durationMs == null ? getString(R.string.unknown_duration) : Ui.time(requireContext(), track.durationMs),
                        getString(availability(track))), track.artwork, track)).collect(Collectors.toList()));
        if(offline)renderOffline();
    }

    private void renderOffline() {
        if(binding==null)return;
        int show=offline?View.GONE:View.VISIBLE;
        binding.onlineSpotlight.setVisibility(show);binding.onlineHeading.setVisibility(show);
        binding.openSoundcloud.setVisibility(show);binding.topicSections.setVisibility(show);
        binding.discoveryPanel.setVisibility(show);
        binding.moodGrid.setVisibility(show);
        if(offline){
            binding.featuredVideos.setVisibility(View.GONE);binding.featuredProgress.setVisibility(View.GONE);
            binding.featuredStatus.setVisibility(View.GONE);binding.featuredAction.setVisibility(View.GONE);
        }else if(model.state().getValue()!=null)renderFeatured(model.state().getValue());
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
        binding.discoveryTracks.setAdapter(null);
        binding.homePlaylists.setAdapter(null);
        binding.featuredVideos.setAdapter(null);
        binding = null;
        recent = null;
        discovery = null;
        featured = null;
        spotlightId = null;
        continueId = null;
        continueReadable = false;
        super.onDestroyView();
    }
}
