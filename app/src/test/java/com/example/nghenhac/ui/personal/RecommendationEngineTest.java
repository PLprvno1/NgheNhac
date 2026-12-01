package com.example.nghenhac.ui.personal;

import com.example.nghenhac.domain.model.*;
import com.example.nghenhac.data.database.LibraryRows.StatsRow;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
import static com.example.nghenhac.ui.personal.RecommendationEngine.*;

public class RecommendationEngineTest {
    private final long now=1_800_000_000_000L;
    private MusicTrack track(String id,String artist){
        return new MusicTrack(new TrackKey(MusicSource.LOCAL,id),id,artist,null,null,999999L,
                "content://test/"+id,MusicTrack.Availability.AVAILABLE);
    }
    private StatsRow row(MusicTrack track,long time,long plays,long when){
        var row=new StatsRow();row.trackKey=track.key.storageKey();row.artist=track.artistOrChannel;
        row.listenedMs=time;row.plays=plays;row.startedAt=when;return row;
    }
    private List<Item> mix(Mix kind,List<MusicTrack> tracks,List<StatsRow> month,List<StatsRow> all,
                           Set<String> fav,Set<String> excluded,Map<String,Long> added){
        return generate(kind,tracks,month,all,fav,excluded,added,now);
    }
    @Test public void missingSignalsRenormalizeFavoriteToOneAndColdStartUsesRealAddedTime(){
        var a=track("a","A");var b=track("b","B");var tracks=List.of(a,b);
        var result=mix(Mix.DAILY,tracks,List.of(),List.of(),Set.of(b.key.storageKey()),Set.of(),Map.of());
        assertEquals(b.key,result.get(0).track().key);assertEquals(1,result.get(0).score(),0);
        assertTrue(result.get(0).reason().contains("yêu thích"));
        var cold=mix(Mix.DAILY,tracks,List.of(),List.of(),Set.of(),Set.of(),Map.of(b.key.storageKey(),now-100));
        assertEquals(b.key,cold.get(0).track().key);
    }
    @Test public void normalizedFrequencyTimeRecencyAndArtistUseActualListenedMs(){
        var a=track("a","One");var b=track("b","Two");
        var rows=List.of(row(a,20000,2,now),row(b,10000,1,now));
        var result=mix(Mix.DAILY,List.of(a,b),rows,rows,Set.of(),Set.of(),Map.of());
        assertEquals(a.key,result.get(0).track().key);assertEquals(1,result.get(0).score(),.0001);
        double expected=(.30*Math.log(2)/Math.log(3)+.20*Math.log(10001)/Math.log(20001)
                +.15+.15*Math.log(2)/Math.log(3))/.80;
        assertEquals(expected,result.get(1).score(),.0001);
        assertEquals(30000,signals(rows).values().stream().mapToLong(Signal::time).sum());
    }
    @Test public void duplicatesExcludedForeignAndUnavailableCandidatesNeverEnterMix(){
        var a=track("a","A");var b=track("b","B");
        var online=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,"id"),"online","A",null,null,null,null,MusicTrack.Availability.AVAILABLE);
        // Readability belongs to the repository boundary; absent c represents an unreadable file.
        var result=mix(Mix.DAILY,List.of(a,a,b,online),List.of(),List.of(),Set.of(),Set.of(b.key.storageKey()),Map.of());
        assertEquals(1,result.size());assertEquals(a.key,result.get(0).track().key);
    }
    @Test public void stableTiesAndArtistDiversityPreserveTracksAndBoundDailyToThirty(){
        var tracks=new ArrayList<MusicTrack>();for(int i=39;i>=0;i--)tracks.add(track(String.format(Locale.ROOT,"%02d",i),i<20?"A":"B"));
        var first=mix(Mix.DAILY,tracks,List.of(),List.of(),Set.of(),Set.of(),Map.of());
        assertEquals(30,first.size());assertEquals("00",first.get(0).track().key.id);
        assertEquals("20",first.get(1).track().key.id);
        Collections.reverse(tracks);
        var again=mix(Mix.DAILY,tracks,List.of(),List.of(),Set.of(),Set.of(),Map.of());
        for(int i=0;i<30;i++)assertEquals(first.get(i).track().key,again.get(i).track().key);
    }
    @Test public void rediscoverRequiresPriorActivityAndNewRequiresValidTimestamp(){
        var a=track("old","A");var b=track("never","B");var tracks=List.of(a,b);
        var all=List.of(row(a,8000,0,now-15L*86400000));
        var old=mix(Mix.REDISCOVER,tracks,List.of(),all,Set.of(),Set.of(),Map.of());
        assertEquals(1,old.size());assertEquals(a.key,old.get(0).track().key);
        assertTrue(mix(Mix.NEW,tracks,List.of(),all,Set.of(),Set.of(),Map.of(b.key.storageKey(),now+1)).isEmpty());
    }
    @Test public void clearingHistoryRemovesPopularAndRediscoverButRetainsFavorites(){
        var a=track("a","A");var tracks=List.of(a);var rows=List.of(row(a,30000,1,now));
        assertEquals(1,mix(Mix.POPULAR,tracks,rows,rows,Set.of(),Set.of(),Map.of()).size());
        assertTrue(mix(Mix.POPULAR,tracks,List.of(),List.of(),Set.of(),Set.of(),Map.of()).isEmpty());
        assertTrue(mix(Mix.REDISCOVER,tracks,List.of(),List.of(),Set.of(),Set.of(),Map.of()).isEmpty());
        assertEquals(1,mix(Mix.FAVORITES,tracks,List.of(),List.of(),Set.of(a.key.storageKey()),Set.of(),Map.of()).size());
    }
    @Test public void dailyPinsReadableTracksEvenWhenNewScoresPushThemBelowThirty(){
        var tracks=new ArrayList<MusicTrack>();for(int i=0;i<35;i++)tracks.add(track(String.format(Locale.ROOT,"%02d",i),"A"));
        var rows=new ArrayList<StatsRow>();for(int i=1;i<35;i++)rows.add(row(tracks.get(i),30000,10,now));
        var result=generate(Mix.DAILY,tracks,rows,rows,Set.of(),Set.of(),Map.of(),now,List.of("LOCAL:00"));
        assertEquals("00",result.get(0).track().key.id);assertEquals(30,result.size());
        var deleted=generate(Mix.DAILY,tracks.subList(1,tracks.size()),rows,rows,Set.of(),Set.of(),Map.of(),now,List.of("LOCAL:00"));
        assertFalse(deleted.stream().anyMatch(item->item.track().key.id.equals("00")));
    }
}
