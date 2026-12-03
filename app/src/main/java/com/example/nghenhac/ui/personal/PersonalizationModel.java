package com.example.nghenhac.ui.personal;

import android.app.Application;
import android.os.*;
import androidx.annotation.NonNull;
import androidx.lifecycle.*;
import androidx.room.InvalidationTracker;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.LibraryRows.StatsRow;
import com.example.nghenhac.data.local.LocalFileInfo;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.ui.stats.ListeningStatistics;
import java.util.*;

public final class PersonalizationModel extends AndroidViewModel {
    /** library = readable device tracks only; candidates = library + SoundCloud tracks the user favourited/listened. */
    public record Data(List<MusicTrack> library, List<MusicTrack> candidates,
                       Map<RecommendationEngine.Mix,List<RecommendationEngine.Item>> mixes,
                       List<StatsRow> history, boolean enabled) {}
    public final MutableLiveData<Data> data=new MutableLiveData<>();
    private final MusicApplication app;
    private final com.example.nghenhac.data.database.MusicDatabase database;
    private final Handler main=new Handler(Looper.getMainLooper());
    private int generation;
    private boolean closed;
    private boolean pending;
    private final Runnable update=()->{pending=false;refresh();};
    private final InvalidationTracker.Observer observer=new InvalidationTracker.Observer("listening_events","favorites","local_tracks","download_tasks"){
        @Override public void onInvalidated(@NonNull Set<String> tables){
            main.post(()->{if(!closed){if(!pending){pending=true;main.postDelayed(update,tables.contains("listening_events")?15000:400);}}});
        }
    };
    public PersonalizationModel(@NonNull Application application){
        super(application);app=(MusicApplication)application;
        // TASK 19A: observe the database of the account this model was created for (downloads are shared).
        database=app.database;
        app.libraryWorker.execute(()->{database.getInvalidationTracker().addObserver(observer);
            if(database!=app.sharedDatabase)app.sharedDatabase.getInvalidationTracker().addObserver(observer);});
    }
    // TASK 19A: exclusions/Daily Mix order belong to the open account.
    public android.content.SharedPreferences prefs(){return app.getSharedPreferences(app.account.scope().prefs("personalization"),0);}
    public void exclude(String key,boolean exclude){
        Set<String> keys=new HashSet<>(prefs().getStringSet("excluded",Collections.emptySet()));
        if(exclude && keys.size()<500)keys.add(key);else if(!exclude)keys.remove(key);
        prefs().edit().putStringSet("excluded",keys).remove("dailyOrder").apply();refresh();
    }
    public void forceRefresh(){ prefs().edit().remove("dailyOrder").apply();refresh(); }
    public void refresh(){
        int expected=++generation;
        boolean enabled=prefs().getBoolean("enabled",true);
        String savedOrder=prefs().getString("dailyOrder","[]");
        String savedSignature=prefs().getString("dailySignature","");
        long savedHistoryTime=prefs().getLong("historyTime",0);
        Set<String> excluded=new HashSet<>(prefs().getStringSet("excluded",Collections.emptySet()));
        app.libraryWorker.execute(()->{
            long now=System.currentTimeMillis();
            List<MusicTrack> library=new ArrayList<>();
            for(var track:app.repository.localTracks())if(app.repository.isReadable(track))library.add(track);
            // TASK15 FINAL: SoundCloud candidates come from Room metadata only; playback goes through MixedQueue.
            List<MusicTrack> candidates=new ArrayList<>(library);
            candidates.addAll(app.repository.soundCloudTracks());
            var range=new ListeningStatistics.Range(ListeningStatistics.Period.MONTH,now,TimeZone.getDefault());
            var all=app.database.library().statsRows(Long.MIN_VALUE,now+1);
            List<StatsRow> month=new ArrayList<>();
            for(var row:all)if(row.startedAt>=range.from)month.add(row);
            var added=new HashMap<String,Long>();
            for(var track:library){
                long time=LocalFileInfo.read(app,track.sourceUri).addedAt();
                if(time>0 && time<=now)added.put(track.key.storageKey(),time);
            }
            for(var task:app.sharedDatabase.downloads().completed())if(task.trackKey!=null && task.completedAt<=now)
                added.put(task.trackKey,task.completedAt);
            Set<String> favorites=new HashSet<>(app.database.library().favoriteKeys());
            long total=0;for(var row:all)total+=row.listenedMs;
            String day=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date(now))
                    +":"+TimeZone.getDefault().getID();
            String signature=day+":"+new TreeSet<>(favorites)+":"+new TreeSet<>(excluded);
            List<String> pinned=new ArrayList<>();
            if(total>=savedHistoryTime && signature.equals(savedSignature)){
                try{
                    var stored=new org.json.JSONArray(savedOrder);
                    for(int i=0;i<stored.length();i++)pinned.add(stored.getString(i));
                }catch(org.json.JSONException ignored){pinned.clear();}
            }
            var mixes=new EnumMap<RecommendationEngine.Mix,List<RecommendationEngine.Item>>(RecommendationEngine.Mix.class);
            for(var mix:RecommendationEngine.Mix.values())mixes.put(mix,RecommendationEngine.generate(mix,candidates,month,all,
                    favorites,excluded,added,now,mix==RecommendationEngine.Mix.DAILY?pinned:Collections.emptyList()));
            var daily=mixes.get(RecommendationEngine.Mix.DAILY);
            var order=new org.json.JSONArray();for(var item:daily)order.put(item.track().key.storageKey());
            long historyTime=total;
            var result=new Data(library,candidates,mixes,all,enabled);
            main.post(()->{
                if(closed || expected!=generation)return;
                prefs().edit().putString("dailySignature",signature).putString("dailyOrder",order.toString())
                        .putLong("historyTime",historyTime).apply();
                data.setValue(result);
            });
        });
    }
    @Override protected void onCleared(){
        closed=true;generation++;main.removeCallbacks(update);
        app.libraryWorker.execute(()->{database.getInvalidationTracker().removeObserver(observer);
            if(database!=app.sharedDatabase)app.sharedDatabase.getInvalidationTracker().removeObserver(observer);});
    }
}
