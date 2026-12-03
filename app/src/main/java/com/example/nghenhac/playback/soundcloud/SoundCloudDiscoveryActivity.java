package com.example.nghenhac.playback.soundcloud;

import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;
import com.example.nghenhac.databinding.ActivitySoundCloudDiscoveryBinding;
import com.example.nghenhac.databinding.RowSoundCloudCardBinding;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.chip.Chip;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public final class SoundCloudDiscoveryActivity extends AppCompatActivity {
    static final String EXTRA_LINK = "com.example.nghenhac.soundcloud.LINK";
    static final String EXTRA_SHARED = "com.example.nghenhac.soundcloud.SHARED";
    private static final String[] GROUPS = {"", "viet", "world", "edm", "remix", "lofi", "chill", "indie", "playlists"};
    private static final int[] LABELS = {R.string.sc_group_all, R.string.sc_group_viet, R.string.sc_group_world,
            R.string.sc_group_edm, R.string.sc_group_remix, R.string.sc_group_lofi, R.string.sc_group_chill,
            R.string.sc_group_indie, R.string.sc_group_playlists};

    private ActivitySoundCloudDiscoveryBinding binding;
    private List<SoundCloudCatalog.Entry> catalog;
    private Cards cards;
    private int category;
    private int linkRequest;
    private final java.util.concurrent.ExecutorService linkResolver = Executors.newSingleThreadExecutor();

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        EdgeToEdge.enable(this);
        binding = ActivitySoundCloudDiscoveryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.getRoot().setFocusableInTouchMode(true);
        binding.getRoot().requestFocus();
        binding.scDiscoveryToolbar.setNavigationOnClickListener(v -> finish());
        binding.scToggleLink.setOnClickListener(v -> showLink(binding.scLinkPanel.getVisibility() != View.VISIBLE));
        binding.scPaste.setOnClickListener(v -> paste());
        binding.scDiscoveryOpen.setOnClickListener(v -> submitLink(binding.scDiscoveryLink.getText()));
        binding.scDiscoveryLink.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_GO) return false;
            submitLink(binding.scDiscoveryLink.getText());
            return true;
        });
        binding.scDiscoveryToolbar.getMenu().add(R.string.sc_search_source).setOnMenuItemClickListener(item -> {
            String query = binding.scCatalogQuery.getText().toString().trim();
            Uri.Builder search = Uri.parse("https://soundcloud.com/search").buildUpon();
            if (!query.isEmpty()) search.appendQueryParameter("q", query);
            Ui.openExternal(this, search.build());
            return true;
        });
        cards = new Cards();
        binding.scCatalogList.setLayoutManager(new LinearLayoutManager(this));
        binding.scCatalogList.setAdapter(cards);
        catalog = readCatalog();
        if (saved != null) {
            category = saved.getInt("category");
            showLink(saved.getBoolean("linkPanel"));
        }
        showCategories();
        binding.scCatalogQuery.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        filter();
        if (saved == null) handleLink(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleLink(intent);
    }

    private void handleLink(Intent intent) {
        String link = SoundCloudLink.accepted(intent.getStringExtra(EXTRA_LINK));
        if (link == null) return;
        showLink(true);
        binding.scDiscoveryLink.setText(link);
        if (BuildConfig.DEBUG) submitLink(link, true);
    }

    private void paste() {
        linkRequest++;
        binding.scDiscoveryLinkField.setHelperText(null);
        var clipboard = getSystemService(ClipboardManager.class);
        var clip = clipboard == null ? null : clipboard.getPrimaryClip();
        CharSequence text = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).getText();
        String link = SoundCloudLink.fromSharedText(text);
        if (link == null) {
            binding.scDiscoveryLinkField.setError(getString(R.string.sc_bad_link));
        } else {
            binding.scDiscoveryLink.setText(link);
            binding.scDiscoveryLinkField.setError(null);
        }
    }

    private void submitLink(CharSequence input) {
        submitLink(input, false);
    }

    private void submitLink(CharSequence input, boolean shared) {
        String link = input == null ? null : SoundCloudLink.accepted(input.toString());
        int request = ++linkRequest;
        binding.scDiscoveryLinkField.setHelperText(null);
        if (link == null) {
            binding.scDiscoveryLinkField.setError(getString(R.string.sc_bad_link));
            return;
        }
        binding.scDiscoveryLinkField.setError(null);
        binding.scDiscoveryLink.setText(link);
        String canonical = SoundCloudLink.canonical(link);
        if (canonical != null) {
            open(canonical, shared);
            return;
        }
        binding.scDiscoveryLinkField.setHelperText(getString(R.string.sc_resolving_link));
        linkResolver.execute(() -> {
            String resolved;
            try {
                resolved = SoundCloudLink.resolve(link);
            } catch (IOException failure) {
                resolved = null;
            }
            String destination = resolved;
            runOnUiThread(() -> {
                if (request != linkRequest || isFinishing() || isDestroyed()) return;
                binding.scDiscoveryLinkField.setHelperText(null);
                if (!link.equals(binding.scDiscoveryLink.getText().toString())) return;
                if (destination == null) {
                    binding.scDiscoveryLinkField.setError(getString(R.string.sc_short_failed));
                    return;
                }
                binding.scDiscoveryLink.setText(destination);
                if (getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) open(destination, shared);
            });
        });
    }

    private void open(String link, boolean shared) {
        linkRequest++;
        binding.scDiscoveryLinkField.setHelperText(null);
        openPublicLink(this, link, shared);
    }

    public static void openPublicLink(AppCompatActivity activity, String permalink, boolean shared) {
        openPublicLink(activity, permalink, shared, null, 0);
    }

    /**
     * TASK15 hybrid order: downloaded file (local-first) → native AAC HLS stream (queue of supported tracks)
     * → foreground Widget only when native is unavailable in this build or the user chooses it after a refusal.
     */
    public static void openPublicLink(AppCompatActivity activity, String permalink, boolean shared,
                                      List<SoundCloudNativeLauncher.Entry> queue, int start) {
        String canonical = SoundCloudLink.canonical(permalink);
        if (canonical == null) return;
        Ui.cancelTrackOpening(activity);
        var identity = SoundCloudIdentity.key(canonical);
        if (identity == null) { openOnlineOnly(activity, canonical, shared); return; } // playlist / set: Widget
        String link = identity.id;
        // TASK15A/15B.1: a downloaded file of THIS identity (verified source, then uploader original) plays first.
        String[] keys = SoundCloudIdentity.downloadKeys(identity);
        Ui.openLocalFirst(activity,keys[0],()->Ui.openLocalFirst(activity,keys[1],
                ()->openOnline(activity,link,shared,queue,start)));
    }

    private static void openOnline(AppCompatActivity activity, String link, boolean shared,
                                   List<SoundCloudNativeLauncher.Entry> queue, int start) {
        var network = activity.getSystemService(android.net.ConnectivityManager.class);
        if (network != null && network.getActiveNetwork() == null) {
            android.widget.Toast.makeText(activity, R.string.soundcloud_stream_network,
                    android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        Runnable widget = () -> openOnlineOnly(activity, link, shared);
        if (SoundCloudStream.trackPermalink(link) != null) {
            List<SoundCloudNativeLauncher.Entry> entries = queue != null ? queue
                    : List.of(new SoundCloudNativeLauncher.Entry(link, null, null, null));
            int index = queue != null ? start : 0;
            if (index >= 0 && index < entries.size()
                    && link.equals(SoundCloudIdentity.permalink(entries.get(index).permalink()))
                    && SoundCloudNativeLauncher.play(activity, entries, index, widget)) return;
        }
        widget.run();
    }
    private static void openOnlineOnly(AppCompatActivity activity,String link,boolean shared){
        if (BuildConfig.DEBUG) {
            activity.startActivity(new Intent().setClassName(activity,
                    "com.example.nghenhac.playback.soundcloud.SoundCloudPlayerActivity")
                    .putExtra(EXTRA_LINK, link).putExtra(EXTRA_SHARED, shared));
        } else {
            Ui.openExternal(activity, Uri.parse(link));
        }
    }

    private void showLink(boolean visible) {
        boolean opening = visible && binding.scLinkPanel.getVisibility() != View.VISIBLE;
        binding.scLinkPanel.animate().cancel();
        binding.scLinkPanel.setAlpha(1f);
        binding.scLinkPanel.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (opening && Ui.motionsEnabled()) {
            binding.scLinkPanel.setAlpha(0f);
            binding.scLinkPanel.animate().alpha(1f).setDuration(140).start();
        }
        binding.scToggleLink.setSelected(visible);
    }

    private List<SoundCloudCatalog.Entry> readCatalog() {
        try (var input = getAssets().open("soundcloud-catalog.json"); var output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            for (int n; (n = input.read(buffer)) != -1;) output.write(buffer, 0, n);
            return SoundCloudCatalog.parse(output.toString("UTF-8"));
        } catch (IOException | JSONException failure) {
            return null;
        }
    }

    private void showCategories() {
        for (int i = 0; i < GROUPS.length; i++) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setTag(i);
            chip.setText(LABELS[i]);
            chip.setCheckable(true);
            binding.scCategories.addView(chip);
            if (i == category) chip.setChecked(true);
        }
        binding.scCategories.setOnCheckedStateChangeListener((group, checked) -> {
            if (checked.isEmpty()) return;
            category = (int) group.findViewById(checked.get(0)).getTag();
            filter();
        });
    }

    private void filter() {
        if (catalog == null) {
            binding.scCatalogStatus.setText(R.string.sc_catalog_error);
            return;
        }
        String query = binding.scCatalogQuery.getText().toString();
        var matched = new ArrayList<SoundCloudCatalog.Entry>();
        for (var entry : catalog) {
            if (category != 0 && !entry.tags().contains(GROUPS[category])) continue;
            StringBuilder keywords = new StringBuilder(entry.title()).append(' ').append(entry.artist());
            for (int i = 1; i < GROUPS.length; i++) {
                if (entry.tags().contains(GROUPS[i])) keywords.append(' ').append(getString(LABELS[i])).append(' ').append(GROUPS[i]);
            }
            if (entry.tags().contains("viet")) keywords.append(" Việt Nam");
            if (SoundCloudCatalog.matches(keywords.toString(), query)) matched.add(entry);
        }
        cards.submitList(matched, () -> binding.scCatalogList.scrollToPosition(0));
        if (matched.isEmpty()) binding.scCatalogStatus.setText(R.string.sc_no_results);
        else binding.scCatalogStatus.setText(getResources().getQuantityString(
                R.plurals.sc_catalog_count, matched.size(), matched.size()));
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle out) {
        out.putInt("category", category);
        out.putBoolean("linkPanel", binding.scLinkPanel.getVisibility() == View.VISIBLE);
        super.onSaveInstanceState(out);
    }

    @Override protected void onDestroy() {
        linkRequest++;
        linkResolver.shutdownNow();
        super.onDestroy();
    }

    private final class Cards extends ListAdapter<SoundCloudCatalog.Entry, Card> {
        Cards() {
            super(new DiffUtil.ItemCallback<>() {
                @Override public boolean areItemsTheSame(@NonNull SoundCloudCatalog.Entry first,
                                                         @NonNull SoundCloudCatalog.Entry second) {
                    return first.url().equals(second.url());
                }

                @Override public boolean areContentsTheSame(@NonNull SoundCloudCatalog.Entry first,
                                                            @NonNull SoundCloudCatalog.Entry second) {
                    return first.equals(second);
                }
            });
        }

        @NonNull @Override public Card onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Card(RowSoundCloudCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override public void onBindViewHolder(@NonNull Card holder, int position) {
            var entry = getItem(position);
            int status = switch (entry.status()) {
                case "full" -> R.string.sc_catalog_full;
                case "preview" -> R.string.sc_catalog_preview;
                default -> R.string.sc_catalog_unknown;
            };
            holder.row.scCardTitle.setText(entry.title());
            holder.row.scCardSubtitle.setText(entry.playlist() ? getString(R.string.sc_catalog_caption_playlist, entry.artist())
                    : getString(R.string.sc_catalog_caption, entry.artist(), getString(status)));
            holder.row.getRoot().setOnClickListener(v -> open(entry.url(), false));
        }
    }

    private static final class Card extends RecyclerView.ViewHolder {
        final RowSoundCloudCardBinding row;
        Card(RowSoundCloudCardBinding row) { super(row.getRoot()); this.row = row; }
    }
}
