package com.example.nghenhac.playback.youtube;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.data.youtube.YouTubeSearch;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.Ui;

import android.net.Uri;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;

public class YouTubePlayerActivity extends AppCompatActivity {
    public static final String VIDEO_ID = "videoId";
    public static final String VIDEO_TITLE = "videoTitle";
    public static final String VIDEO_CHANNEL = "videoChannel";
    private static final String SESSION = "foregroundSession";
    private static final int MAX_VIDEOS = 25;
    private static VideoSession handoff;

    private WebView web;
    private TextView status;
    private View playerRoot;
    private String videoId;
    private String template;
    private String origin;
    private View fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private boolean resumed;
    private boolean loaded;
    private boolean iframeReady;
    private boolean playing;
    private VideoSession videoSession;
    private int selected;

    private static final class VideoSession {
        final String token = UUID.randomUUID().toString();
        final List<MusicTrack> tracks;
        final int opening;

        VideoSession(List<MusicTrack> tracks, int opening) {
            this.tracks = tracks;
            this.opening = opening;
        }
    }

    public static void open(AppCompatActivity host, MusicTrack track, List<MusicTrack> source) {
        List<MusicTrack> candidates = new ArrayList<>();
        int opening = -1;
        for (MusicTrack item : source) {
            if (!item.capabilities.embeddedVideo || !YouTubeSearch.validVideoId(item.key.id)) continue;
            if (item == track || (opening < 0 && item.key.equals(track.key))) opening = candidates.size();
            candidates.add(item);
        }
        Intent request = new Intent(host, YouTubePlayerActivity.class).putExtra(VIDEO_ID, track.key.id)
                .putExtra(VIDEO_TITLE, track.title).putExtra(VIDEO_CHANNEL, track.artistOrChannel);
        if (opening >= 0 && candidates.size() > 1) {
            int start = Math.max(0, opening - MAX_VIDEOS / 2);
            handoff = new VideoSession(new ArrayList<>(candidates.subList(start,
                    Math.min(candidates.size(), start + MAX_VIDEOS))), opening - start);
            request.putExtra(SESSION, handoff.token);
        }
        host.startActivity(request);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        videoId = getIntent().getStringExtra(VIDEO_ID);
        if (!YouTubeSearch.validVideoId(videoId) || !YouTubePrivacy.accepted(this)) {
            finish();
            return;
        }
        if (handoff != null && handoff.token.equals(getIntent().getStringExtra(SESSION))) {
            videoSession = handoff;
            selected = savedInstanceState == null ? videoSession.opening
                    : Math.max(0, Math.min(videoSession.tracks.size() - 1, savedInstanceState.getInt("selected")));
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_youtube_player);
        playerRoot = findViewById(R.id.player_root);
        Ui.applySystemInsets(playerRoot);
        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.youtube_toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_nav_back);
        toolbar.setNavigationContentDescription(R.string.back);
        toolbar.setNavigationOnClickListener(v -> finish());
        updateSelection(selected);
        findViewById(R.id.video_previous).setOnClickListener(v -> step(-1));
        findViewById(R.id.video_next).setOnClickListener(v -> step(1));
        status = findViewById(R.id.player_status);
        web = findViewById(R.id.video_player);
        origin = "https://" + getPackageName();
        try {
            template = YouTubeSearch.read(getAssets().open("youtube-player.html"));
        } catch (IOException e) {
            status.setText(getString(R.string.player_error, "HTML"));
        }
        configurePlayer();
        web.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (resumed && fullscreenView == null) loadWhenVisible();
        });
        findViewById(R.id.reload_player).setOnClickListener(v -> {
            unload();
            loadWhenVisible();
        });
        findViewById(R.id.open_youtube).setOnClickListener(v ->
                Ui.openExternal(this, Uri.parse("https://www.youtube.com/watch?v=" + videoId)));
        findViewById(R.id.player_privacy).setOnClickListener(v ->
                YouTubePrivacy.show(this, () -> {}, this::finish));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (fullscreenView == null) finish();
                else leaveFullscreen();
            }
        });
    }

    private void updateSelection(int index) {
        selected = index;
        MusicTrack current = videoSession == null ? null : videoSession.tracks.get(selected);
        if (current != null) videoId = current.key.id;
        String title = current == null ? getIntent().getStringExtra(VIDEO_TITLE) : current.title;
        String channel = current == null ? getIntent().getStringExtra(VIDEO_CHANNEL) : current.artistOrChannel;
        TextView titleView = findViewById(R.id.video_title);
        TextView channelView = findViewById(R.id.video_channel);
        titleView.setText(title);
        channelView.setText(channel);
        titleView.setVisibility(title == null ? View.GONE : View.VISIBLE);
        channelView.setVisibility(channel == null ? View.GONE : View.VISIBLE);
        findViewById(R.id.video_metadata).setVisibility(title == null && channel == null ? View.GONE : View.VISIBLE);
        if (videoSession == null) return;
        findViewById(R.id.video_session_controls).setVisibility(View.VISIBLE);
        int count = videoSession.tracks.size();
        ((TextView) findViewById(R.id.video_session_position)).setText(getResources()
                .getQuantityString(R.plurals.youtube_session_position, count, selected + 1, count));
        findViewById(R.id.video_previous).setEnabled(selected > 0);
        findViewById(R.id.video_next).setEnabled(selected < videoSession.tracks.size() - 1);
    }

    private void step(int delta) {
        if (videoSession == null || !visibleEnough()) return;
        int target = selected + delta;
        if (target < 0 || target >= videoSession.tracks.size()) return;
        updateSelection(target);
        if (iframeReady) {
            web.evaluateJavascript("selectVideo(" + selected + "," + playing + ")", null);
        } else {
            unload();
            loadWhenVisible();
        }
    }

    private void configurePlayer() {
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setMediaPlaybackRequiresUserGesture(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (request.isForMainFrame()) {
                    if ("https".equals(uri.getScheme())
                            && ("www.youtube.com".equals(uri.getHost()) || "youtu.be".equals(uri.getHost()))) {
                        Ui.openExternal(YouTubePlayerActivity.this, uri);
                    }
                    return true;
                }
                return !"https".equals(uri.getScheme());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (resumed && loaded && (hasWindowFocus() || fullscreenView != null)) {
                    reportState(title);
                }
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreenView != null || !resumed) {
                    callback.onCustomViewHidden();
                    return;
                }
                fullscreenView = view;
                fullscreenCallback = callback;
                addContentView(view, new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                playerRoot.setVisibility(View.INVISIBLE);
            }

            @Override
            public void onHideCustomView() {
                leaveFullscreen();
            }
        });
    }

    private void loadWhenVisible() {
        if (template == null || !visibleEnough()) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        if (web.getWidth() < 200 * density || web.getHeight() < 200 * density) {
            if (loaded) {
                unload();
            }
            status.setText(R.string.player_size_error);
        } else if (!loaded) {
            loaded = true;
            status.setText(R.string.player_loading);
            JSONArray ids = new JSONArray();
            if (videoSession == null) ids.put(videoId);
            else for (MusicTrack track : videoSession.tracks) ids.put(track.key.id);
            String html = template.replace("VIDEO_ID", videoId).replace("APP_ORIGIN", origin)
                    .replace("SESSION_IDS", ids.toString()).replace("START_INDEX", Integer.toString(selected));
            web.loadDataWithBaseURL(origin + "/", html, "text/html", "UTF-8", null);
        }
    }

    private boolean visibleEnough() {
        if (!resumed || !hasWindowFocus() || web == null || !web.isShown()) return false;
        Rect visible = new Rect();
        return web.getGlobalVisibleRect(visible) && (long) visible.width() * visible.height() * 2
                > (long) web.getWidth() * web.getHeight();
    }

    private void reportState(String title) {
        String[] parts = title.split("#", 3);
        if (parts.length != 3) return;
        String state = parts[0];
        if (videoSession != null) {
            try {
                int index = Integer.parseInt(parts[1]);
                if (index >= 0 && index < videoSession.tracks.size() && selected != index) updateSelection(index);
            } catch (NumberFormatException ignored) {
                return;
            }
        }
        playing = "playing".equals(state);
        switch (state) {
            case "ready":
                iframeReady = true;
                status.setText(R.string.player_ready);
                break;
            case "playing":
                status.setText(R.string.player_playing);
                break;
            case "paused":
                status.setText(R.string.player_paused);
                break;
            case "ended":
                status.setText(R.string.player_ended);
                break;
            case "error:101":
            case "error:150":
                status.setText(R.string.player_embed_disabled);
                break;
            case "error:5":
            case "error:100":
                status.setText(R.string.player_unavailable);
                break;
            case "error:153":
                status.setText(R.string.player_identity_error);
                break;
            case "error:TIMEOUT":
                status.setText(R.string.player_timeout);
                break;
            default:
                if (state.matches("error:(?:[0-9]{1,3}|TIMEOUT)")) {
                    status.setText(getString(R.string.player_error, state.substring(6)));
                    break;
                }
                return;
        }
        Log.i("MusicPoc", "YouTube IFrame " + videoId + ": " + state);
    }

    private void leaveFullscreen() {
        if (fullscreenView != null) {
            ((ViewGroup) fullscreenView.getParent()).removeView(fullscreenView);
            fullscreenView = null;
            playerRoot.setVisibility(View.VISIBLE);
            fullscreenCallback.onCustomViewHidden();
            fullscreenCallback = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (web != null) {
            MusicApplication.from(this).playback.enterVideo();
            web.onResume();
            loadWhenVisible();
        }
    }

    @Override
    protected void onPause() {
        resumed = false;
        if (web != null) {
            leaveFullscreen();
            unload();
            web.onPause();
            MusicApplication.from(this).playback.leaveVideo();
        }
        super.onPause();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (web == null || !resumed) return;
        if (focused) loadWhenVisible();
        else if (fullscreenView == null) unload();
    }

    private void unload() {
        if (!loaded) return;
        if (BuildConfig.DEBUG) Log.i("MusicPoc", "YouTube IFrame " + videoId + ": foreground left; unload");
        loaded = false;
        iframeReady = false;
        playing = false;
        web.evaluateJavascript("if (typeof stopForeground === 'function') stopForeground()", null);
        web.loadUrl("about:blank");
    }

    @Override protected void onSaveInstanceState(Bundle saved) {
        saved.putInt("selected", selected);
        super.onSaveInstanceState(saved);
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            ((ViewGroup) web.getParent()).removeView(web);
            web.destroy();
        }
        if (isFinishing() && handoff == videoSession) handoff = null;
        super.onDestroy();
    }
}
