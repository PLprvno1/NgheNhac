package com.example.nghenhac.data.download;

import android.app.Instrumentation;
import android.os.SystemClock;
import android.view.View;
import android.webkit.WebView;
import android.widget.TextView;
import androidx.annotation.OptIn;
import androidx.media3.common.util.UnstableApi;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.domain.model.*;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;
import com.example.nghenhac.ui.download.*;
import com.example.nghenhac.ui.player.AudioPlayerActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.action.ViewActions.click;

@RunWith(AndroidJUnit4.class)
@OptIn(markerClass=UnstableApi.class)
public final class Task09BYouTubeDownloadTest {
    private final Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private static final String ID="vxZL0Fizx-E", KEY="YOUTUBE:"+ID;
    private static <T>T main(Supplier<T> action){
        var value=new AtomicReference<T>();InstrumentationRegistry.getInstrumentation().runOnMainSync(()->value.set(action.get()));return value.get();
    }
    private void await(String name,BooleanSupplier ready,long ms){
        long end=SystemClock.elapsedRealtime()+ms;
        while(SystemClock.elapsedRealtime()<end){if(ready.getAsBoolean())return;SystemClock.sleep(60);}
        fail("Timeout: "+name);
    }
    private void log(String value){android.util.Log.i("Task09B",value);}
    private void shot(String name)throws Exception{
        SystemClock.sleep(150);
        var bitmap=test.getUiAutomation().takeScreenshot();assertNotNull(bitmap);
        try(var output=new java.io.FileOutputStream(new File(app.getCacheDir(),"09b-"+name+".png"))){
            assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,output));
        }finally{bitmap.recycle();}
    }
    private void shell(String command)throws Exception{
        try(var input=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(command))){
            byte[] block=new byte[1024];while(input.read(block)!=-1){}
        }
    }
    private boolean currentIframeIs(YouTubePlayerActivity player,String expected){
        var response=new AtomicReference<String>();var done=new java.util.concurrent.CountDownLatch(1);
        main(()->{((WebView)player.findViewById(R.id.video_player)).evaluateJavascript(
            "(typeof youtubePlayer !== 'undefined' && youtubePlayer) ? youtubePlayer.getVideoUrl() : null",
            value->{response.set(value);done.countDown();});return null;});
        try{
            if(!done.await(1,java.util.concurrent.TimeUnit.SECONDS))return false;
            String page=new org.json.JSONArray("["+response.get()+"]").getString(0);
            return expected.equals(android.net.Uri.parse(page).getQueryParameter("v"));
        }catch(Exception notReady){return false;}
    }
    private void tap(View view){
        int[] xy=new int[2];main(()->{view.getLocationOnScreen(xy);xy[0]+=view.getWidth()/2;xy[1]+=view.getHeight()/2;return null;});
        long now=SystemClock.uptimeMillis();
        test.sendPointerSync(android.view.MotionEvent.obtain(now,now,0,xy[0],xy[1],0));
        test.sendPointerSync(android.view.MotionEvent.obtain(now,now+70,1,xy[0],xy[1],0));
    }
    @Test public void downloadedVideoOpensNativeWhenIframeCannotLoadOffline() throws Exception {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task09bExisting")));
        assertTrue(android.os.Process.myUid()/100000>0);
        var row=app.database.downloads().bySource(KEY);assertNotNull(row);assertEquals(DownloadTask.COMPLETED,row.state);
        var monitor=new Instrumentation.ActivityMonitor(YouTubePlayerActivity.class.getName(),null,false);
        var nativeMonitor=new Instrumentation.ActivityMonitor(AudioPlayerActivity.class.getName(),null,false);
        test.addMonitor(monitor);test.addMonitor(nativeMonitor);
        shell("svc wifi disable");shell("svc data disable");
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            var track=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,ID),"Fugue No. 2 in C minor, BWV 847","Kimiko Ishizaka",
                null,null,null,null,MusicTrack.Availability.UNKNOWN);
            scenario.onActivity(host->YouTubePlayerActivity.open(host,track,Arrays.asList(track)));
            var player=(YouTubePlayerActivity)test.waitForMonitorWithTimeout(monitor,10000);assertNotNull(player);
            await("downloaded capability with no internet",()->main(()->((TextView)player.findViewById(R.id.download)).getText().toString().equals(player.getString(R.string.download_done))),8000);
            main(()->player.findViewById(R.id.download).performClick());
            assertNotNull(test.waitForMonitorWithTimeout(nativeMonitor,12000));
            await("reused native file plays",()->main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing),8000);
            assertEquals(row.id,app.database.downloads().bySource(KEY).id);
            log("LOCAL_FIRST offline existing output opened without IFrame ready; no new download");
        }finally{
            main(()->{app.playback.pauseNativePlayback();return null;});
            shell("svc wifi enable");shell("svc data enable");test.removeMonitor(monitor);test.removeMonitor(nativeMonitor);
        }
    }
    @Test public void currentYouTubeUrlCreatesFresh192kMp3AndPlaysOffline()throws Exception{
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task09bLive")));
        assertTrue("Use isolated Android test user, never overwrite owner's existing download",
                android.os.Process.myUid()/100000>0);
        assertNull("Must start without cached output",app.database.downloads().bySource(KEY));
        long started=System.currentTimeMillis();
        var allowed=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,ID),"Fugue No. 2 in C minor, BWV 847","Kimiko Ishizaka",
                null,null,null,null,MusicTrack.Availability.UNKNOWN);
        var blocked=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,"M7lc1UVf-VE"),"YouTube IFrame API sample","YouTube Developers",
                null,null,null,null,MusicTrack.Availability.UNKNOWN);
        var monitor=new Instrumentation.ActivityMonitor(YouTubePlayerActivity.class.getName(),null,false);
        test.addMonitor(monitor);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(host->YouTubePrivacy.requireConsent(host,()->{}));
            if(!YouTubePrivacy.accepted(app))onView(withText(R.string.accept_youtube)).perform(click());
            scenario.onActivity(host->YouTubePlayerActivity.open(host,allowed,Arrays.asList(allowed,blocked)));
            var player=(YouTubePlayerActivity)test.waitForMonitorWithTimeout(monitor,10000);assertNotNull(player);
            await("authorized download capability",()->main(()->((TextView)player.findViewById(R.id.download)).getText().toString().equals(player.getString(R.string.download_mp3))),10000);
            await("initial IFrame ready",()->main(()->((TextView)player.findViewById(R.id.player_status)).getText().toString().equals(player.getString(R.string.player_ready))),25000);
            await("actual IFrame identity before first click",()->currentIframeIs(player,ID),20000);
            main(()->player.findViewById(R.id.download).performClick());
            var staleStart=new AtomicReference<View>();
            await("confirmation after asynchronous identity check",()->{
                onView(withId(R.id.start_download)).check((view,failure)->{if(failure==null)staleStart.set(view);});
                return staleStart.get()!=null;
            },5000);
            androidx.test.espresso.Espresso.pressBack();
            await("player focus after sheet dismissal",()->main(()->{
                var web=player.findViewById(R.id.video_player);var rect=new android.graphics.Rect();
                return player.hasWindowFocus() && web.isShown() && web.getGlobalVisibleRect(rect)
                    && (long)rect.width()*rect.height()*2>(long)web.getWidth()*web.getHeight();
            }),5000);
            main(()->player.findViewById(R.id.video_next).performClick());
            await("unmapped next item",()->main(()->((TextView)player.findViewById(R.id.download)).getText().toString().equals(player.getString(R.string.download_unavailable))),6000);
            main(()->staleStart.get().performClick());
            SystemClock.sleep(300);assertNull(app.database.downloads().bySource(KEY));
            assertNull(app.database.downloads().bySource("YOUTUBE:M7lc1UVf-VE"));
            log("STALE_CONFIRMATION rejected; unmapped current video creates no job");
            main(()->player.findViewById(R.id.video_previous).performClick());
            await("mapped current item again",()->main(()->((TextView)player.findViewById(R.id.download)).getText().toString().equals(player.getString(R.string.download_mp3))),8000);
            await("visible IFrame ready",()->main(()->((TextView)player.findViewById(R.id.player_status)).getText().toString().equals(player.getString(R.string.player_ready))),20000);
            SystemClock.sleep(600);
            tap(player.findViewById(R.id.video_player));
            main(()->{((WebView)player.findViewById(R.id.video_player)).evaluateJavascript("youtubePlayer.playVideo()",null);return null;});
            long playDeadline=SystemClock.elapsedRealtime()+8000;
            while(SystemClock.elapsedRealtime()<playDeadline && !main(()->((TextView)player.findViewById(R.id.player_status)).getText().toString().equals(player.getString(R.string.player_playing))))
                SystemClock.sleep(80);
            log("IFRAME_PLAYING="+main(()->((TextView)player.findViewById(R.id.player_status)).getText().toString().equals(player.getString(R.string.player_playing))));
            var liveIdentity=new AtomicReference<String>();
            main(()->{((WebView)player.findViewById(R.id.video_player)).evaluateJavascript(
                "JSON.stringify({url:youtubePlayer.getVideoUrl(),duration:youtubePlayer.getDuration()})",liveIdentity::set);return null;});
            await("IFrame current video URL",()->liveIdentity.get()!=null,5000);
            var actual=new org.json.JSONObject(new org.json.JSONArray("["+liveIdentity.get()+"]").getString(0));
            assertEquals(ID,android.net.Uri.parse(actual.getString("url")).getQueryParameter("v"));
            double iframeSeconds=actual.getDouble("duration");
            log("IFRAME_CURRENT verifiedVideoId="+ID+" durationSeconds="+iframeSeconds);
            shot("01-current-youtube");
            main(()->player.findViewById(R.id.download).performClick());
            var confirmed=new AtomicReference<View>();
            await("fresh confirmation visible",()->{
                onView(withId(R.id.start_download)).check((view,failure)->{if(failure==null)confirmed.set(view);});
                return confirmed.get()!=null;
            },5000);
            shot("02-authorized-source");
            onView(withId(R.id.start_download)).perform(click());
            await("verified handoff creates job",()->app.database.downloads().bySource(KEY)!=null,10000);
            main(()->{DownloadManagerActivity.open(player);return null;});
            var seen=Collections.synchronizedSet(new LinkedHashSet<String>());
            androidx.lifecycle.Observer<List<DownloadTask>> observer=rows->{for(var row:rows)if(KEY.equals(row.sourceKey))seen.add(row.state);};
            main(()->{app.downloads.tasks().observeForever(observer);return null;});
            DownloadTask output=null;boolean progressShot=false;
            long until=SystemClock.elapsedRealtime()+90000;
            try{
                while(SystemClock.elapsedRealtime()<until){
                    output=app.database.downloads().bySource(KEY);
                    if(output!=null){
                        seen.add(output.state);
                        if(!progressShot && (DownloadTask.DOWNLOADING.equals(output.state)||DownloadTask.CONVERTING.equals(output.state))){
                            shot("03-pipeline");progressShot=true;
                        }
                        if(DownloadTask.terminal(output.state))break;
                    }
                    SystemClock.sleep(40);
                }
            }finally{main(()->{app.downloads.tasks().removeObserver(observer);return null;});}
            assertNotNull(output);assertEquals("failure="+output.failure,DownloadTask.COMPLETED,output.state);
            assertTrue(output.createdAt>=started);assertEquals(1,output.attempts);assertEquals("",output.url);
            assertEquals("audio/mpeg",output.mime);assertTrue(output.bytes>2_700_000);
            assertTrue(Math.abs(output.durationMs/1000.0-iframeSeconds)<2);
            assertTrue("OGG actually passed through converter: "+seen,seen.contains(DownloadTask.CONVERTING));
            var uri=android.net.Uri.parse(output.localUri);
            int bitrate=0;
            try(var in=app.getContentResolver().openInputStream(uri)){
                assertNotNull(in);byte[] head=new byte[65536];int n=in.read(head);
                for(int i=0;i+3<n;i++){
                    int h=(head[i]&255)<<24|(head[i+1]&255)<<16|(head[i+2]&255)<<8|(head[i+3]&255);
                    if((h&0xffe00000)==0xffe00000 && ((h>>>19)&3)==3 && ((h>>>17)&3)==1 && ((h>>>10)&3)!=3){
                        int index=(h>>>12)&15;int[] rates={0,32,40,48,56,64,80,96,112,128,160,192,224,256,320,0};
                        if(rates[index]>0){bitrate=rates[index]*1000;break;}
                    }
                }
            }
            assertEquals(192000,bitrate);
            try(var cursor=app.getContentResolver().query(uri,new String[]{"relative_path","_size","is_pending"},null,null,null)){
                assertNotNull(cursor);assertTrue(cursor.moveToFirst());assertEquals("Music/NgheNhac/",cursor.getString(0));
                assertEquals(output.bytes,cursor.getLong(1));assertEquals(0,cursor.getInt(2));
            }
            var evidence=new File(app.getFilesDir(),"download-attribution/"+output.id+".json");
            assertTrue(evidence.isFile());
            var text=new StringBuilder();
            try(var reader=new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(evidence),java.nio.charset.StandardCharsets.UTF_8))){
                String line;while((line=reader.readLine())!=null)text.append(line);
            }
            var rights=new org.json.JSONObject(text.toString());
            assertEquals(YouTubeDownloadRequest.fromSourceKey(KEY,0).canonicalPage(),rights.getString("canonicalPage"));
            assertEquals("CC0 1.0",rights.getString("license"));
            log("FRESH_OUTPUT sourceKey="+KEY+" mime="+output.mime+" bytes="+output.bytes+" bitrate="+bitrate+" durationMs="+output.durationMs+" states="+seen);
            shot("04-completed");
            var nativeMonitor=new Instrumentation.ActivityMonitor(AudioPlayerActivity.class.getName(),null,false);
            test.addMonitor(nativeMonitor);
            main(()->{app.playback.connect();return null;});
            try{
                shell("svc wifi disable");shell("svc data disable");
                await("no internet",()->app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null,10000);
                String target=output.trackKey;
                main(()->{OfflineMusicActivity.open(player,target,false);return null;});
                assertNotNull(test.waitForMonitorWithTimeout(nativeMonitor,12000));
                await("new MP3 playing offline",()->main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing),10000);
                shot("05-offline-player");
                String id=main(()->app.playback.state().getValue().item.mediaId);
                shell("input keyevent KEYCODE_HOME");SystemClock.sleep(300);
                long a=main(()->app.playback.positionInItem(id));SystemClock.sleep(1200);long b=main(()->app.playback.positionInItem(id));
                assertTrue(b-a>700);
                assertTrue(app.getSystemService(android.app.NotificationManager.class).getActiveNotifications().length>0);
                log("OFFLINE_BACKGROUND positionA="+a+" positionB="+b+" notification=true");
            }finally{
                main(()->{app.playback.pauseNativePlayback();app.playback.disconnect();return null;});
                shell("svc wifi enable");shell("svc data enable");test.removeMonitor(nativeMonitor);
            }
        }finally{test.removeMonitor(monitor);}
    }
}
