package com.example.nghenhac.data.database;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.ui.stats.ListeningStatistics;
import com.example.nghenhac.ui.personal.RecommendationEngine;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.TimeZone;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class Task08PersonalizationTest {
    @Test public void missingAndroidContentIsRejectedAtRepositoryBoundary(){
        var context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        var uri=android.net.Uri.parse("content://com.example.nghenhac.nonexistent/audio/08");
        var track=com.example.nghenhac.data.local.LocalMusicProvider.track(uri,"Missing",null,null,null);
        assertFalse(com.example.nghenhac.app.MusicApplication.from(context).repository.isReadable(track));
    }

    @Test public void realRoomCheckpointLegacyAndDeletionFeedBothPersonalizationAndWrapped(){
        var db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation()
                .getTargetContext(),MusicDatabase.class).build();
        try{
            var dao=db.library();var track=new LocalTrackEntity();
            track.trackKey="LOCAL:08";track.title="Isolated test";track.uri="content://task08/test";
            dao.recordPlayback(track,1000);
            assertTrue(dao.statsRows(Long.MIN_VALUE,5000).isEmpty());
            var event=new ListeningEventEntity();event.id="08";event.queueId="08";event.trackKey=track.trackKey;
            event.startedAt=2000;event.checkpointAt=2000;dao.startListeningEvent(track,event);
            dao.updateListeningEvent("08",3000,null,32000,100000L,false,true,null);
            var rows=dao.statsRows(Long.MIN_VALUE,5000);
            assertEquals(32000,RecommendationEngine.signals(rows).get(track.trackKey).time());
            var range=new ListeningStatistics.Range(ListeningStatistics.Period.ALL,5000,TimeZone.getTimeZone("UTC"));
            assertEquals(1,new ListeningStatistics(range,rows,ListeningStatistics.RankBy.PLAYS).overall.plays);
            dao.setFavorite(track,true,4000);
            long playlist=dao.createPlaylist("Isolated snapshot","",java.util.List.of(track),4000);
            dao.clearHistory();
            assertTrue(dao.favoriteKeys().contains(track.trackKey));
            assertEquals(1,dao.playlistEntries(playlist).size());
            assertTrue(RecommendationEngine.signals(dao.statsRows(Long.MIN_VALUE,5000)).isEmpty());
            assertEquals(0,new ListeningStatistics(range,dao.statsRows(Long.MIN_VALUE,5000),ListeningStatistics.RankBy.PLAYS).overall.time);
            assertEquals(3,db.getOpenHelper().getReadableDatabase().getVersion());
        } finally { db.close(); }
    }
}
