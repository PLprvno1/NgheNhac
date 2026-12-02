package com.example.nghenhac;

import android.content.Intent;
import android.app.ActivityOptions;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;

import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.databinding.ActivityMainBinding;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.playback.nativeaudio.QueueMedia;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.discovery.Topics;
import com.example.nghenhac.ui.favorites.FavoritesFragment;
import com.example.nghenhac.ui.home.HomeFragment;
import com.example.nghenhac.ui.home.HomeViewModel;
import com.example.nghenhac.ui.library.LibraryFragment;
import com.example.nghenhac.ui.library.LibraryViewModel;
import com.example.nghenhac.ui.player.AudioPlayerActivity;
import com.example.nghenhac.ui.player.QueueActivity;
import com.example.nghenhac.ui.search.SearchFragment;
import com.example.nghenhac.ui.search.SearchViewModel;
import com.example.nghenhac.ui.settings.SettingsActivity;

public class MainActivity extends AppCompatActivity {
    public static final String OPEN_LIBRARY = "openLibrary";
    private ActivityMainBinding binding;
    private NativePlayback playback;
    private LibraryViewModel library;
    private com.example.nghenhac.data.local.LocalMediaObserver localMedia;
    private OnBackPressedCallback back;
    private int tab = R.id.nav_home;
    private boolean audioErrorShown;
    private boolean keyboardVisible;
    private String miniMediaId;
    private String miniAudioUri, miniArtworkUri;

    @Override protected void onCreate(Bundle state) {
        setTheme(R.style.Theme_NgheNhac);
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot(), this::updateKeyboardVisibility);
        setSupportActionBar(binding.toolbar);
        library = new ViewModelProvider(this).get(LibraryViewModel.class);
        localMedia = new com.example.nghenhac.data.local.LocalMediaObserver(this, library::refresh);
        playback = MusicApplication.from(this).playback;
        playback.state().observe(this, current -> {
            var item = current.item;
            boolean showMini = item != null && playback.nativeActive() && !keyboardVisible;
            boolean appeared = showMini && binding.miniPlayer.getVisibility() != View.VISIBLE;
            binding.miniPlayer.setVisibility(showMini ? View.VISIBLE : View.GONE);
            landscapeNavigation(showMini);
            if (item != null) {
                String title = Ui.or(this, item.mediaMetadata.title, R.string.track_missing_title);
                String artist = Ui.or(this, item.mediaMetadata.artist, R.string.unknown_artist);
                if (!TextUtils.equals(binding.miniTitle.getText(), title)
                        || !TextUtils.equals(binding.miniArtist.getText(), artist)) {
                    binding.miniTitle.setText(title);
                    binding.miniArtist.setText(artist);
                    binding.miniDetails.setContentDescription(getString(R.string.mini_open, title, artist));
                }
                binding.miniToggle.setContentDescription(getString(current.willPlay ? R.string.pause : R.string.play));
                binding.miniToggle.setImageResource(current.willPlay ? R.drawable.ic_pause : R.drawable.ic_play);
                binding.miniNext.setVisibility(current.hasNext ? View.VISIBLE : View.GONE);
                binding.miniProgress.setProgress(current.durationMs <= 0 ? 0 : (int) Math.min(
                        1000, 1000.0 * current.positionMs / current.durationMs));
                String artwork = item.mediaMetadata.artworkUri == null ? null : item.mediaMetadata.artworkUri.toString();
                String audio = QueueMedia.uri(item);
                if (miniMediaId == null || !TextUtils.equals(miniAudioUri, audio)
                        || !TextUtils.equals(miniArtworkUri, artwork)) {
                    miniAudioUri = audio;
                    miniArtworkUri = artwork;
                    Ui.cover(binding.miniArtwork, artwork, audio);
                }
                miniMediaId = item.mediaId;
                if (appeared && Ui.motionsEnabled()) {
                    binding.miniPlayer.setAlpha(0f);
                    binding.miniPlayer.animate().alpha(1f).setDuration(180).start();
                }
            } else {
                miniMediaId = null;
            }
            if (current.error && !audioErrorShown) {
                Toast.makeText(this, current.errorMessage, Toast.LENGTH_SHORT).show();
            }
            audioErrorShown = current.error;
        });
        playback.notices().observe(this, message -> {
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                playback.notice(null);
            }
        });
        library.message().observe(this, message -> {
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                library.clearMessage();
            }
        });
        binding.miniDetails.setOnClickListener(v -> {
            Intent intent = new Intent(this, AudioPlayerActivity.class);
            View artwork = binding.miniArtwork;
            if (Ui.motionsEnabled() && artwork.isLaidOut()) {
                startActivity(intent, ActivityOptions.makeScaleUpAnimation(artwork, 0, 0,
                        artwork.getWidth(), artwork.getHeight()).toBundle());
            } else {
                startActivity(intent);
            }
        });
        binding.miniPlayer.setOnClickListener(v -> binding.miniDetails.performClick());
        binding.miniToggle.setOnClickListener(v -> playback.toggle());
        binding.miniNext.setOnClickListener(v -> playback.next());
        back = new OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { navigateTo(R.id.nav_home); }
        };
        getOnBackPressedDispatcher().addCallback(this, back);
        int initial = state == null ? (getIntent().getBooleanExtra(OPEN_LIBRARY, false)
                ? R.id.nav_library : R.id.nav_home) : state.getInt("tab", R.id.nav_home);
        binding.bottomNav.setSelectedItemId(initial);
        showTab(initial, false);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId(), true);
            return true;
        });
        handleDeveloperIntent(getIntent());
    }

    public void navigateTo(int destination) { binding.bottomNav.setSelectedItemId(destination); }

    private void updateKeyboardVisibility(boolean visible) {
        if (keyboardVisible == visible) return;
        keyboardVisible = visible;
        binding.bottomNav.setVisibility(visible ? View.GONE : View.VISIBLE);
        binding.miniPlayer.setVisibility(!visible && miniMediaId != null ? View.VISIBLE : View.GONE);
        landscapeNavigation(!visible && miniMediaId!=null);
        if (getSupportFragmentManager().getPrimaryNavigationFragment() instanceof SearchFragment) {
            ((SearchFragment) getSupportFragmentManager().getPrimaryNavigationFragment()).setKeyboardVisible(visible);
        }
    }

    private void landscapeNavigation(boolean hasMini){
        if(getResources().getConfiguration().orientation!=android.content.res.Configuration.ORIENTATION_LANDSCAPE)return;
        var params=(androidx.constraintlayout.widget.ConstraintLayout.LayoutParams)binding.bottomNav.getLayoutParams();
        int start=hasMini?androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.UNSET:
                androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID;
        int after=hasMini?R.id.land_split:androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.UNSET;
        if(params.startToStart==start && params.startToEnd==after)return;
        params.startToStart=start;params.startToEnd=after;binding.bottomNav.setLayoutParams(params);
    }

    public void discover(Topics topic) {
        navigateTo(R.id.nav_search);
        if (getSupportFragmentManager().getPrimaryNavigationFragment() instanceof SearchFragment) {
            ((SearchFragment) getSupportFragmentManager().getPrimaryNavigationFragment()).discover(topic);
        }
    }

    public void importAudio() {
        navigateTo(R.id.nav_library);
        if (getSupportFragmentManager().getPrimaryNavigationFragment() instanceof LibraryFragment) {
            ((LibraryFragment) getSupportFragmentManager().getPrimaryNavigationFragment()).importAudio();
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.getBooleanExtra(OPEN_LIBRARY, false)) navigateTo(R.id.nav_library);
        handleDeveloperIntent(intent);
    }

    private void handleDeveloperIntent(Intent intent){
        if(BuildConfig.DEBUG && intent.getBooleanExtra("developerFixture",false)){
            navigateTo(R.id.nav_search);
            if(getSupportFragmentManager().getPrimaryNavigationFragment() instanceof SearchFragment fragment)fragment.showFixture();
            intent.removeExtra("developerFixture");
        }
    }

    private void showTab(int id, boolean animate) {
        var manager = getSupportFragmentManager();
        if (manager.isStateSaved()) return;
        String tag = Integer.toString(id);
        Fragment selected = manager.findFragmentByTag(tag);
        if (tab == id && selected != null && !selected.isHidden()) {
            back.setEnabled(tab != R.id.nav_home);
            return;
        }
        var transaction = manager.beginTransaction().setReorderingAllowed(true);
        if (animate) {
            if (Ui.motionsEnabled()) transaction.setCustomAnimations(R.anim.tab_enter,R.anim.tab_exit);
            var insets = ViewCompat.getWindowInsetsController(binding.getRoot());
            if (insets != null) insets.hide(WindowInsetsCompat.Type.ime());
        }
        for (Fragment fragment : manager.getFragments()) {
            if (fragment != selected && fragment.getId() == R.id.content) {
                transaction.hide(fragment).setMaxLifecycle(fragment, Lifecycle.State.STARTED);
            }
        }
        if (selected == null) {
            if (id == R.id.nav_search) selected = new SearchFragment();
            else if (id == R.id.nav_library) selected = new LibraryFragment();
            else if (id == R.id.nav_favorites) selected = new FavoritesFragment();
            else selected = new HomeFragment();
            transaction.add(R.id.content, selected, tag);
        }
        transaction.show(selected).setMaxLifecycle(selected, Lifecycle.State.RESUMED)
                .setPrimaryNavigationFragment(selected).commitNow();
        tab = id;
        back.setEnabled(id != R.id.nav_home);
    }

    @Override public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_options, menu);
        return true;
    }

    @Override public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
        } else if (id == R.id.action_queue) {
            startActivity(new Intent(this, QueueActivity.class));
        } else if (id == R.id.action_refresh) {
            navigateTo(R.id.nav_library);
            library.refresh();
        } else if (id == R.id.sort_by_title || id == R.id.sort_by_artist || id == R.id.sort_by_duration) {
            navigateTo(R.id.nav_library);
            item.setChecked(true);
            library.sortBy(id == R.id.sort_by_artist ? LibraryViewModel.Sort.ARTIST
                    : id == R.id.sort_by_duration ? LibraryViewModel.Sort.DURATION : LibraryViewModel.Sort.TITLE);
        } else return super.onOptionsItemSelected(item);
        return true;
    }

    @Override protected void onStart() { super.onStart(); playback.connect(); localMedia.start(); }
    @Override protected void onStop() { localMedia.stop(); playback.disconnect(); super.onStop(); }

    @Override protected void onResume() {
        super.onResume();
        library.refreshIfStale();
        if (!YouTubePrivacy.accepted(this)) {
            new ViewModelProvider(this).get(SearchViewModel.class).clearYouTube();
            new ViewModelProvider(this).get(HomeViewModel.class).clear();
        }
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle out) {
        out.putInt("tab", tab);
        super.onSaveInstanceState(out);
    }
}
