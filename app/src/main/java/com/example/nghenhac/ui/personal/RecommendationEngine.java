package com.example.nghenhac.ui.personal;

import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.data.database.LibraryRows.StatsRow;
import java.util.*;

public final class RecommendationEngine {
    public enum Mix { DAILY, POPULAR, REDISCOVER, NEW, FAVORITES }
    public record Item(MusicTrack track, double score, String reason) {}
    public record Signal(long plays, long time, long latest) {}
    /** TASK15 FINAL: LOCAL files and SoundCloud permalink identities; YouTube/IFrame and unknown keys never. */
    public static boolean supported(String key) {
        return key != null && (key.startsWith("LOCAL:") || key.startsWith("SOUNDCLOUD:"));
    }
    public static String artist(String name) {
        return name == null ? "" : name.replaceAll("[\\p{Z}\\s]+", " ").trim().toLowerCase(Locale.ROOT);
    }
    public static Map<String, Signal> signals(List<StatsRow> rows) {
        var result = new HashMap<String, Signal>();
        for (var row : rows) {
            if (row.listenedMs <= 0 || !supported(row.trackKey)) continue;
            var old = result.getOrDefault(row.trackKey, new Signal(0,0,0));
            result.put(row.trackKey, new Signal(old.plays + row.plays, old.time + row.listenedMs,
                    Math.max(old.latest, row.startedAt)));
        }
        return result;
    }
    public static List<Item> generate(Mix mix, List<MusicTrack> available, List<StatsRow> month,
            List<StatsRow> all, Set<String> favorites, Set<String> excluded, Map<String,Long> added, long now) {
        return generate(mix,available,month,all,favorites,excluded,added,now,Collections.emptyList());
    }
    public static List<Item> generate(Mix mix,List<MusicTrack> available,List<StatsRow> month,
            List<StatsRow> all,Set<String> favorites,Set<String> excluded,Map<String,Long> added,
            long now,List<String> pinnedDaily) {
        var recent = signals(month);
        var lifetime = signals(all);
        var artists = new HashMap<String,Long>();
        for (var row : month) if (row.listenedMs>0 && supported(row.trackKey) && row.plays > 0 && !artist(row.artist).isEmpty())
            artists.merge(artist(row.artist), row.plays, Long::sum);
        long maxPlays=0,maxTime=0,maxArtist=0;
        for (var value : recent.values()) { maxPlays=Math.max(maxPlays,value.plays); maxTime=Math.max(maxTime,value.time); }
        for (long value : artists.values()) maxArtist=Math.max(maxArtist,value);
        var items = new ArrayList<Item>();
        var keys = new HashSet<String>();
        for (MusicTrack track : available) {
            String key=track.key.storageKey();
            if (!supported(key) || excluded.contains(key) || !keys.add(key)) continue;
            var signal=recent.getOrDefault(key,new Signal(0,0,0));
            var history=lifetime.get(key);
            boolean liked=favorites.contains(key);
            long date=added.getOrDefault(key,0L);
            boolean old=history!=null && now-history.latest>=14L*86400000;
            double weight=0,score=0;
            if(maxPlays>0){score+=.30*norm(signal.plays,maxPlays);weight+=.30;}
            if(maxTime>0){score+=.20*norm(signal.time,maxTime);weight+=.20;}
            if(!lifetime.isEmpty()){score+=.15*(history!=null?Math.exp(-Math.max(0,now-history.latest)/86400000.0/14):0);weight+=.15;}
            if(!favorites.isEmpty()){score+=.20*(liked?1:0);weight+=.20;}
            String artist=artist(track.artistOrChannel);
            if(maxArtist>0){score+=.15*norm(artists.getOrDefault(artist,0L),maxArtist);weight+=.15;}
            score=weight>0?score/weight:(date>0 && date<=now ? .1/(1+(now-date)/86400000.0):0);
            String reason=liked?"Có trong danh sách yêu thích":signal.plays>=2?"Bạn thường nghe bài này":signal.plays>0?"Bạn đã nghe bài này"
                    :artists.getOrDefault(artist,0L)>0?"Thuộc nghệ sĩ bạn nghe nhiều"
                    :old?"Đã lâu bạn chưa nghe":date>0?"Được thêm vào thư viện":"Khám phá thêm trong thư viện";
            switch(mix){
                case POPULAR: if(signal.plays==0)continue;score=signal.plays+norm(signal.time,Math.max(1,maxTime))*.1;break;
                case REDISCOVER: if(!old)continue;score=(liked?1:0)+Math.log1p(history.plays);reason="Đã ít nhất 14 ngày chưa nghe";break;
                case NEW: if(date<=0 || date>now)continue;score=date;reason="Được thêm vào thư viện";break;
                case FAVORITES: if(!liked)continue;score=history==null?1:1-Math.exp(-Math.max(0,now-history.latest)/86400000.0/14);break;
                default:break;
            }
            items.add(new Item(track,score,reason));
        }
        Comparator<Item> order=Comparator.comparingDouble(Item::score).reversed();
        if(mix==Mix.DAILY && lifetime.isEmpty())order=order.thenComparing(
                Comparator.comparingLong((Item item)->added.getOrDefault(item.track.key.storageKey(),0L)).reversed());
        items.sort(order.thenComparing(item->item.track.key.storageKey()));
        if(mix==Mix.DAILY) {
            var candidates=new HashMap<String,Item>();
            for(var item:items)candidates.put(item.track.key.storageKey(),item);
            var diversified=new ArrayList<Item>();
            String previous=null;
            while(!items.isEmpty() && diversified.size()<30){
                int chosen=0;
                for(int i=0;i<items.size();i++){
                    String next=artist(items.get(i).track.artistOrChannel);
                    if(previous==null || next.isEmpty() || !next.equals(previous)){chosen=i;break;}
                }
                Item item=items.remove(chosen);diversified.add(item);previous=artist(item.track.artistOrChannel);
            }
            if(pinnedDaily.isEmpty())return diversified;
            var stable=new ArrayList<Item>();
            for(String key:pinnedDaily){var item=candidates.remove(key);if(item!=null && stable.size()<30)stable.add(item);}
            var used=new HashSet<String>();for(var item:stable)used.add(item.track.key.storageKey());
            for(var item:diversified)if(stable.size()<30 && used.add(item.track.key.storageKey()))stable.add(item);
            return stable;
        }
        return new ArrayList<>(items.subList(0,Math.min(30,items.size())));
    }
    private static double norm(long value,long max){return Math.log1p(value)/Math.log1p(max);}
}
