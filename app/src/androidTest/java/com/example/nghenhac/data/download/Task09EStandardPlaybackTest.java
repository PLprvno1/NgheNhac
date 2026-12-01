package com.example.nghenhac.data.download;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task09EStandardPlaybackTest {
    @Test public void fallbackProfileStillPlaysDownloadedMp3AndShowsMiniPlayer()throws Exception{
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("standardBuild")));
        assertFalse(BuildConfig.PYTHON_RESOLVER_ENABLED);
        var test=InstrumentationRegistry.getInstrumentation();var app=MusicApplication.from(test.getTargetContext());
        var row=app.database.downloads().bySource("YTDLP_YOUTUBE:lGvl_94Bb_M");
        assertNotNull(row);var track=app.downloads.asLocal(row);assertNotNull(track);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            var host=new AtomicReference<MainActivity>();scenario.onActivity(host::set);
            test.runOnMainSync(()->{app.playback.connect();app.playback.play(Collections.singletonList(track),track);});
            try{
                var playing=new AtomicBoolean();long until=android.os.SystemClock.elapsedRealtime()+10000;
                while(!playing.get() && android.os.SystemClock.elapsedRealtime()<until){
                    test.runOnMainSync(()->playing.set(app.playback.state().getValue()!=null && app.playback.state().getValue().playing));
                    android.os.SystemClock.sleep(70);
                }
                assertTrue(playing.get());test.runOnMainSync(()->assertTrue(host.get().findViewById(R.id.mini_player).isShown()));
                android.os.SystemClock.sleep(500);
                android.util.Log.i("Task09E","FALLBACK_NATIVE localMp3=true miniPlayer=true pythonAbsent=true");
            }finally{test.runOnMainSync(()->{app.playback.pauseNativePlayback();app.playback.disconnect();});}
        }
    }
}
