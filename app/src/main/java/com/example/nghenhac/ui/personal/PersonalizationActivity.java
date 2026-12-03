package com.example.nghenhac.ui.personal;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.library.*;
import com.example.nghenhac.ui.download.OfflineMusicActivity;
import com.example.nghenhac.ui.player.AudioPlayerActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;
import java.util.*;

public final class PersonalizationActivity extends AppCompatActivity {
    private LinearLayout body,rows;
    private PersonalizationModel model;
    private List<MusicTrack> snapshot=Collections.emptyList();
    private RecommendationEngine.Mix mix;
    private boolean settings;
    public static void open(AppCompatActivity host,int mix){
        host.startActivity(new Intent(host,PersonalizationActivity.class).putExtra("mix",mix));
    }
    public static void choose(AppCompatActivity host){
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(host)
            .setTitle(R.string.polish_smart_title).setItems(R.array.polish_mix_titles,(dialog,index)->open(host,index)).show();
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        settings=getIntent().getIntExtra("mix",0)<0;
        mix=RecommendationEngine.Mix.values()[Math.max(0,Math.min(4,getIntent().getIntExtra("mix",0)))];
        body=screen(this,settings?getString(R.string.personal_config):getResources().getStringArray(R.array.polish_mix_titles)[mix.ordinal()]);
        model=new ViewModelProvider(this).get(PersonalizationModel.class);
        if(settings){settings();return;}
        text(body,getString(R.string.polish_smart_device_badge),16).setBackgroundResource(R.drawable.hero_panel);
        text(body,getString(R.string.polish_smart_description),14);
        var playbackActions=row(body);
        var playAll=button(playbackActions,getString(R.string.polish_smart_play_all),()->play(false));
        var shuffle=button(playbackActions,getString(R.string.polish_smart_shuffle),()->play(true));
        var collectionActions=row(body);
        button(collectionActions,getString(R.string.polish_smart_refresh),model::forceRefresh);
        var save=button(collectionActions,getString(R.string.polish_smart_save),()->{
            var copy=new ArrayList<>(snapshot);
            if(!copy.isEmpty())PlaylistDialogs.edit(this,null,copy,id->PlaylistDialogs.open(this,id));
        });
        playAll.setEnabled(false);shuffle.setEnabled(false);save.setEnabled(false);
        rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);body.addView(rows);
        var count=text(rows,getString(R.string.polish_smart_loading),14);
        var empty=text(rows,getString(R.string.polish_smart_empty),22);
        var scan=button(rows,getString(R.string.polish_smart_scan),()->OfflineMusicActivity.open(this,null,true));
        var list=new androidx.recyclerview.widget.RecyclerView(this);list.setNestedScrollingEnabled(false);
        list.setLayoutManager(Ui.staticRows(this));
        rows.addView(list,new LinearLayout.LayoutParams(-1,-2));
        empty.setVisibility(View.GONE);scan.setVisibility(View.GONE);
        Map<String,String> reasons=new HashMap<>();
        java.util.function.Consumer<MusicTrack> start=track->{
            // TASK15 FINAL: local + SoundCloud mixes use the MixedQueue path (local-first, Standard limits).
            new androidx.lifecycle.ViewModelProvider(this).get(com.example.nghenhac.ui.library.PersonalViewModel.class)
                    .playMixed(this,new ArrayList<>(snapshot),snapshot.indexOf(track),false);
        };
        var menu=new com.example.nghenhac.ui.player.NativeTrackMenu(this,body,start);
        var adapter=new com.example.nghenhac.ui.TrackAdapter(start,(context,track)->{
            menu.create(context,track);
            context.add(getString(R.string.polish_recommend_exclude)).setOnMenuItemClickListener(item->{
                String key=track.key.storageKey();model.exclude(key,true);
                Snackbar.make(body,getString(R.string.polish_recommend_hidden),Snackbar.LENGTH_LONG)
                    .setAction(getString(R.string.polish_recommend_undo),v->model.exclude(key,false)).show();return true;
            });
        });
        adapter.setLocalDetails(track->new com.example.nghenhac.ui.TrackAdapter.LocalDetails(
                reasons.getOrDefault(track.key.storageKey(),""),track.key.source==com.example.nghenhac.domain.model.MusicSource.SOUNDCLOUD?R.string.sc_source:R.string.local_label));
        menu.follow(adapter);adapter.followPlayback(this,MusicApplication.from(this).playback);list.setAdapter(adapter);
        model.data.observe(this,data->{
            var items=data.mixes().get(mix);var tracks=new ArrayList<MusicTrack>();reasons.clear();
            for(var item:items){tracks.add(item.track());reasons.put(item.track().key.storageKey(),item.reason());}
            snapshot=Collections.unmodifiableList(tracks);
            playAll.setEnabled(!tracks.isEmpty());shuffle.setEnabled(!tracks.isEmpty());save.setEnabled(!tracks.isEmpty());
            count.setText(getString(R.string.personal_count,getResources().getQuantityString(R.plurals.track_count,items.size(),items.size()),(data.history().isEmpty()
                    ?getString(R.string.polish_recommend_cold_hint):getString(R.string.polish_recommend_recorded_hint))));
            empty.setVisibility(items.isEmpty()?View.VISIBLE:View.GONE);
            scan.setVisibility(items.isEmpty()?View.VISIBLE:View.GONE);
            adapter.submit(snapshot,false);
            if(!items.isEmpty())adapter.notifyItemRangeChanged(0,items.size());
        });
    }
    private void settings(){
        var toggle=new com.google.android.material.materialswitch.MaterialSwitch(this);
        toggle.setText(R.string.personal_toggle);toggle.setChecked(model.prefs().getBoolean("enabled",true));
        body.addView(toggle);toggle.setOnCheckedChangeListener((v,on)->{model.prefs().edit().putBoolean("enabled",on).apply();model.refresh();});
        button(body,getString(R.string.polish_recommend_refresh),model::forceRefresh);
        button(body,getString(R.string.polish_recommend_reset),()->{
            model.prefs().edit().remove("excluded").apply();model.forceRefresh();
            Toast.makeText(this,getString(R.string.polish_recommend_reset_done),Toast.LENGTH_SHORT).show();
        });
        button(body,getString(R.string.polish_recommend_history),()->ListeningHistoryActivity.open(this));
        text(body,getString(R.string.polish_recommend_rules),16);
    }
    private void play(boolean shuffle){
        if(snapshot.isEmpty())return;
        new androidx.lifecycle.ViewModelProvider(this).get(com.example.nghenhac.ui.library.PersonalViewModel.class)
                .playMixed(this,new ArrayList<>(snapshot),-1,shuffle);
    }
    @Override protected void onStart(){super.onStart();MusicApplication.from(this).playback.connect();}
    @Override protected void onResume(){super.onResume();model.refresh();}
    @Override protected void onStop(){MusicApplication.from(this).playback.disconnect();super.onStop();}
    public static LinearLayout screen(AppCompatActivity host,String title){
        var binding=com.example.nghenhac.databinding.ActivityPersonalBinding.inflate(host.getLayoutInflater());
        host.setContentView(binding.getRoot());Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setTitle(title);binding.toolbar.setNavigationIcon(R.drawable.ic_nav_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v->host.finish());
        return binding.content;
    }
    public static TextView text(LinearLayout body,String label,int size){
        var view=new TextView(body.getContext());view.setText(label);view.setTextSize(size);view.setTextColor(androidx.core.content.ContextCompat.getColor(body.getContext(),R.color.ds_ink));
        int padding=(int)(8*body.getResources().getDisplayMetrics().density);view.setPadding(0,padding,0,padding);body.addView(view,new LinearLayout.LayoutParams(-1,-2));return view;
    }
    public static LinearLayout row(LinearLayout body){
        var row=new LinearLayout(body.getContext());row.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
    }
    public static MaterialButton button(LinearLayout body,String label,Runnable action){
        var button=new MaterialButton(body.getContext(),null,com.google.android.material.R.attr.materialButtonOutlinedStyle);
        button.setText(label);float dp=body.getResources().getDisplayMetrics().density;button.setMinHeight((int)(48*dp));
        // TASK 18A: same tonal look as Widget.NgheNhac.Secondary instead of a lone outlined style.
        var context=body.getContext();
        button.setBackgroundTintList(context.getColorStateList(R.color.ds_raised));
        button.setStrokeWidth(0);button.setTextColor(context.getColor(R.color.ds_ink));
        var params=body.getOrientation()==LinearLayout.HORIZONTAL?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);
        if(body.getOrientation()==LinearLayout.HORIZONTAL)params.setMargins(0,0,(int)(8*dp),0);
        body.addView(button,params);button.setOnClickListener(v->action.run());return button;
    }
}
