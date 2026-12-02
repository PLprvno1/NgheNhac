package com.example.nghenhac.playback.nativeaudio;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.*;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;
import com.example.nghenhac.playback.soundcloud.SoundCloudPlayerActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import java.io.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task10OnlineTest {
    private final Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private <T>T main(java.util.function.Supplier<T> action){if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())return action.get();var r=new AtomicReference<T>();test.runOnMainSync(()->r.set(action.get()));return r.get();}
    private void await(String name,java.util.function.BooleanSupplier value,long timeout){long end=SystemClock.elapsedRealtime()+timeout;while(!value.getAsBoolean() && SystemClock.elapsedRealtime()<end)SystemClock.sleep(70);assertTrue(name,value.getAsBoolean());}
    private void shot(String name)throws Exception{var b=test.getUiAutomation().takeScreenshot();assertNotNull(b);try(var out=new FileOutputStream(new File(app.getCacheDir(),"task10-"+name+".png"))){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}finally{b.recycle();}}
    private Object field(Object target,String name){try{var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}catch(Exception e){throw new AssertionError(e);}}
    @Test public void liveForegroundPlayersParkNativeAndOldDocumentsAreRejected()throws Exception{
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task10Online")));
        var track=app.downloads.asLocal(app.database.downloads().bySource("YTDLP_YOUTUBE:lGvl_94Bb_M"));assertNotNull(track);
        var ytTrack=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,InstrumentationRegistry.getArguments().getString("task10Video","87FGM0_3QZE")),"Open Well-Tempered Clavier","Kimiko Ishizaka",null,null,null,null,MusicTrack.Availability.UNKNOWN);
        var ytMonitor=new Instrumentation.ActivityMonitor(YouTubePlayerActivity.class.getName(),null,false);
        var scMonitor=new Instrumentation.ActivityMonitor(SoundCloudPlayerActivity.class.getName(),null,false);
        test.addMonitor(ytMonitor);test.addMonitor(scMonitor);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            main(()->{app.playback.play(Collections.singletonList(track),track);return null;});
            await("Native playing",()->main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing),10000);
            String entry=main(()->app.playback.state().getValue().item.mediaId);
            scenario.onActivity(host->YouTubePlayerActivity.open(host,ytTrack,Collections.singletonList(ytTrack)));
            var youtube=(YouTubePlayerActivity)test.waitForMonitorWithTimeout(ytMonitor,10000);assertNotNull(youtube);
            await("YouTube ready",()->main(()->app.playback.onlineState().getValue()!=null && app.playback.onlineState().getValue().status()==OnlinePlaybackState.Status.READY),30000);
            assertFalse(main(()->app.playback.state().getValue().playing));assertEquals(entry,main(()->app.playback.state().getValue().item.mediaId));
            int[] location=main(()->{var view=youtube.findViewById(R.id.video_player);int[] xy=new int[2];view.getLocationOnScreen(xy);return new int[]{xy[0]+view.getWidth()/2,xy[1]+view.getHeight()/2};});
            try(var input=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand("input tap "+location[0]+" "+location[1]))){byte[] block=new byte[256];while(input.read(block)!=-1){}}
            long playUntil=SystemClock.elapsedRealtime()+12000;
            while(SystemClock.elapsedRealtime()<playUntil && main(()->app.playback.onlineState().getValue().status()!=OnlinePlaybackState.Status.PLAYING))SystemClock.sleep(100);
            boolean ytPlayed=main(()->app.playback.onlineState().getValue().status()==OnlinePlaybackState.Status.PLAYING);
            var contentTime=new AtomicReference<Double>(0.0);
            long mediaUntil=SystemClock.elapsedRealtime()+15000;
            while(contentTime.get()<1.0 && SystemClock.elapsedRealtime()<mediaUntil){
                main(()->{((android.webkit.WebView)youtube.findViewById(R.id.video_player)).evaluateJavascript(
                    "typeof youtubePlayer !== 'undefined' && youtubePlayer.getCurrentTime ? youtubePlayer.getCurrentTime() : 0",
                    value->{try{contentTime.set(Double.parseDouble(value));}catch(NumberFormatException invalid){contentTime.set(0.0);}});return null;});
                SystemClock.sleep(250);
            }
            var diagnostic=new AtomicReference<String>();
            main(()->{((android.webkit.WebView)youtube.findViewById(R.id.video_player)).evaluateJavascript(
                "JSON.stringify({state:youtubePlayer.getPlayerState(),time:youtubePlayer.getCurrentTime(),duration:youtubePlayer.getDuration(),loadedFraction:youtubePlayer.getVideoLoadedFraction()})",diagnostic::set);return null;});
            long diagnosticUntil=SystemClock.elapsedRealtime()+2000;
            while(diagnostic.get()==null && SystemClock.elapsedRealtime()<diagnosticUntil)SystemClock.sleep(30);
            android.util.Log.i("Task10","YOUTUBE_ENGINE "+diagnostic.get());
            shot("09-youtube-online");
            assertTrue("Visible YouTube engine must advance content time",contentTime.get()>=1.0);
            android.util.Log.i("Task10","YOUTUBE_TAP actualPlaying="+ytPlayed+" foregroundVisible=true contentTimeSeconds="+contentTime.get());
            shot("09-youtube-online");
            var before=main(()->app.playback.onlineState().getValue());
            main(()->{try{var method=YouTubePlayerActivity.class.getDeclaredMethod("reportState",String.class);method.setAccessible(true);method.invoke(youtube,"PB10:-1:playing#0#999");}catch(Exception e){throw new AssertionError(e);}return null;});
            assertEquals(before,main(()->app.playback.onlineState().getValue()));
            main(()->{youtube.startActivity(new Intent(youtube,SoundCloudPlayerActivity.class).putExtra("com.example.nghenhac.soundcloud.LINK","https://soundcloud.com/scottbuckley/hiraeth-cc-by"));return null;});
            var soundcloud=(SoundCloudPlayerActivity)test.waitForMonitorWithTimeout(scMonitor,10000);assertNotNull(soundcloud);
            await("SoundCloud current track",()->main(()->field(soundcloud,"currentTrackLink")!=null),30000);
            main(()->soundcloud.findViewById(R.id.sc_toggle).performClick());
            await("SoundCloud actual progress",()->main(()->(Integer)field(soundcloud,"lastPosition")>1000),20000);
            shot("10-soundcloud-online");
            assertEquals(PlaybackOwnership.Source.SOUNDCLOUD,main(app.playback::activeSource));
            assertFalse(main(()->app.playback.state().getValue().playing));assertEquals(entry,main(()->app.playback.state().getValue().item.mediaId));
            assertFalse(main(()->app.playback.onlineState().getValue().background()));
            main(()->{soundcloud.finish();return null;});
            await("Return YouTube",()->main(()->app.playback.activeSource()==PlaybackOwnership.Source.YOUTUBE),10000);
            assertFalse(main(()->app.playback.state().getValue().playing));
            main(()->{youtube.finish();return null;});await("Return native parked",()->main(app.playback::nativeActive),5000);
            assertEquals(entry,main(()->app.playback.state().getValue().item.mediaId));assertFalse(main(()->app.playback.state().getValue().willPlay));
            android.util.Log.i("Task10","LIVE_SOURCE YT_ready=true SC_progress=true YT_to_SC_to_YT=true nativeQueuePreserved=true staleDocumentRejected=true noNativeAutoplay=true YouTubePlaybackStatusSeeYOUTUBE_TAP");
        }finally{main(()->{app.playback.pauseNativePlayback();return null;});test.removeMonitor(ytMonitor);test.removeMonitor(scMonitor);}
    }
}
