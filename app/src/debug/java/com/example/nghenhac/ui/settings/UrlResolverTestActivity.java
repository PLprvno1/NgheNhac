package com.example.nghenhac.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.resolver.*;
import com.example.nghenhac.ui.download.DownloadManagerActivity;
import com.google.android.material.button.MaterialButton;
import static com.example.nghenhac.ui.personal.PersonalizationActivity.*;

/** Internal opt-in developer tool, not a provider download surface. */
public final class UrlResolverTestActivity extends AppCompatActivity {
    private TextView runtime,status;
    private com.google.android.material.progressindicator.LinearProgressIndicator progress;
    private MaterialButton resolve,download;
    private PythonMediaResolver adapter;
    private ResolverRequest request;
    private ResolvedAudioSource descriptor;
    private long generation;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(!BuildConfig.PYTHON_RESOLVER_ENABLED){finish();return;}
        adapter=new PythonMediaResolver(this);
        var content=screen(this,getString(R.string.resolver_tool_title));
        text(content,getString(R.string.resolver_tool_scope),14);
        runtime=text(content,getString(R.string.resolver_runtime_idle),16);runtime.setId(R.id.resolver_runtime);
        status=text(content,getString(R.string.resolver_ready),16);status.setId(R.id.resolver_status);
        progress=new com.google.android.material.progressindicator.LinearProgressIndicator(this);
        progress.setIndeterminate(true);progress.setVisibility(View.GONE);
        progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        content.addView(progress,new android.widget.LinearLayout.LayoutParams(-1,-2));
        button(content,getString(R.string.resolver_check_runtime),()->{
            long expected=++generation;invalidate();
            runtime.setText(R.string.resolver_runtime_loading);
            adapter.status(value->{
                if(expected!=generation || isDestroyed())return;
                try{
                    var info=new org.json.JSONObject(value);
                    runtime.setText(getString(R.string.resolver_runtime_versions,info.getString("python"),
                            info.getString("ytdlp"),info.getInt("hello")));
                    android.util.Log.i("Task09A","RUNTIME python="+info.getString("python")+" ytdlp="+info.getString("ytdlp")+" hello="+info.getInt("hello"));
                }catch(org.json.JSONException bad){runtime.setText(R.string.resolver_runtime_error);}
            },error->{if(expected==generation && !isDestroyed())runtime.setText(getString(R.string.resolver_error,error));});
        }).setId(R.id.resolver_check);
        text(content,ResolverRequest.PAGE+"\nCC BY 4.0 · Sarah / Entropia / CCC",14);
        resolve=button(content,getString(R.string.resolver_resolve),this::resolve);
        resolve.setId(R.id.resolver_resolve);
        button(content,getString(R.string.cancel_action),()->{
            generation++;invalidate();status.setText(R.string.resolver_cancelled);resolve.setEnabled(true);
        }).setId(R.id.resolver_cancel);
        download=button(content,getString(R.string.resolver_download),()->{
            if(descriptor==null || request==null || request.cancelled().get())return;
            try{
                var app=MusicApplication.from(this);
                var source=app.downloads.resolver.registerResolved(descriptor);
                app.downloads.start(this,source);
                DownloadManagerActivity.open(this);
            }catch(IllegalArgumentException | IllegalStateException | SecurityException failure){
                status.setText(R.string.resolver_download_error);
            }
        });
        download.setId(R.id.resolver_download);download.setEnabled(false);
        button(content,getString(R.string.download_manager),()->DownloadManagerActivity.open(this));
    }
    private void resolve(){
        long expected=++generation;invalidate();
        var app=MusicApplication.from(this);
        status.setText(R.string.resolver_resolving);resolve.setEnabled(false);progress.show();
        // Existing local file has priority; a missing output is reconciled by the repository.
        app.downloads.resolve(ResolverRequest.KEY,existing->{
            if(expected!=generation || isDestroyed())return;
            if(existing!=null && "COMPLETED".equals(existing.state)){
                status.setText(R.string.resolver_already_downloaded);resolve.setEnabled(true);progress.hide();
                return;
            }
            request=ResolverRequest.approvedCcc(expected);
            adapter.resolve(request,result->{
                if(expected!=generation || isDestroyed() || request.cancelled().get())return;
                descriptor=result;resolve.setEnabled(true);download.setEnabled(true);progress.hide();
                status.setText(getString(R.string.resolver_descriptor,result.title(),result.creator(),
                        result.format(),result.codec()==null?"—":result.codec(),
                        result.durationMs()>0?Long.toString(result.durationMs()/1000):"—"));
                android.util.Log.i("Task09A","DESCRIPTOR identity=CCC:gpn21-6-lightningtalks format="+result.format()
                        +" durationMs="+result.durationMs()+" license=CC-BY-4.0 verified=true");
            },error->{
                if(expected!=generation || isDestroyed())return;
                status.setText(getString(R.string.resolver_error,error));resolve.setEnabled(true);progress.hide();
                android.util.Log.i("Task09A","RESOLVER_ERROR "+error);
            });
        });
    }
    private void invalidate(){
        if(request!=null)request.cancel();
        descriptor=null;
        if(progress!=null)progress.hide();
        if(download!=null)download.setEnabled(false);
    }
    @Override protected void onStop(){generation++;invalidate();if(resolve!=null)resolve.setEnabled(true);super.onStop();}
}
