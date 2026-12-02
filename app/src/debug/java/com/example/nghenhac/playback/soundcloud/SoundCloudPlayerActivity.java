package com.example.nghenhac.playback.soundcloud;

import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.SeekBar;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.databinding.ActivitySoundCloudPlayerBinding;
import com.example.nghenhac.databinding.RowSoundCloudCardBinding;
import com.example.nghenhac.playback.nativeaudio.NativePlayback;
import com.example.nghenhac.ui.Ui;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class SoundCloudPlayerActivity extends AppCompatActivity {
    private com.example.nghenhac.ui.download.OnlineDownloadAction downloadAction;
    private static final String TAG = "SoundCloudPlayer";
    private static final String PAGE = "https://appassets.androidplatform.net/soundcloud/poc.html";
    private static final String MESSAGE = "SC04F:";
    private final SoundCloudEmbedClient client = new SoundCloudEmbedClient();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private ActivitySoundCloudPlayerBinding binding;
    private NativePlayback nativePlayback;
    private Future<?> lookup;
    private int generation;
    private long sourceToken;
    private String template;
    private String selected;
    private String currentTrackLink;
    private int downloadIdentityRequest;
    private java.util.function.Consumer<Boolean> downloadIdentityResult;
    private String restoreTrackLink;
    private SoundCloudEmbedClient.Embed embed;
    private WebView widget;
    private boolean resumed;
    private boolean ready;
    private boolean failed;
    private boolean scrubbing;
    private boolean hasPlayed;
    private int lastLoggedSecond = -3;
    private int earlyFinishIndex = -1;
    private int playbackIndex;
    private int lastPosition;
    private int restorePosition;
    private int restoreIndex;
    private boolean previewEnded;
    private int previewEndPosition;
    private boolean previewTrack;
    private boolean paused = true;
    private boolean playlistExpanded;
    private int playlistTotal;
    private JSONArray tracks = new JSONArray();
    private PlaylistRows rows;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        EdgeToEdge.enable(this);
        binding = ActivitySoundCloudPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        nativePlayback = MusicApplication.from(this).playback;
        binding.getRoot().setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (view, x, y, oldX, oldY) -> pauseIfOffscreen());
        try (var input = getAssets().open("soundcloud-player.html");
             var page = new ByteArrayOutputStream()) {
            byte[] bytes = new byte[4096];
            for (int read; (read = input.read(bytes)) != -1;) page.write(bytes, 0, read);
            template = page.toString("UTF-8");
        } catch (IOException failure) {
            status(R.string.sc_error);
        }
        binding.scToolbar.setNavigationOnClickListener(v -> finish());
        ViewCompat.setAccessibilityHeading(binding.scPlaylistTitle, true);
        binding.scShared.setVisibility(getIntent().getBooleanExtra(SoundCloudDiscoveryActivity.EXTRA_SHARED, false)
                ? View.VISIBLE : View.GONE);
        binding.scRetry.setOnClickListener(v -> openLink(selected));
        downloadAction = new com.example.nghenhac.ui.download.OnlineDownloadAction(this, binding.onlineActions.getRoot(),
                () -> com.example.nghenhac.ui.library.SavedLinks.choose(this, "SOUNDCLOUD",
                        currentTrackLink == null ? selected : currentTrackLink),
                () -> com.example.nghenhac.ui.download.DownloadUi.share(this, currentTrackLink == null ? selected : currentTrackLink));
        downloadAction.verifySoundCloudIdentity(this::verifyDownloadIdentity);
        binding.scToolbar.getMenu().add(R.string.sc_external).setOnMenuItemClickListener(item -> {
            String destination = currentTrackLink != null ? currentTrackLink : selected;
            if (destination == null) return false;
            Ui.openExternal(this, Uri.parse(destination));
            return true;
        });
        binding.scToggle.setOnClickListener(v -> command("toggle", 0));
        binding.scPrevious.setOnClickListener(v -> command("prev", 0));
        binding.scNext.setOnClickListener(v -> command("next", 0));
        rows = new PlaylistRows();
        binding.scPlaylistList.setLayoutManager(new LinearLayoutManager(this));
        binding.scPlaylistList.setAdapter(rows);
        binding.scPlaylist.setOnClickListener(v -> showPlaylist(binding.scPlaylistList.getVisibility() != View.VISIBLE));
        binding.scSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar seek) { scrubbing = true; }
            @Override public void onStopTrackingTouch(SeekBar seek) {
                scrubbing = false;
                command("seek", seek.getProgress());
            }
            @Override public void onProgressChanged(SeekBar seek, int progress, boolean user) {}
        });
        String link = SoundCloudLink.canonical(getIntent().getStringExtra(SoundCloudDiscoveryActivity.EXTRA_LINK));
        if (link == null) { finish(); return; }
        openLink(link);
        if (saved != null) {
            restorePosition = saved.getInt("position");
            restoreIndex = saved.getInt("index");
            restoreTrackLink = SoundCloudLink.canonical(saved.getString("trackLink"));
            playlistExpanded = saved.getBoolean("playlistExpanded");
        }
    }

    private void showPlaylist(boolean visible) {
        playlistExpanded = visible;
        renderPlaylist();
        if (visible && playbackIndex < tracks.length()) binding.scPlaylistList.scrollToPosition(playbackIndex);
    }

    private void renderPlaylist() {
        boolean available = tracks.length() > 1;
        int visible = available ? View.VISIBLE : View.GONE;
        binding.scPlaylistTitle.setVisibility(visible);
        binding.scPlaylistPosition.setVisibility(visible);
        binding.scPlaylist.setVisibility(visible);
        binding.scPlaylistList.setVisibility(available && playlistExpanded ? View.VISIBLE : View.GONE);
        binding.scPlaylist.setText(playlistExpanded ? R.string.sc_close_playlist : R.string.sc_playlist);
        if (available && embed != null) {
            binding.scPlaylistTitle.setText(embed.title());
            binding.scPlaylistPosition.setText(getString(R.string.sc_playlist_position_label, playbackIndex + 1,
                    Math.max(tracks.length(), playlistTotal)));
        }
    }

    private void openLink(String input) {
        int request = ++generation;
        if (lookup != null) lookup.cancel(true);
        unmount();
        embed = null;
        failed = false;
        lastPosition = restorePosition = playbackIndex = restoreIndex = 0;
        restoreTrackLink = null;
        playlistExpanded = false;
        metadata("", "");
        binding.scRetry.setVisibility(View.GONE);
        selected = SoundCloudLink.canonical(input);
        if (selected == null) {
            status(R.string.sc_bad_link);
            return;
        }
        if (template == null) {
            status(R.string.sc_error);
            return;
        }
        status(R.string.sc_loading);
        String link = selected;
        lookup = worker.submit(() -> {
            try {
                var result = client.load(link);
                runOnUiThread(() -> {
                    if (request != generation || isDestroyed()) return;
                    embed = result;
                    metadata(result.title(), result.artist());
                    Log.i(TAG, "oEmbed OK");
                    mount();
                });
            } catch (SoundCloudEmbedClient.Unavailable error) {
                runOnUiThread(() -> checkFailure(request, R.string.sc_unavailable));
            } catch (IOException | JSONException error) {
                runOnUiThread(() -> checkFailure(request, R.string.sc_error));
            }
        });
    }

    private void checkFailure(int request, int message) {
        if (request == generation && !isDestroyed()) showFailure(message);
    }

    private void mount() {
        if (!resumed || widget != null || embed == null || failed) return;
        sourceToken=nativePlayback.enterEmbeddedPlayback(this,
            com.example.nghenhac.playback.nativeaudio.PlaybackOwnership.Source.SOUNDCLOUD,this::unmount);
        nativePlayback.publishOnline(this,sourceToken,new com.example.nghenhac.playback.nativeaudio.OnlinePlaybackState(
            com.example.nghenhac.playback.nativeaudio.PlaybackOwnership.Source.SOUNDCLOUD,sourceToken,selected,"","","",-1,-1,
            com.example.nghenhac.playback.nativeaudio.OnlinePlaybackState.Status.LOADING,false,false,false));
        status(R.string.sc_loading);
        var web = new WebView(this);
        widget = web;
        var settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        // A tap anywhere in the host UI should allow commands sent via the Widget API.
        settings.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri destination = request.getUrl();
                return request.isForMainFrame() || !"https".equals(destination.getScheme())
                        || !"w.soundcloud.com".equals(destination.getHost());
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (view == widget && PAGE.equals(url)) {
                    web.evaluateJavascript("start(" + JSONObject.quote(embed.playerUrl()) + "," + restoreIndex + ")", null);
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onReceivedTitle(WebView view, String title) {
                // This WebView loads one app-owned document and blocks main-frame navigation.
                if (view == widget && title != null && title.startsWith(MESSAGE)) {
                    try {
                        if(nativePlayback.activeSource()==com.example.nghenhac.playback.nativeaudio.PlaybackOwnership.Source.SOUNDCLOUD){
                        render(new JSONObject(title.substring(MESSAGE.length())));
                    }
                    } catch (JSONException ignored) {
                        // No action for a malformed or truncated title.
                    }
                }
            }
        });
        binding.scHost.addView(web, new android.widget.FrameLayout.LayoutParams(-1, -1));
        binding.scHost.setVisibility(View.VISIBLE);
        web.loadDataWithBaseURL(PAGE, template, "text/html", "UTF-8", null);
        binding.scHost.postDelayed(() -> {
            if (widget == web && !ready) showFailure(R.string.sc_error);
        }, 18_000);
    }

    private void command(String action, int value) {
        if (ready && widget != null) {
            boolean selecting = action.equals("next") || action.equals("prev") || action.equals("skip");
            if ((selecting || (paused && action.equals("toggle"))) && !binding.scHost.getGlobalVisibleRect(new Rect())) {
                binding.getRoot().scrollTo(0, 0);
                if (!binding.scHost.getGlobalVisibleRect(new Rect())) return;
            }
            if (selecting) {
                invalidateDownloadIdentity();
                currentTrackLink=null;
                downloadAction.update(null);
                restorePosition = 0;
                restoreTrackLink = null;
            }
            widget.evaluateJavascript("command(" + JSONObject.quote(action) + "," + value + ")", null);
        }
    }

    private void pauseIfOffscreen() {
        if (!paused && !binding.scHost.getGlobalVisibleRect(new Rect())) command("pause", 0);
    }

    private void readPlaylist() {
        var current = widget;
        if (current == null) return;
        current.evaluateJavascript("playlist()", output -> {
            if (current != widget || output == null) return;
            try {
                Object json = new JSONTokener(output).nextValue();
                if (!(json instanceof String)) return;
                replaceTracks(new JSONArray((String) json));
                showPlaylist(playlistExpanded);
                Log.i(TAG, "playlist rows=" + tracks.length());
            } catch (JSONException ignored) {
                // Playback still works through the visible Widget.
            }
        });
    }

    private void replaceTracks(JSONArray next) {
        int previousCount = tracks.length();
        tracks = next;
        if (previousCount > 0) rows.notifyItemRangeRemoved(0, previousCount);
        if (next.length() > 0) rows.notifyItemRangeInserted(0, next.length());
    }

    private void invalidateDownloadIdentity(){
        downloadIdentityRequest++;
        var pending=downloadIdentityResult;downloadIdentityResult=null;
        if(pending!=null)pending.accept(false);
    }
    private void verifyDownloadIdentity(String expected,java.util.function.Consumer<Boolean> done){
        invalidateDownloadIdentity();
        var current=widget;
        if(!ready || current==null || !expected.equals(currentTrackLink)){done.accept(false);return;}
        int token=++downloadIdentityRequest;
        downloadIdentityResult=done;
        current.evaluateJavascript("captureDownloadIdentity("+token+")",null);
        current.postDelayed(()->{
            if(token==downloadIdentityRequest && downloadIdentityResult!=null)invalidateDownloadIdentity();
        },5000);
    }
    private void render(JSONObject state) {
        String event = state.optString("event");
        if("DOWNLOAD_IDENTITY".equals(event)){
            if(state.optInt("request")==downloadIdentityRequest && downloadIdentityResult!=null){
                var done=downloadIdentityResult;downloadIdentityResult=null;
                String link=SoundCloudLink.canonical(state.optString("permalink"));
                done.accept(ready && currentTrackLink!=null && currentTrackLink.equals(link));
            }
            return;
        }
        int position = Math.max(0, state.optInt("position"));
        int duration = Math.max(0, state.optInt("duration"));
        boolean verified = state.optBoolean("verified");
        if(!verified){currentTrackLink=null;downloadAction.update(null);}
        int index = verified ? Math.max(0, state.optInt("index")) : playbackIndex;
        int total = Math.max(0, state.optInt("total"));
        int oldTotal = playlistTotal;
        playlistTotal = total;
        paused = state.optBoolean("paused", true);
        String policy = state.optString("policy");
        boolean preview = verified ? "SNIP".equals(policy) : previewTrack;
        if (index != playbackIndex) {
            currentTrackLink = null;
            downloadAction.update(null);
            int previous = playbackIndex;
            playbackIndex = index;
            previewEnded = false;
            if (previous < tracks.length()) rows.notifyItemChanged(previous);
            if (index < tracks.length()) {
                rows.notifyItemChanged(index);
                if (binding.scPlaylistList.isShown()) binding.scPlaylistList.scrollToPosition(index);
            }
            renderPlaylist();
        } else if (total != oldTotal) {
            renderPlaylist();
        }
        previewTrack = preview;
        if (verified) {
            currentTrackLink = SoundCloudLink.canonical(state.optString("permalink"));
            downloadAction.update(currentTrackLink == null ? null : "SOUNDCLOUD:" + currentTrackLink);
            if (restorePosition == 0) lastPosition = position;
        }
        switch (event) {
            case "ERROR":
                showFailure(R.string.sc_widget_error);
                return;
            case "READY": ready = true; status(R.string.sc_ready); break;
            case "PLAY":
                hasPlayed = true;
                previewEnded = false;
                lastLoggedSecond = -3;
                status(R.string.sc_playing);
                if (restorePosition > 0) {
                    int savedPosition = restorePosition;
                    restorePosition = 0;
                    if (canRestore(index, policy) && savedPosition < duration) command("seek", savedPosition);
                    restoreTrackLink = null;
                }
                pauseIfOffscreen();
                break;
            case "PAUSE": status(R.string.sc_stopped); break;
            case "PLAYLIST": readPlaylist(); break;
            case "SEEK": lastLoggedSecond = position / 1000 - 3; break;
            case "FINISH":
                if (position > 0 && duration - position >= 10_000) earlyFinishIndex = index;
                previewEnded = preview;
                previewEndPosition = position;
                status(preview ? R.string.sc_preview_finished : R.string.sc_finished);
                break;
            case "PLAY_PROGRESS":
                if (position / 1000 >= lastLoggedSecond + 3) {
                    lastLoggedSecond = position / 1000;
                    record(event, index, total, position, duration, state);
                }
                break;
            case "STATE": break;
            default: break;
        }
        if (!event.equals("STATE") && !event.equals("PLAY_PROGRESS")) {
            record(event, index, total, position, duration, state);
        }
        if (!ready) return;
        var observedStatus="ERROR".equals(event)?com.example.nghenhac.playback.nativeaudio.OnlinePlaybackState.Status.ERROR:
            "FINISH".equals(event)?com.example.nghenhac.playback.nativeaudio.OnlinePlaybackState.Status.ENDED:
            !verified?com.example.nghenhac.playback.nativeaudio.OnlinePlaybackState.Status.LOADING:
            paused?com.example.nghenhac.playback.nativeaudio.OnlinePlaybackState.Status.PAUSED:
            com.example.nghenhac.playback.nativeaudio.OnlinePlaybackState.Status.PLAYING;
        nativePlayback.publishOnline(this,sourceToken,new com.example.nghenhac.playback.nativeaudio.OnlinePlaybackState(
            com.example.nghenhac.playback.nativeaudio.PlaybackOwnership.Source.SOUNDCLOUD,sourceToken,currentTrackLink,
            state.optString("title"),state.optString("artist"),null,verified?position:-1,verified?duration:-1,
            observedStatus,verified && !preview && duration>0,index>0,index+1<total));
        String title = state.optString("title");
        if (!title.isEmpty()) metadata(title, state.optString("artist"));
        boolean limited = index == earlyFinishIndex;
        binding.scPreview.setVisibility(preview || limited ? View.VISIBLE : View.GONE);
        binding.scPreview.setText(preview ? R.string.sc_preview_notice : R.string.sc_limited);
        binding.scControls.setVisibility(View.VISIBLE);
        binding.scPrevious.setVisibility(total > 1 ? View.VISIBLE : View.GONE);
        binding.scNext.setVisibility(total > 1 ? View.VISIBLE : View.GONE);
        binding.scPrevious.setEnabled(index > 0);
        binding.scNext.setEnabled(index + 1 < total);
        if (previewEnded && paused) status(R.string.sc_preview_finished);
        Ui.text(binding.scToggle,getString(paused?R.string.play:R.string.pause));
        binding.scSeek.setVisibility(preview ? View.GONE : View.VISIBLE);
        binding.scSeek.setEnabled(verified && hasPlayed && duration > 0);
        binding.scSeek.setMax(duration);
        if (!scrubbing) binding.scSeek.setProgress(Math.min(position, duration));
        if (preview) Ui.text(binding.scTime,Ui.time(this, previewEnded ? previewEndPosition : position));
        else if (restorePosition > 0 && !hasPlayed && verified && canRestore(index, policy)) Ui.text(binding.scTime,
                getString(R.string.sc_resume_position, Ui.time(this, restorePosition)));
        else Ui.text(binding.scTime,getString(R.string.sc_elapsed, Ui.time(this, position), Ui.time(this, duration)));
    }

    private boolean canRestore(int index, String policy) {
        return index == restoreIndex && restoreTrackLink != null && restoreTrackLink.equals(currentTrackLink)
                && ("ALLOW".equals(policy) || "MONETIZE".equals(policy));
    }

    private void record(String event, int index, int total, int position, int duration, JSONObject data) {
        Log.i(TAG, event + " index=" + index + " total=" + total + " position=" + position
                + " duration=" + duration + " published=" + Math.max(0, data.optInt("published"))
                + " previewFlag=" + "SNIP".equals(data.optString("policy")));
    }

    private void metadata(String title, String artist) {
        if (!binding.scMetadata.getText().toString().equals(title)) binding.scMetadata.setText(title);
        if (!binding.scArtist.getText().toString().equals(artist)) binding.scArtist.setText(artist);
        binding.scArtist.setVisibility(artist.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void status(int message) {
        if (!binding.scStatus.getText().equals(getString(message))) binding.scStatus.setText(message);
        binding.scLoadingBar.setVisibility(message == R.string.sc_loading ? View.VISIBLE : View.GONE);
    }

    private void showFailure(int message) {
        failed = true;
        unmount();
        status(message);
        binding.scRetry.setVisibility(View.VISIBLE);
        Log.i(TAG, "failed");
    }

    private void unmount() {
        invalidateDownloadIdentity();
        var old = widget;
        widget = null;
        ready = false;
        hasPlayed = false;
        scrubbing = false;
        paused = true;
        currentTrackLink = null;
        if (downloadAction != null) downloadAction.update(null);
        earlyFinishIndex = -1;
        previewEnded = false;
        previewTrack = false;
        playlistTotal = 0;
        replaceTracks(new JSONArray());
        renderPlaylist();
        binding.scPreview.setVisibility(View.GONE);
        binding.scControls.setVisibility(View.GONE);
        binding.scHost.setVisibility(View.GONE);
        if (old != null) {
            old.onPause();
            old.stopLoading();
            binding.scHost.removeView(old);
            old.destroy();
            Log.i(TAG, "widget unmounted");
        }
        nativePlayback.leaveEmbeddedPlayback(this);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        mount();
    }

    @Override protected void onPause() {
        resumed = false;
        if (hasPlayed) {
            restorePosition = previewTrack || playbackIndex == earlyFinishIndex || currentTrackLink == null
                    ? 0 : lastPosition;
            restoreIndex = playbackIndex;
            restoreTrackLink = currentTrackLink;
        }
        unmount();
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        int position = hasPlayed ? (previewTrack || playbackIndex == earlyFinishIndex || currentTrackLink == null
                ? 0 : lastPosition) : restorePosition;
        state.putInt("position", position);
        state.putInt("index", hasPlayed ? playbackIndex : restoreIndex);
        state.putString("trackLink", hasPlayed ? currentTrackLink : restoreTrackLink);
        state.putBoolean("playlistExpanded", playlistExpanded);
        super.onSaveInstanceState(state);
    }

    @Override protected void onDestroy() {
        generation++;
        if (lookup != null) lookup.cancel(true);
        worker.shutdownNow();
        super.onDestroy();
    }

    private final class PlaylistRows extends RecyclerView.Adapter<PlaylistRow> {
        @NonNull @Override public PlaylistRow onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new PlaylistRow(RowSoundCloudCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override public void onBindViewHolder(@NonNull PlaylistRow holder, int position) {
            var item = tracks.optJSONArray(position);
            String title = item == null ? "" : item.optString(0);
            String artist = item == null ? "" : item.optString(1);
            String policy = item == null ? "" : item.optString(2);
            boolean available = !title.isEmpty() && !"BLOCK".equals(policy);
            holder.row.scCardTitle.setText(getString(R.string.sc_playlist_number, position + 1,
                    title.isEmpty() ? getString(R.string.sc_playlist_missing) : title));
            boolean current = position == playbackIndex;
            holder.row.scCardTitle.setTextColor(getColor(current ? R.color.ds_primary : R.color.ds_ink));
            holder.row.getRoot().setCheckable(true);
            holder.row.getRoot().setChecked(current);
            String caption = current ? getString(R.string.sc_playlist_current) : "";
            if (!artist.isEmpty()) caption = current ? getString(R.string.sc_catalog_caption, artist, caption) : artist;
            int label = !available ? R.string.sc_playlist_blocked_item
                    : "SNIP".equals(policy) ? R.string.sc_playlist_preview_item : 0;
            if (label != 0) caption = caption.isEmpty() ? getString(label)
                    : getString(R.string.sc_catalog_caption, caption, getString(label));
            holder.row.scCardSubtitle.setText(caption);
            holder.row.scCardSubtitle.setVisibility(caption.isEmpty() ? View.GONE : View.VISIBLE);
            holder.row.getRoot().setOnClickListener(available ? v -> command("skip", position) : null);
            holder.row.getRoot().setEnabled(available);
        }

        @Override public int getItemCount() { return tracks.length(); }
    }

    private static final class PlaylistRow extends RecyclerView.ViewHolder {
        final RowSoundCloudCardBinding row;
        PlaylistRow(RowSoundCloudCardBinding row) { super(row.getRoot()); this.row = row; }
    }
}
