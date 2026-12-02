package com.example.nghenhac.playback.nativeaudio;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.media3.common.Player;
import androidx.test.filters.SdkSuppress;
import android.net.Uri;
import com.example.nghenhac.TestAudioFixture;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion = 29)
public final class Task10SnapshotTest {
    @Test public void corruptMissingDuplicateAndSensitiveSnapshotEntriesAreSafe()throws Exception{
        var app=com.example.nghenhac.app.MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
        String name="task10-snapshot-"+UUID.randomUUID();var prefs=app.getSharedPreferences(name,0);
        var snapshots=new PlaybackSnapshot(app,name);
        Uri fixture = TestAudioFixture.create(app, name, "NgheNhacSnapshotTest", 12, 440);
        try{
            prefs.edit().putString("snapshot","broken JSON").commit();assertTrue(snapshots.read().items.isEmpty());
            prefs.edit().putString("snapshot","{\"version\":999,\"items\":[]}").commit();assertTrue(snapshots.read().items.isEmpty());
            var item=QueueMedia.create("entry-a",fixture.toString(),"Title","Artist","Album",
                "https://example.org/cover?token=sensitive",12000L);
            var duplicate=QueueMedia.create("entry-b",fixture.toString(),"Title","Artist","Album",null,12000L);
            var missing=QueueMedia.create("missing","content://media/external_primary/audio/media/999999999","Missing",null,null,null,10000L);
            snapshots.write(new PlaybackSnapshot.Data(Arrays.asList(item,duplicate,missing),Arrays.asList("entry-b","entry-b","unknown","entry-a"),"entry-b",4000,true,Player.REPEAT_MODE_ALL,0));
            String saved=prefs.getString("snapshot","");assertFalse(saved.contains("sensitive"));assertFalse(saved.contains("token="));
            var restored=snapshots.read();assertEquals(2,restored.items.size());assertEquals(1,restored.skipped);
            assertEquals(1,restored.currentIndex());assertEquals(4000,restored.position);assertTrue(restored.shuffle);
            assertEquals(Arrays.asList("entry-b","entry-a"),restored.shuffled);
            snapshots.write(new PlaybackSnapshot.Data(Arrays.asList(item,missing),Arrays.asList("missing","entry-a"),"missing",9999,false,Player.REPEAT_MODE_ONE,0));
            restored=snapshots.read();assertEquals(0,restored.position);assertEquals(0,restored.currentIndex());
            android.util.Log.i("Task10","SNAPSHOT controlled corrupt=true missing=true duplicateTrackEntries=true sensitiveArtworkRejected=true isolatedPreferences=true");
        }finally{
            prefs.edit().clear().commit();
            app.getContentResolver().delete(fixture, null, null);
        }
    }
}
