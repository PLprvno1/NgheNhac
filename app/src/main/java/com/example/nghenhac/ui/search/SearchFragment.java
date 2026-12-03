package com.example.nghenhac.ui.search;

import android.os.Bundle;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient;
import com.example.nghenhac.data.youtube.YouTubeCollection;
import com.example.nghenhac.data.youtube.YouTubeOptions;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.databinding.FragmentSearchBinding;
import com.example.nghenhac.playback.soundcloud.SoundCloudDiscoveryActivity;
import com.example.nghenhac.ui.TrackAdapter;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.discovery.OnlineCards;
import com.example.nghenhac.ui.discovery.OnlineCollectionActivity;
import com.example.nghenhac.ui.discovery.Topics;
import com.example.nghenhac.ui.player.NativeTrackMenu;
import com.google.android.material.chip.Chip;

import java.util.EnumMap;
import java.util.List;

public final class SearchFragment extends Fragment {
    private FragmentSearchBinding binding;
    private SearchViewModel model;
    private TrackAdapter tracks;
    private OnlineCards<YouTubeCollection> collections;
    private OnlineCards<SoundCloudSearchClient.Result> soundCloud;
    private final EnumMap<SearchViewModel.Source, Chip> sources = new EnumMap<>(SearchViewModel.Source.class);
    private SearchViewModel.State latest;
    private boolean keyboardVisible;
    private boolean hasMore;
    private boolean assigningQuery;

    public SearchFragment() { super(R.layout.fragment_search); }

    @Override public void onViewCreated(@NonNull View view, Bundle saved) {
        binding = FragmentSearchBinding.bind(view);
        AppCompatActivity activity = (AppCompatActivity) requireActivity();
        var app = MusicApplication.from(activity);
        model = new ViewModelProvider(activity).get(SearchViewModel.class);
        var nativeMenu = new NativeTrackMenu(this, track -> app.playback.play(tracks.tracks(), track));
        tracks = new TrackAdapter(track -> {
            Ui.cancelTrackOpening(activity);
            if (track.capabilities.nativeAudio) app.playback.play(tracks.tracks(), track);
            else Ui.openOnlineTrack(activity, track, tracks.tracks());
        }, nativeMenu);
        nativeMenu.follow(tracks);
        tracks.setBookmarks(track -> com.example.nghenhac.ui.library.SavedLinks.choose(activity, "YOUTUBE", track.key.id));
        collections = new OnlineCards<>(false, row -> OnlineCollectionActivity.open(activity, row));
        soundCloud = new OnlineCards<>(false, row -> openSoundCloud(activity, row));
        var library = new ViewModelProvider(activity).get(com.example.nghenhac.ui.library.LibraryViewModel.class);
        soundCloud.setFavoriteAction(SearchFragment::soundCloudTrack, library::setFavorite);
        library.favorites().observe(getViewLifecycleOwner(), soundCloud::updateFavorites);
        soundCloud.setMoreAction((anchor, row) -> {
            var popup = new androidx.appcompat.widget.PopupMenu(activity, anchor);
            var track = soundCloudTrack(row);
            if (track != null) popup.getMenu().add(R.string.personal_add_playlist).setOnMenuItemClickListener(item -> {
                com.example.nghenhac.ui.library.PlaylistDialogs.add(activity, track);
                return true;
            });
            popup.getMenu().add(R.string.personal_save_link).setOnMenuItemClickListener(item -> {
                com.example.nghenhac.ui.library.SavedLinks.choose(activity, "SOUNDCLOUD", row.permalink());
                return true;
            });
            popup.show();
        });
        soundCloud.setDownloadAction(row -> com.example.nghenhac.ui.download.SoundCloudDownloadAction.start(activity, row.permalink()),
                row -> !row.playlist());
        binding.tracks.setLayoutManager(new LinearLayoutManager(activity));
        binding.tracks.setAdapter(tracks);
        tracks.followPlayback(getViewLifecycleOwner(), app.playback);

        createSources(activity);
        if (saved == null) setQuery(model.lastQuery());
        binding.query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (assigningQuery) return;
                Ui.cancelTrackOpening(activity);
                model.editQuery(s.toString());
            }
            @Override public void afterTextChanged(Editable text) {}
        });
        binding.search.setOnClickListener(v -> submit(query(), true));
        binding.query.setOnEditorActionListener((field, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            submit(query(), true);
            return true;
        });
        binding.filters.setOnClickListener(v -> showFilters());
        binding.scSearchDiscovery.setOnClickListener(v ->
                startActivity(new Intent(activity, SoundCloudDiscoveryActivity.class)));
        binding.retry.setOnClickListener(v -> model.retry());
        binding.refreshSearch.setOnClickListener(v -> model.refresh());
        binding.loadMore.setOnClickListener(v -> model.loadMore());
        binding.brand.getRoot().setOnClickListener(v -> binding.tracks.scrollToPosition(0));
        Topics.show(binding.suggestions, new Topics[]{Topics.VPOP, Topics.USUK, Topics.LOFI, Topics.STUDY}, this::discover);
        binding.clearHistory.setOnClickListener(v -> new AlertDialog.Builder(activity)
                .setMessage(R.string.search_clear_history_question).setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.search_clear_history, (dialog, which) -> model.clearHistory()).show());

        model.state().observe(getViewLifecycleOwner(), this::render);
        model.history().observe(getViewLifecycleOwner(), this::renderHistory);
    }

    /** TASK15: a single-track tap queues the visible single-track results for native background playback. */
    private static MusicTrack soundCloudTrack(SoundCloudSearchClient.Result row) {
        return row.playlist() ? null : com.example.nghenhac.playback.soundcloud.SoundCloudIdentity.track(
                row.permalink(), row.title(), row.uploader(), row.artwork(), null);
    }

    private void openSoundCloud(AppCompatActivity activity, SoundCloudSearchClient.Result row) {
        var queue = new java.util.ArrayList<com.example.nghenhac.playback.soundcloud.SoundCloudNativeLauncher.Entry>();
        int start = -1;
        if (!row.playlist() && latest != null) {
            for (var item : latest.soundCloud()) {
                if (item.playlist()) continue;
                String link = com.example.nghenhac.playback.soundcloud.SoundCloudLink.canonical(item.permalink());
                if (link == null) continue;
                if (item.permalink().equals(row.permalink()) && start < 0) start = queue.size();
                queue.add(new com.example.nghenhac.playback.soundcloud.SoundCloudNativeLauncher.Entry(
                        link, item.title(), item.uploader(), item.artwork()));
            }
        }
        if (start < 0) SoundCloudDiscoveryActivity.openPublicLink(activity, row.permalink(), false);
        else SoundCloudDiscoveryActivity.openPublicLink(activity, row.permalink(), false, queue, start);
    }

    private void createSources(AppCompatActivity activity) {
        binding.sources.setSaveFromParentEnabled(false);
        String[] labels = getResources().getStringArray(R.array.search_sources);
        for (SearchViewModel.Source source : new SearchViewModel.Source[]{SearchViewModel.Source.SOUNDCLOUD,SearchViewModel.Source.YOUTUBE,SearchViewModel.Source.LOCAL}) {
            if (source == SearchViewModel.Source.FIXTURE
                    || source == SearchViewModel.Source.SOUNDCLOUD && !BuildConfig.DEBUG) continue;
            var chip = new Chip(new android.view.ContextThemeWrapper(activity,
                    com.google.android.material.R.style.Widget_Material3_Chip_Filter));
            chip.setId(View.generateViewId());
            chip.setText(labels[source.ordinal()]);
            com.example.nghenhac.ui.Ui.styleChoice(chip);
            binding.sources.addView(chip);
            chip.setChecked(source == model.source());
            chip.setOnClickListener(v -> {
                if (model.source() != source) Ui.cancelTrackOpening(activity);
                binding.sources.setSelectionRequired(true);
                model.source(source);
            });
            sources.put(source, chip);
        }
    }

    public void showFixture() {
        if (!BuildConfig.DEBUG || binding == null) return;
        binding.sources.setSelectionRequired(false);
        binding.sources.clearCheck();
        model.source(SearchViewModel.Source.FIXTURE);
    }

    public void discover(Topics topic) {
        if (binding == null) return;
        model.source(SearchViewModel.Source.YOUTUBE);
        sources.get(SearchViewModel.Source.YOUTUBE).setChecked(true);
        model.options(YouTubeOptions.DEFAULT);
        setQuery(topic.query);
        submit(topic.query, false);
    }

    private void setQuery(String term) {
        assigningQuery = true;
        binding.query.setText(term);
        binding.query.setSelection(term.length());
        assigningQuery = false;
    }

    private String query() {
        return binding.query.getText() == null ? "" : binding.query.getText().toString();
    }

    private void submit(String term, boolean remember) {
        hideKeyboard();
        AppCompatActivity activity = (AppCompatActivity) requireActivity();
        if (model.source() == SearchViewModel.Source.YOUTUBE && !term.trim().isEmpty()
                && !BuildConfig.YOUTUBE_API_KEY.isEmpty()) {
            YouTubePrivacy.requireConsent(activity, () -> model.search(term, remember));
        } else {
            model.search(term, remember);
        }
    }

    private void hideKeyboard() {
        var insets = ViewCompat.getWindowInsetsController(binding.query);
        if (insets != null) insets.hide(WindowInsetsCompat.Type.ime());
    }

    private void renderHistory(List<String> terms) {
        binding.history.removeAllViews();
        for (String term : terms) {
            Chip chip = Topics.assistChip(requireContext());
            chip.setText(term);
            chip.setMaxWidth(getResources().getDimensionPixelSize(R.dimen.discovery_card_width));
            chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
            chip.setCloseIconVisible(true);
            chip.setCloseIconContentDescription(getString(R.string.search_remove_term, term));
            chip.setOnCloseIconClickListener(v -> model.removeHistory(term));
            chip.setOnClickListener(v -> {
                setQuery(term);
                submit(term, true);
            });
            binding.history.addView(chip);
        }
        boolean visible = !terms.isEmpty();
        binding.historyHeading.setVisibility(visible ? View.VISIBLE : View.GONE);
        binding.clearHistory.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void render(SearchViewModel.State state) {
        latest = state;
        SearchViewModel.Source source = model.source();
        boolean online = source == SearchViewModel.Source.YOUTUBE;
        boolean soundCloudSelected = source == SearchViewModel.Source.SOUNDCLOUD;
        boolean showCollections = online && model.options().kind() != YouTubeOptions.Kind.VIDEO;
        var desired = soundCloudSelected ? soundCloud : showCollections ? collections : tracks;
        if (binding.tracks.getAdapter() != desired) binding.tracks.setAdapter(desired);
        if (soundCloudSelected) {
            soundCloud.submitList(state.soundCloud().stream().map(row -> new OnlineCards.Card<>(row.permalink(),
                    row.title(), soundCloudSubtitle(row), row.artwork(), row)).collect(java.util.stream.Collectors.toList()));
        } else if (showCollections) {
            collections.submitList(state.collections().stream().map(row -> {
                int label = row.kind() == YouTubeOptions.Kind.CHANNEL ? R.string.online_channel : R.string.online_playlist;
                String subtitle = row.channel().isEmpty() || row.channel().equals(row.title()) ? getString(label)
                        : getString(R.string.online_title_pair, row.channel(), getString(label));
                return new OnlineCards.Card<>(row.id(), row.title(), subtitle, row.artwork(), row);
            }).collect(java.util.stream.Collectors.toList()));
        } else {
            tracks.submit(state.tracks(), source == SearchViewModel.Source.FIXTURE);
        }
        binding.loading.setVisibility(state.loading() ? View.VISIBLE : View.GONE);
        binding.searchSkeleton.getRoot().setVisibility(state.loading() && state.count() == 0 && !keyboardVisible
                ? View.VISIBLE : View.GONE);
        binding.retry.setVisibility(state.retry() ? View.VISIBLE : View.GONE);
        binding.brand.getRoot().setVisibility(online && state.count() > 0 ? View.VISIBLE : View.GONE);
        binding.filters.setVisibility(online || source == SearchViewModel.Source.LOCAL ? View.VISIBLE : View.GONE);
        binding.scSearchDiscovery.setVisibility(soundCloudSelected && !state.searched() && !keyboardVisible ? View.VISIBLE : View.GONE);
        binding.suggestionsHeading.setVisibility(online ? View.VISIBLE : View.GONE);
        binding.suggestions.setVisibility(online ? View.VISIBLE : View.GONE);
        hasMore = !state.loading() && state.error() == null && state.nextToken() != null;
        binding.filterSummary.setText(online ? filterSummary() : source == SearchViewModel.Source.LOCAL
                ? label(R.array.local_search_orders, model.localSortIndex()) : "");
        updateSpace();
        String message;
        if (state.loading()) message = getString(R.string.searching);
        else if (state.error() != null) message = state.error();
        else if (!state.searched()) {
            message = getString(source == SearchViewModel.Source.LOCAL ? R.string.device_music
                    : source == SearchViewModel.Source.FIXTURE ? R.string.fixture_ready
                    : soundCloudSelected ? R.string.sc_search_hint : R.string.search_ready);
        } else if (state.count() == 0) message = getString(soundCloudSelected ? R.string.sc_search_empty : R.string.no_results);
        else {
            message = soundCloudSelected ? getString(R.string.sc_search_count, state.count())
                    : getString(R.string.result_count, state.count(), label(R.array.search_sources, source.ordinal()));
            if (state.partial()) message = getString(R.string.partial_metadata, message);
        }
        binding.status.setText(message);
        boolean emptyOrError = state.error() != null || state.searched() && state.count() == 0 && !state.loading();
        binding.status.setBackgroundResource(emptyOrError ? R.drawable.mini_panel : 0);
        int side = emptyOrError ? getResources().getDimensionPixelSize(R.dimen.space_12) : 0;
        int vertical = getResources().getDimensionPixelSize(getResources().getConfiguration().orientation
                ==android.content.res.Configuration.ORIENTATION_LANDSCAPE?R.dimen.space_4:R.dimen.space_12);
        binding.status.setPaddingRelative(side, vertical, side, vertical);
        binding.status.setTextColor(ContextCompat.getColor(requireContext(),
                state.error() == null ? R.color.ds_muted : R.color.ds_error));
    }

    private String soundCloudSubtitle(SoundCloudSearchClient.Result row) {
        String subtitle = getString(row.playlist() ? R.string.sc_search_playlist : R.string.sc_search_track);
        if (!row.uploader().isBlank()) subtitle = getString(R.string.sc_catalog_caption, row.uploader(), subtitle);
        int version = switch (row.version()) {
            case "remix" -> R.string.sc_version_remix;
            case "cover" -> R.string.sc_version_cover;
            case "live" -> R.string.sc_version_live;
            case "instrumental" -> R.string.sc_version_instrumental;
            case "original" -> R.string.sc_version_original;
            default -> 0;
        };
        if (version != 0) subtitle = getString(R.string.sc_catalog_caption, subtitle, getString(version));
        // TASK15A: show download capability up front when a verified licensed source exists.
        String link = com.example.nghenhac.playback.soundcloud.SoundCloudLink.canonical(row.permalink());
        if (!row.playlist() && link != null
                && com.example.nghenhac.app.MusicApplication.from(requireContext()).downloads.resolver.soundCloudVerified(link) != null)
            subtitle = getString(R.string.sc_catalog_caption, subtitle, getString(R.string.sc_dl_available_artist));
        return subtitle;
    }

    private String filterSummary() {
        YouTubeOptions value = model.options();
        String kind = label(R.array.youtube_content_types, value.kind().ordinal());
        String order = label(R.array.youtube_search_orders, value.order().ordinal());
        return value.kind() == YouTubeOptions.Kind.VIDEO ? getString(R.string.search_filter_summary,
                kind, order, label(R.array.youtube_video_lengths, value.length().ordinal()))
                : getString(R.string.search_filter_collection_summary, kind, order);
    }

    private String label(int array, int index) {
        return getResources().getStringArray(array)[index];
    }

    private void showFilters() {
        hideKeyboard();
        if (model.source() == SearchViewModel.Source.LOCAL) {
            new AlertDialog.Builder(requireContext()).setTitle(R.string.search_filter_sort)
                    .setSingleChoiceItems(R.array.local_search_orders, model.localSortIndex(), (dialog, choice) -> {
                        model.localSort(choice);
                        render(model.state().getValue());
                        dialog.dismiss();
                    }).setNegativeButton(android.R.string.cancel, null).show();
            return;
        }
        var options = model.options();
        LinearLayout fields = new LinearLayout(requireContext());
        fields.setOrientation(LinearLayout.VERTICAL);
        int padding = getResources().getDimensionPixelSize(R.dimen.space_24);
        fields.setPadding(padding, 0, padding, 0);
        Spinner kind = spinner(fields, R.string.search_filter_type, R.array.youtube_content_types, options.kind().ordinal());
        Spinner order = spinner(fields, R.string.search_filter_sort, R.array.youtube_search_orders, options.order().ordinal());
        Spinner length = spinner(fields, R.string.search_filter_length, R.array.youtube_video_lengths, options.length().ordinal());
        View lengthLabel = fields.getChildAt(fields.getChildCount() - 2);
        kind.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int index, long id) {
                int visibility = index == YouTubeOptions.Kind.VIDEO.ordinal() ? View.VISIBLE : View.GONE;
                length.setVisibility(visibility);
                lengthLabel.setVisibility(visibility);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        new AlertDialog.Builder(requireContext()).setTitle(R.string.search_filters).setView(fields)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.search_filter_apply, (dialog, which) -> {
                    var selectedKind = YouTubeOptions.Kind.values()[kind.getSelectedItemPosition()];
                    var selectedLength = selectedKind == YouTubeOptions.Kind.VIDEO
                            ? YouTubeOptions.Length.values()[length.getSelectedItemPosition()] : YouTubeOptions.Length.ANY;
                    model.options(new YouTubeOptions(selectedKind,
                            YouTubeOptions.Order.values()[order.getSelectedItemPosition()], selectedLength));
                }).show();
    }

    private Spinner spinner(LinearLayout parent, int caption, int values, int selected) {
        TextView label = new TextView(parent.getContext());
        label.setText(caption);
        label.setTextAppearance(R.style.TextAppearance_NgheNhac_Body);
        Spinner spinner = new androidx.appcompat.widget.AppCompatSpinner(parent.getContext());
        spinner.setId(View.generateViewId());
        label.setLabelFor(spinner.getId());
        spinner.setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.touch_target));
        var adapter = ArrayAdapter.createFromResource(parent.getContext(), values, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selected);
        parent.addView(label);
        parent.addView(spinner, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        return spinner;
    }

    public void setKeyboardVisible(boolean visible) {
        keyboardVisible = visible;
        if (binding != null && latest != null) {
            binding.searchSkeleton.getRoot().setVisibility(latest.loading() && latest.count() == 0 && !visible
                    ? View.VISIBLE : View.GONE);
            updateSpace();
        }
    }

    private void updateSpace() {
        boolean suggestions = !latest.searched() && !latest.loading() && latest.error() == null && !keyboardVisible;
        boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        binding.searchHeading.setVisibility(keyboardVisible || landscape ? View.GONE : View.VISIBLE);
        binding.filterSummary.setVisibility(!keyboardVisible && !landscape && (model.source() == SearchViewModel.Source.YOUTUBE
                || model.source() == SearchViewModel.Source.LOCAL)
                ? View.VISIBLE : View.GONE);
        binding.searchSuggestions.setVisibility(suggestions ? View.VISIBLE : View.GONE);
        binding.tracks.setVisibility(suggestions ? View.GONE : View.VISIBLE);
        binding.loadMore.setVisibility(hasMore && !keyboardVisible ? View.VISIBLE : View.GONE);
        binding.refreshSearch.setVisibility(latest.searched() && !latest.loading() && !keyboardVisible
                && model.source() != SearchViewModel.Source.FIXTURE
                && (latest.error() == null || !latest.retry()) ? View.VISIBLE : View.GONE);
    }

    @Override public void onDestroyView() {
        binding.tracks.setAdapter(null);
        sources.clear();
        binding = null;
        tracks = null;
        collections = null;
        soundCloud = null;
        latest = null;
        super.onDestroyView();
    }
}
