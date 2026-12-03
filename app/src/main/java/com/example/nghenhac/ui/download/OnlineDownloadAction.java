package com.example.nghenhac.ui.download;

import android.view.View;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.DownloadSourceResolver;
import com.example.nghenhac.data.download.DownloadTask;
import com.example.nghenhac.databinding.PlayerDownloadActionsBinding;
import com.google.android.material.snackbar.Snackbar;

import java.util.Objects;

public final class OnlineDownloadAction {
    private final AppCompatActivity host;
    private final PlayerDownloadActionsBinding binding;
    private final MusicApplication app;
    private String key;
    private DownloadSourceResolver.Source source;
    private DownloadTask task;
    private DownloadSourceResolver.Capability capability;
    private com.google.android.material.bottomsheet.BottomSheetDialog confirmation;
    private int request;
    private long selectionGeneration;
    private int identityCheck;
    private boolean resolving;
    private java.util.function.BiConsumer<String,java.util.function.Consumer<Boolean>> soundcloudIdentity;
    public void verifySoundCloudIdentity(java.util.function.BiConsumer<String,java.util.function.Consumer<Boolean>> verifier){
        soundcloudIdentity=verifier;
    }
    private java.util.function.BiConsumer<String,java.util.function.Consumer<Boolean>> youtubeIdentity;
    public void verifyYouTubeIdentity(java.util.function.BiConsumer<String,java.util.function.Consumer<Boolean>> verifier){
        youtubeIdentity=verifier;
    }

    public OnlineDownloadAction(AppCompatActivity host, View root, Runnable save, Runnable share) {
        this.host = host;
        app = MusicApplication.from(host);
        binding = PlayerDownloadActionsBinding.bind(root);
        binding.bookmark.setOnClickListener(v -> save.run());
        binding.share.setOnClickListener(v -> share.run());
        binding.download.setOnClickListener(v -> action());
        app.downloads.tasks().observe(host, rows -> {
            if (key!=null && !resolving) check();
        });
        host.getLifecycle().addObserver(new androidx.lifecycle.DefaultLifecycleObserver(){
            @Override public void onStart(androidx.lifecycle.LifecycleOwner owner){
                app.downloads.reconcileFiles();
                if(key!=null && !resolving)check();
            }
            @Override public void onStop(androidx.lifecycle.LifecycleOwner owner){
                identityCheck++;request++;resolving=false;
                if(confirmation!=null){confirmation.dismiss();confirmation=null;}
            }
        });
        render(DownloadSourceResolver.Capability.UNAVAILABLE);
    }

    public void update(String nextKey) {
        if (Objects.equals(key, nextKey)) return;
        if (confirmation != null) { confirmation.dismiss(); confirmation = null; }
        request++;selectionGeneration++;identityCheck++;resolving=false;
        key = nextKey;
        task = null;
        source = null; // directSoundCloud() depends on the current selection's source only
        if(onlineIdentity()){
            // TASK15A: a verified licensed mapping wins over the SoundCloud original (login-gated) resolver.
            source=directYouTube()?null:directSoundCloud()?verifiedSoundCloud(nextKey):app.downloads.resolver.resolve(nextKey);
            render(DownloadSourceResolver.Capability.CHECKING);check();return;
        }
        source = nextKey == null ? null : app.downloads.resolver.resolve(nextKey);
        if (source == null) render(nextKey == null ? DownloadSourceResolver.Capability.UNAVAILABLE
                : DownloadSourceResolver.Capability.AUTHORIZATION_REQUIRED);
        else {
            render(DownloadSourceResolver.Capability.CHECKING);
            check();
        }
    }

    private String lookupKey(){
        if(key!=null && key.startsWith("YOUTUBE:"))return com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor.PREFIX+key.substring(8);
        if(key!=null && key.startsWith("SOUNDCLOUD:"))return com.example.nghenhac.data.download.resolver.SoundCloudDownloadRequest.fromSourceKey(key,selectionGeneration).directKey();
        return source==null?null:source.key();
    }
    private boolean onlineIdentity(){
        return key!=null && (key.startsWith("YOUTUBE:") || key.startsWith("SOUNDCLOUD:"));
    }
    private void resolveCurrent(java.util.function.Consumer<DownloadTask> done){
        String lookup=lookupKey();
        var fallback=source;
        app.downloads.resolve(lookup,result->{
            if(result==null && fallback!=null && !fallback.key().equals(lookup))app.downloads.resolve(fallback.key(),done);
            else done.accept(result);
        });
    }
    private void renderCurrent(){
        render(task!=null && DownloadTask.COMPLETED.equals(task.state)?DownloadSourceResolver.Capability.ALREADY_DOWNLOADED:
            task!=null && task.pending() || directYouTube() || directSoundCloud() || source!=null?
                DownloadSourceResolver.Capability.AVAILABLE:DownloadSourceResolver.Capability.AUTHORIZATION_REQUIRED);
    }
    private void check() {
        if(lookupKey()==null)return;
        int expected=++request;
        resolveCurrent(result->{
            if(expected!=request || host.isDestroyed() || resolving)return;
            task=result;renderCurrent();
        });
    }

    private void render(DownloadSourceResolver.Capability state) {
        capability = state;
        boolean active = task != null && task.pending();
        int label = switch (state) {
            case AVAILABLE -> active ? DownloadUi.state(task.state)
                    : task!=null && DownloadTask.FAILED.equals(task.state)?R.string.download_state_failed:R.string.download_mp3;
            case ALREADY_DOWNLOADED -> R.string.download_done;
            case CHECKING -> R.string.download_checking;
            default -> R.string.download_unavailable;
        };
        if(directSoundCloud()){
            if(state==DownloadSourceResolver.Capability.CHECKING)label=R.string.sc_download_resolving;
            else if(state==DownloadSourceResolver.Capability.UNSUPPORTED
                    || (task!=null && DownloadTask.FAILED.equals(task.state)))label=R.string.sc_download_failed;
        }
        binding.download.setEnabled(!resolving && state!=DownloadSourceResolver.Capability.CHECKING);
        binding.download.setText(label);
        binding.download.setIconResource(state == DownloadSourceResolver.Capability.ALREADY_DOWNLOADED
                ? R.drawable.ic_download_done : R.drawable.ic_file_download);
        binding.download.setTextColor(host.getColor(state == DownloadSourceResolver.Capability.AVAILABLE
                || state == DownloadSourceResolver.Capability.ALREADY_DOWNLOADED ? R.color.ds_primary : R.color.ds_muted));
    }

    private boolean directYouTube(){
        return com.example.nghenhac.BuildConfig.DEBUG && com.example.nghenhac.BuildConfig.YOUTUBE_DIRECT_RESOLVER_ENABLED
            && key!=null && key.startsWith("YOUTUBE:");
    }
    private void directAction(){
        if(task!=null && DownloadTask.COMPLETED.equals(task.state)){OfflineMusicActivity.open(host,task.trackKey,false);return;}
        if(task!=null && task.pending()){DownloadManagerActivity.open(host);return;}
        var captured=com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest.fromSourceKey(key,selectionGeneration);
        int expected=++identityCheck;
        if(youtubeIdentity==null)return;
        resolving=true;render(DownloadSourceResolver.Capability.CHECKING);
        youtubeIdentity.accept(captured.videoId(),matches->{
            if(expected!=identityCheck || !captured.stillCurrent(key,selectionGeneration) || host.isDestroyed())return;
            if(!matches){resolving=false;render(DownloadSourceResolver.Capability.UNAVAILABLE);Snackbar.make(binding.getRoot(),R.string.download_track_unknown,Snackbar.LENGTH_LONG).show();return;}
            render(DownloadSourceResolver.Capability.CHECKING);
            android.util.Log.i("Task09C","DIRECT_BEGIN videoId="+captured.videoId()+" mappingFallback=false");
            new com.example.nghenhac.data.download.resolver.PythonMediaResolver(host).youtubeDirect(captured,
                ()->expected==identityCheck && captured.stillCurrent(key,selectionGeneration) && !host.isFinishing() && !host.isDestroyed()
                    && host.getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED),
                result->{
                    resolving=false;
                    var summary=result.toString();
                    try{var safe=new org.json.JSONObject(summary);safe.remove("descriptor");summary=safe.toString();}
                    catch(org.json.JSONException ignored){summary="invalid result";}
                    android.util.Log.i("Task09C","DIRECT_RESULT "+summary);
                    if("CANDIDATE".equals(result.optString("status"))){
                        try{
                            var descriptor=com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor.parse(captured,result);
                            source=app.downloads.resolver.registerYouTubeDirect(descriptor);
                            render(DownloadSourceResolver.Capability.AVAILABLE);
                            java.util.function.BooleanSupplier valid=()->expected==identityCheck && captured.stillCurrent(key,selectionGeneration)
                                && !host.isFinishing() && !host.isDestroyed()
                                && host.getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED);
                            confirmation=DownloadUi.confirm(host,source,valid);
                            return;
                        }catch(Exception invalid){
                            android.util.Log.i("Task09C","DESCRIPTOR_REJECTED "+invalid.getClass().getSimpleName());
                        }
                    }
                    render(DownloadSourceResolver.Capability.AUTHORIZATION_REQUIRED);
                    int reason=result.optString("code").contains("TIMEOUT")?R.string.download_error_timeout:R.string.download_error_source;
                    Snackbar.make(binding.getRoot(),reason,Snackbar.LENGTH_LONG).show();
                });
        });
    }
    private boolean directSoundCloud(){
        return com.example.nghenhac.BuildConfig.DEBUG && com.example.nghenhac.BuildConfig.SOUNDCLOUD_DIRECT_RESOLVER_ENABLED
            && key!=null && key.startsWith("SOUNDCLOUD:") && source==null;
    }
    private DownloadSourceResolver.Source verifiedSoundCloud(String sourceKey){
        return sourceKey==null || !sourceKey.startsWith("SOUNDCLOUD:")?null
            :app.downloads.resolver.soundCloudVerified(sourceKey.substring("SOUNDCLOUD:".length()));
    }
    private void soundcloudAction(){
        if(capability==DownloadSourceResolver.Capability.CHECKING)return;
        if(task!=null && DownloadTask.COMPLETED.equals(task.state)){OfflineMusicActivity.open(host,task.trackKey,false);return;}
        if(task!=null && task.pending()){DownloadManagerActivity.open(host);return;}
        final com.example.nghenhac.data.download.resolver.SoundCloudDownloadRequest captured;
        try{captured=com.example.nghenhac.data.download.resolver.SoundCloudDownloadRequest.fromSourceKey(key,selectionGeneration);}
        catch(IllegalArgumentException invalid){render(DownloadSourceResolver.Capability.UNAVAILABLE);return;}
        int expected=++identityCheck;
        if(soundcloudIdentity==null){render(DownloadSourceResolver.Capability.UNAVAILABLE);return;}
        resolving=true;render(DownloadSourceResolver.Capability.CHECKING);
        soundcloudIdentity.accept(captured.page(),matches->{
            if(expected!=identityCheck || !captured.stillCurrent(key,selectionGeneration) || host.isDestroyed())return;
            if(!matches){
                resolving=false;render(DownloadSourceResolver.Capability.UNAVAILABLE);
                Snackbar.make(binding.getRoot(),R.string.download_track_unknown,Snackbar.LENGTH_LONG).show();return;
            }
            android.util.Log.i("Task09D","SC_BEGIN page="+captured.page()+" generation="+captured.generation()+" mappingFallback=false");
            new com.example.nghenhac.data.download.resolver.PythonMediaResolver(host).soundcloudDirect(captured,
                ()->expected==identityCheck && captured.stillCurrent(key,selectionGeneration) && !host.isFinishing() && !host.isDestroyed()
                    && host.getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED),
                result->{
                    resolving=false;
                    try{var safe=new org.json.JSONObject(result.toString());safe.remove("descriptor");
                        android.util.Log.i("Task09D","SC_RESULT "+safe);}
                    catch(org.json.JSONException ignored){android.util.Log.i("Task09D","SC_RESULT invalid");}
                    if("CANDIDATE".equals(result.optString("status"))){
                        try{
                            var descriptor=com.example.nghenhac.data.download.resolver.SoundCloudDirectDescriptor.parse(captured,result);
                            source=app.downloads.resolver.registerSoundCloudDirect(descriptor);
                            render(DownloadSourceResolver.Capability.AVAILABLE);
                            confirmation=DownloadUi.confirm(host,source,()->expected==identityCheck
                                && captured.stillCurrent(key,selectionGeneration) && !host.isFinishing() && !host.isDestroyed()
                                && host.getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED));
                            return;
                        }catch(Exception invalid){android.util.Log.i("Task09D","SC_DESCRIPTOR_REJECTED "+invalid.getClass().getSimpleName());}
                    }
                    String code=result.optString("code");
                    int message=switch(code){
                        case "ORIGINAL_REQUIRES_AUTH"->R.string.sc_download_requires_auth;
                        case "UPLOADER_DOWNLOAD_DISABLED"->R.string.sc_download_disabled;
                        case "DOWNLOAD_LIMIT_REACHED"->R.string.sc_download_limit;
                        default->R.string.sc_download_source_unavailable;
                    };
                    boolean failed=code.equals("NETWORK_TIMEOUT") || code.equals("TIMEOUT")
                        || code.equals("EXTRACTOR_FAILED") || "RUNTIME".equals(result.optString("stage"));
                    render(failed?DownloadSourceResolver.Capability.UNSUPPORTED:DownloadSourceResolver.Capability.AUTHORIZATION_REQUIRED);
                    Snackbar.make(binding.getRoot(),message,Snackbar.LENGTH_LONG).show();
                });
        });
    }
    private void action() {
        if(resolving || capability==DownloadSourceResolver.Capability.CHECKING)return;
        String lookup=lookupKey();
        if(lookup==null){actionCurrent();return;}
        int expected=++request;
        render(DownloadSourceResolver.Capability.CHECKING);
        resolveCurrent(current->{
            if(expected!=request || host.isDestroyed())return;
            task=current;renderCurrent();actionCurrent();
        });
    }
    private void actionCurrent() {
        // Completed files stay usable even in the no-Python fallback or with no network/IFrame.
        if(task!=null && DownloadTask.COMPLETED.equals(task.state)){OfflineMusicActivity.open(host,task.trackKey,false);return;}
        if(task!=null && task.pending()){DownloadManagerActivity.open(host);return;}
        if(onlineIdentity() && !directYouTube() && !directSoundCloud() && source==null){
            Snackbar.make(binding.getRoot(),R.string.download_error_resolver,Snackbar.LENGTH_LONG).show();return;
        }
        if(directSoundCloud()){soundcloudAction();return;}
        if(directYouTube()){directAction();return;}
        // Existing local output/pending jobs need no live IFrame or network.
        if(key!=null && key.startsWith("YOUTUBE:") && task!=null && key.equals(task.sourceKey)
                && (DownloadTask.COMPLETED.equals(task.state) || task.pending())){
            actionVerified();return;
        }
        if(key!=null && key.startsWith("YOUTUBE:") && youtubeIdentity!=null){
            final com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest captured;
            try{captured=com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest.fromSourceKey(key,selectionGeneration);}
            catch(IllegalArgumentException invalid){return;}
            int expected=++identityCheck;
            youtubeIdentity.accept(captured.videoId(),matches->{
                if(expected!=identityCheck || !captured.stillCurrent(key,selectionGeneration) || host.isDestroyed())return;
                if(matches)actionVerified();
                else Snackbar.make(binding.getRoot(),R.string.download_track_unknown,Snackbar.LENGTH_LONG).show();
            });
            return;
        }
        actionVerified();
    }
    private void actionVerified() {
        com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest youtube=null;
        if(key!=null && key.startsWith("YOUTUBE:")){
            try {
                youtube=com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest.fromSourceKey(key,selectionGeneration);
                source=app.downloads.resolver.resolveYouTube(youtube);
            }catch(IllegalArgumentException invalid){source=null;}
            if(source==null){
                render(DownloadSourceResolver.Capability.AUTHORIZATION_REQUIRED);
                Snackbar.make(binding.getRoot(),R.string.download_provider_missing,Snackbar.LENGTH_LONG).show();
                return;
            }
            if(com.example.nghenhac.BuildConfig.DEBUG)
                android.util.Log.i("Task09B","CLICK videoId="+youtube.videoId()+" generation="+youtube.generation()+" canonicalCaptured=true authorizedIndependentSource=true");
        }
        if (capability == DownloadSourceResolver.Capability.ALREADY_DOWNLOADED && task != null) {
            OfflineMusicActivity.open(host, task.trackKey, false);
        } else if (task != null && task.pending()) DownloadManagerActivity.open(host);
        else if (capability == DownloadSourceResolver.Capability.AVAILABLE) {
            if(youtube==null)confirmation=DownloadUi.confirm(host,source);
            else {
                var captured=youtube;
                java.util.function.BooleanSupplier current=()->captured.stillCurrent(key,selectionGeneration)
                        && !host.isFinishing() && !host.isDestroyed()
                        && host.getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED);
                // The sheet deliberately unloads the foreground-only IFrame.
                // Its pre-sheet verified identity remains bound to this selection generation.
                confirmation=DownloadUi.confirm(host,source,current);
            }
        }
        else Snackbar.make(binding.getRoot(), key == null ? R.string.download_track_unknown
                : R.string.download_provider_missing, Snackbar.LENGTH_LONG).show();
    }
}

