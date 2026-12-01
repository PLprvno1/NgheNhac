package com.example.nghenhac.ui.personal;

import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.core.content.FileProvider;
import com.example.nghenhac.R;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.stats.ListeningStatistics;
import com.example.nghenhac.ui.library.PlaylistDialogs;
import com.example.nghenhac.domain.model.MusicTrack;
import java.util.*;
import java.io.*;
import static com.example.nghenhac.ui.personal.PersonalizationActivity.*;

public final class WrappedActivity extends AppCompatActivity {
    private LinearLayout story;
    private TextView progress;
    private PersonalizationModel model;
    private ListeningStatistics stats;
    private int page,period=1;
    private String rendered="";
    private String[] periods;
    private final ListeningStatistics.Period[] ranges={ListeningStatistics.Period.WEEK,ListeningStatistics.Period.MONTH,
            ListeningStatistics.Period.YEAR,ListeningStatistics.Period.ALL};
    private String periodLabel;
    private int renderedPage=-1,calculationGeneration;
    private String busiestDay="";
    public static void open(AppCompatActivity host){host.startActivity(new Intent(host,WrappedActivity.class));}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        periods=getResources().getStringArray(R.array.polish_wrapped_periods);
        if(state!=null){page=state.getInt("page");period=state.getInt("period",1);}
        var body=screen(this,"NgheNhac Wrapped");
        model=new ViewModelProvider(this).get(PersonalizationModel.class);
        var filter=new Spinner(this);filter.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,periods));
        body.addView(filter);filter.setSelection(period);
        filter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> parent){}
            public void onItemSelected(android.widget.AdapterView<?> parent,android.view.View view,int at,long id){
                if(period!=at){period=at;page=0;}refresh();
            }
        });
        progress=text(body,"",14);
        story=new LinearLayout(this);story.setOrientation(LinearLayout.VERTICAL);
        int padding=(int)(16*getResources().getDisplayMetrics().density);story.setPadding(padding,padding,padding,padding);story.setMinimumHeight((int)(300*getResources().getDisplayMetrics().density));
        story.setBackgroundResource(R.drawable.hero_panel);body.addView(story);
        var navigation=row(body);
        button(navigation,getString(R.string.polish_wrapped_previous),()->{page=Math.max(0,page-1);render();});
        button(navigation,getString(R.string.polish_wrapped_next),()->{page=Math.min(5,page+1);render();});
        button(body,getString(R.string.polish_wrapped_replay),()->{page=0;render();});
        button(body,getString(R.string.polish_wrapped_preview),this::preview);
        model.data.observe(this,data->refresh());
    }
    private void refresh(){
        var data=model.data.getValue();if(data==null || story==null)return;
        final int selected=period,expected=++calculationGeneration;
        MusicApplication.from(this).libraryWorker.execute(()->{
            long now=System.currentTimeMillis();var zone=TimeZone.getDefault();
            var range=new ListeningStatistics.Range(ranges[selected],now,zone);
            var aggregate=new ListeningStatistics(range,data.history(),ListeningStatistics.RankBy.PLAYS);
            var date=new java.text.SimpleDateFormat("dd/MM/yyyy",Locale.getDefault());date.setTimeZone(zone);
            long first=now;var days=new TreeMap<Long,Long>();var calendar=Calendar.getInstance(zone);
            for(var row:data.history())if(row.startedAt>=range.from && row.startedAt<range.until){
                first=Math.min(first,row.startedAt);calendar.setTimeInMillis(row.startedAt);
                calendar.set(Calendar.HOUR_OF_DAY,0);calendar.set(Calendar.MINUTE,0);
                calendar.set(Calendar.SECOND,0);calendar.set(Calendar.MILLISECOND,0);
                days.merge(calendar.getTimeInMillis(),row.listenedMs,Long::sum);
            }
            String busiest="";long max=0;
            for(var entry:days.entrySet())if(entry.getValue()>max){
                max=entry.getValue();busiest=date.format(new Date(entry.getKey()))+"\n"+Ui.time(this,max);
            }
            String rangeLabel=periods[selected]+getString(R.string.polish_wrapped_separator)+date.format(new Date(ranges[selected]==ListeningStatistics.Period.ALL?first:range.from))
                    +getString(R.string.polish_wrapped_date_separator)+date.format(new Date(now))+getString(R.string.polish_wrapped_recorded_from)+date.format(new Date(first));
            String label=aggregate.overall.time==0?periods[selected]:rangeLabel;
            String day=busiest;
            runOnUiThread(()->{
                if(isDestroyed() || expected!=calculationGeneration)return;
                stats=aggregate;periodLabel=label;busiestDay=day;render();
            });
        });
    }
    private void render(){
        if(stats==null)return;
        story.removeAllViews();
        progress.setText(getString(R.string.personal_story_progress,page+1,periods[period]));
        var words=new StringBuilder("NgheNhac Wrapped\n").append(periodLabel).append(getString(R.string.polish_wrapped_device_label));
        if(stats.overall.time==0){
            page=0;progress.setText(getString(R.string.personal_story_empty,periods[period]));words.append(getString(R.string.polish_wrapped_empty));
            text(story,words.toString(),24);
            button(story,getString(R.string.polish_wrapped_library_cta),()->com.example.nghenhac.ui.download.OfflineMusicActivity.open(this,null,false));
        }else{
            switch(page){
                case 0: words.append(getString(R.string.polish_wrapped_summary_heading)).append(String.format(Locale.getDefault(),getString(R.string.polish_wrapped_minutes),stats.overall.time/60000.0))
                    .append("\n").append(stats.overall.plays).append(getString(R.string.polish_wrapped_plays_suffix));break;
                case 1:
                    words.append(getString(R.string.polish_wrapped_track_heading));
                    if(!stats.tracks.isEmpty())rank(words,stats.tracks.get(0),1);else words.append(getString(R.string.polish_wrapped_no_qualified));
                    break;
                case 2:words.append(getString(R.string.polish_wrapped_tracks_heading));int i=0;for(var rank:stats.tracks)rank(words,rank,++i);
                    if(i==0)words.append(getString(R.string.polish_wrapped_no_qualified));break;
                case 3:words.append(getString(R.string.polish_wrapped_artists_heading));int j=0;for(var rank:stats.artists)rank(words,rank,++j);
                    if(j==0)words.append(getString(R.string.polish_wrapped_no_artists));break;
                case 4:
                    words.append(stats.daysActive).append(getString(R.string.polish_wrapped_active_days_suffix));
                    if(!busiestDay.isEmpty())words.append(getString(R.string.polish_wrapped_busiest_day)).append(busiestDay);
                    break;
                default:words.append(getString(R.string.polish_wrapped_playlist_heading)).append(tracks().size()).append(getString(R.string.polish_wrapped_available_suffix));
            }
            var storyText=text(story,words.toString(),20);
            var styled=new android.text.SpannableString(words.toString());
            int headingEnd=words.indexOf("\n"),detailsEnd=words.indexOf("\n\n");
            if(headingEnd>0)styled.setSpan(new android.text.style.RelativeSizeSpan(1.2f),0,headingEnd,0);
            if(detailsEnd>headingEnd){
                styled.setSpan(new android.text.style.RelativeSizeSpan(.7f),headingEnd,detailsEnd,0);
                styled.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.ds_muted)),headingEnd,detailsEnd,0);
            }
            if(page==0){
                int start=words.indexOf("\n",detailsEnd+2)+1,end=words.indexOf("\n",start);
                if(start>0 && end>start)styled.setSpan(new android.text.style.RelativeSizeSpan(1.6f),start,end,0);
            }
            storyText.setText(styled);
            if(page==1 && !stats.tracks.isEmpty()){
                var top=stats.tracks.get(0);
                var art=new ImageView(this);art.setContentDescription(top.name);art.setScaleType(ImageView.ScaleType.CENTER_CROP);
                int size=(int)(160*getResources().getDisplayMetrics().density);
                story.addView(art,new LinearLayout.LayoutParams(size,size));Ui.cover(art,top.artwork,top.uri);
            }
            if(page==5){
                button(story,getString(R.string.polish_wrapped_play_playlist),()->{
                    var list=tracks();if(list.isEmpty())return;
                    MusicApplication.from(this).playback.playCollection(list,0,false);
                    startActivity(new Intent(this,com.example.nghenhac.ui.player.AudioPlayerActivity.class));
                });
                button(story,getString(R.string.polish_wrapped_save_playlist),()->{var list=tracks();if(!list.isEmpty())PlaylistDialogs.edit(this,null,list,id->PlaylistDialogs.open(this,id));});
            }
        }
        rendered=words.toString();
        if(renderedPage!=page && (android.os.Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled())){
            story.setAlpha(0);story.animate().alpha(1).setDuration(180).start();
        }
        renderedPage=page;
    }
    private void rank(StringBuilder out,ListeningStatistics.Rank rank,int at){
        out.append("\n").append(at).append(". ").append(rank.name);
        if(rank.artist!=null)out.append("\n").append(rank.artist);
        out.append("\n").append(rank.count.plays).append(getString(R.string.polish_wrapped_rank_detail)).append(Ui.time(this,rank.count.time)).append("\n");
    }
    private List<MusicTrack> tracks(){
        var list=new ArrayList<MusicTrack>();for(var rank:stats.tracks)
            for(var track:model.data.getValue().library())if(rank.id.equals(track.key.storageKey()))list.add(track);
        return list;
    }
    private void preview(){
        if(stats==null || stats.overall.time==0)return;
        var bitmap=Bitmap.createBitmap(900,1400,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);canvas.drawColor(Color.rgb(11,13,12));
        Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);ink.setColor(Color.rgb(74,230,138));ink.setTextSize(48);
        Paint base=new Paint(Paint.ANTI_ALIAS_FLAG);base.setColor(Color.rgb(20,55,38));
        canvas.drawRoundRect(60,40,130,110,16,16,base);
        Path wave=new Path();wave.moveTo(70,75);wave.lineTo(82,75);wave.lineTo(90,59);
        wave.lineTo(99,94);wave.lineTo(108,68);wave.lineTo(116,75);wave.lineTo(122,75);
        base.setColor(Color.rgb(74,230,138));base.setStyle(Paint.Style.STROKE);base.setStrokeWidth(4);
        canvas.drawPath(wave,base);
        canvas.drawText("NgheNhac",150,90,ink);ink.setColor(Color.rgb(242,247,242));ink.setTextSize(32);
        var paint=new android.text.TextPaint(ink);
        var layout=android.text.StaticLayout.Builder.obtain(rendered,0,rendered.length(),paint,780)
            .setLineSpacing(12,1).build();
        canvas.save();canvas.translate(60,160);
        float scale=Math.min(1f,1180f/layout.getHeight());canvas.scale(scale,scale);layout.draw(canvas);canvas.restore();
        var image=new ImageView(this);image.setImageBitmap(bitmap);image.setAdjustViewBounds(true);
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this).setTitle(getString(R.string.polish_wrapped_png_preview))
            .setView(image).setNegativeButton(R.string.cancel_action,null).setPositiveButton(getString(R.string.polish_wrapped_share),(dialog,id)->share(bitmap)).show();
    }
    private void share(Bitmap bitmap){
        var folder=new File(getCacheDir(),"wrapped");
        MusicApplication.from(this).libraryWorker.execute(()->{
            try{
                if(!folder.isDirectory() && !folder.mkdirs())throw new IOException();
                File[] old=folder.listFiles();if(old!=null)for(var file:old)
                    if(file.isFile() && System.currentTimeMillis()-file.lastModified()>86400000)file.delete();
                File output=new File(folder,"NgheNhac-"+UUID.randomUUID()+".png");
                try(var out=new FileOutputStream(output)){if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();}
                var uri=FileProvider.getUriForFile(this,getPackageName()+".downloadfiles",output);
                runOnUiThread(()->{
                    if(isDestroyed())return;
                    var intent=new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM,uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    intent.setClipData(ClipData.newRawUri(null,uri));
                    startActivity(Intent.createChooser(intent,getString(R.string.polish_wrapped_chooser)));
                });
            }catch(IOException failure){runOnUiThread(()->Toast.makeText(this,getString(R.string.polish_wrapped_png_error),Toast.LENGTH_SHORT).show());}
        });
    }
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putInt("page",page);state.putInt("period",period);}
    @Override protected void onStart(){super.onStart();MusicApplication.from(this).playback.connect();}
    @Override protected void onResume(){super.onResume();model.refresh();}
    @Override protected void onStop(){MusicApplication.from(this).playback.disconnect();super.onStop();}
}
