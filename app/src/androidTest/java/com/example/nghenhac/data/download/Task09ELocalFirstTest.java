package com.example.nghenhac.data.download;

import android.app.Instrumentation;
import android.os.SystemClock;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.*;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task09ELocalFirstTest {
    private final Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private void shell(String command)throws Exception{
        try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(command))){byte[] b=new byte[4096];while(in.read(b)!=-1){}}
    }
    @Test public void downloadedVideoOpensNativePlayerOfflineWithoutRequiringResolverOrIFrame()throws Exception{
        var row=app.database.downloads().bySource("YTDLP_YOUTUBE:lGvl_94Bb_M");assertNotNull(row);assertEquals(DownloadTask.COMPLETED,row.state);
        var track=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,"lGvl_94Bb_M"),row.title,row.artist,null,null,null,null,MusicTrack.Availability.UNKNOWN);
        var yt=new Instrumentation.ActivityMonitor(YouTubePlayerActivity.class.getName(),null,false);
        var nativePlayer=new Instrumentation.ActivityMonitor(com.example.nghenhac.ui.player.AudioPlayerActivity.class.getName(),null,false);
        test.addMonitor(yt);test.addMonitor(nativePlayer);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            shell("svc wifi disable");shell("svc data disable");SystemClock.sleep(300);
            long offlineUntil=SystemClock.elapsedRealtime()+8000;
            while(app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()!=null && SystemClock.elapsedRealtime()<offlineUntil)SystemClock.sleep(50);
            assertNull(app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork());
            test.runOnMainSync(()->app.playback.connect());
            scenario.onActivity(host->YouTubePlayerActivity.open(host,track,Collections.singletonList(track)));
            var player=(YouTubePlayerActivity)test.waitForMonitorWithTimeout(yt,10000);assertNotNull(player);
            var ready=new AtomicBoolean();long until=SystemClock.elapsedRealtime()+8000;
            while(!ready.get() && SystemClock.elapsedRealtime()<until){
                test.runOnMainSync(()->ready.set(((TextView)player.findViewById(R.id.download)).getText().toString().equals(player.getString(R.string.download_done))));
                SystemClock.sleep(60);
            }
            assertTrue(ready.get());
            test.runOnMainSync(()->player.findViewById(R.id.download).performClick());
            assertNotNull(test.waitForMonitorWithTimeout(nativePlayer,10000));
            android.util.Log.i("Task09E","LOCAL_FIRST profile="+(BuildConfig.PYTHON_RESOLVER_ENABLED?"demo":"standard")+" downloadedButton=true offline=true noIFrameIdentityRequired=true nativePlayerOpened=true");
        }finally{
            test.runOnMainSync(()->{app.playback.pauseNativePlayback();app.playback.disconnect();});
            shell("svc wifi enable");shell("svc data enable");test.removeMonitor(yt);test.removeMonitor(nativePlayer);
        }
    }
}
