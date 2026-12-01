package com.example.nghenhac.data.download;

import android.app.Instrumentation;
import android.os.SystemClock;
import android.content.Intent;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.*;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;
import com.example.nghenhac.ui.download.DownloadManagerActivity;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task09ELiveDownloadTest {
    private final Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private <T>T main(Supplier<T> action){var ref=new AtomicReference<T>();test.runOnMainSync(()->ref.set(action.get()));return ref.get();}
    private void await(String title,BooleanSupplier value,long ms){
        long end=SystemClock.elapsedRealtime()+ms;while(SystemClock.elapsedRealtime()<end){if(value.getAsBoolean())return;SystemClock.sleep(60);}fail(title);
    }
    private Object field(Object target,String name){
        try{var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}catch(Exception e){throw new AssertionError(e);}
    }
    private void shot(String name)throws Exception{
        var bitmap=test.getUiAutomation().takeScreenshot();assertNotNull(bitmap);
        try(var out=new FileOutputStream(new File(app.getCacheDir(),"09e-"+name+".png"))){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}finally{bitmap.recycle();}
    }
    private void shell(String command)throws Exception{
        try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(command))){byte[] b=new byte[4096];while(in.read(b)!=-1){}}
    }
    @Test public void newYoutubeDownloadCancelRefreshExpiredCacheDedupAndOffline()throws Exception{
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task09eLive")));
        assertTrue(BuildConfig.DEMO_DOWNLOAD_BUILD);assertTrue(BuildConfig.YOUTUBE_DIRECT_RESOLVER_ENABLED);
        String id=InstrumentationRegistry.getArguments().getString("videoId","87FGM0_3QZE"),key="YTDLP_YOUTUBE:"+id;
        assertNull("Acceptance needs a fresh video, never an old download",app.database.downloads().bySource(key));
        int completedBefore=app.database.downloads().completed().size();long started=System.currentTimeMillis();
        var track=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,id),"Open Well-Tempered Clavier","Kimiko Ishizaka",null,null,null,null,MusicTrack.Availability.UNKNOWN);
        var ytMonitor=new Instrumentation.ActivityMonitor(YouTubePlayerActivity.class.getName(),null,false);
        var managerMonitor=new Instrumentation.ActivityMonitor(DownloadManagerActivity.class.getName(),null,false);
        var nativeMonitor=new Instrumentation.ActivityMonitor(com.example.nghenhac.ui.player.AudioPlayerActivity.class.getName(),null,false);
        test.addMonitor(ytMonitor);test.addMonitor(managerMonitor);test.addMonitor(nativeMonitor);
        var states=Collections.synchronizedSet(new LinkedHashSet<String>());var cancelOnce=new AtomicBoolean();
        androidx.lifecycle.Observer<List<DownloadTask>> observer=rows->{
            for(var row:rows)if(key.equals(row.sourceKey)){
                states.add(row.state);
                if(DownloadTask.CONNECTING.equals(row.state) && cancelOnce.compareAndSet(false,true))app.downloads.cancel(row.id);
            }
        };
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(host->YouTubePlayerActivity.open(host,track,Collections.singletonList(track)));
            var player=(YouTubePlayerActivity)test.waitForMonitorWithTimeout(ytMonitor,12000);assertNotNull(player);
            await("IFrame ready",()->main(()->((TextView)player.findViewById(R.id.player_status)).getText().toString().equals(player.getString(R.string.player_ready))),30000);
            SystemClock.sleep(800);shot("01-youtube-current");
            main(()->player.findViewById(R.id.download).performClick());
            var start=new AtomicReference<android.view.View>();long until=SystemClock.elapsedRealtime()+45000;
            while(start.get()==null && SystemClock.elapsedRealtime()<until){
                androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withId(R.id.start_download))
                    .check((view,error)->{if(error==null)start.set(view);});
                if(start.get()==null)SystemClock.sleep(100);
            }
            assertNotNull("Need first-party resolver descriptor",start.get());shot("02-direct-confirm");
            var observed=app.downloads.tasks();main(()->{observed.observeForever(observer);return null;});
            try{
                main(()->start.get().performClick());
                await("Cancelled new first-party attempt",()->{
                    var row=app.database.downloads().bySource(key);return row!=null && DownloadTask.CANCELLED.equals(row.state)
                        && !new File(app.getCacheDir(),"downloads/"+row.id+".part").exists();
                },25000);
                var cancelled=app.database.downloads().bySource(key);assertEquals(1,cancelled.attempts);
                @SuppressWarnings("unchecked") var active=(Map<String,?>)field(app.downloads,"active");
                await("Cancelled worker released",()->!active.containsKey(cancelled.id),5000);
                main(()->{DownloadManagerActivity.open(player);return null;});
                var manager=(DownloadManagerActivity)test.waitForMonitorWithTimeout(managerMonitor,10000);assertNotNull(manager);
                shot("03-cancelled");
                // Controlled fault: an expired cached locator must NEVER be used for the actual transfer.
                String expired="https://r1.googlevideo.com/videoplayback?id=expired-test&itag=140&expire=1";
                assertThrows(IllegalArgumentException.class,()->com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor.validateMedia(expired));
                @SuppressWarnings("unchecked") var cache=(Map<String,DownloadSourceResolver.Source>)field(app.downloads.resolver,"resolved");
                cache.put(key,new DownloadSourceResolver.Source(key,"Expired cache",expired,"M4A","","","",""));
                main(()->{app.downloads.retry(manager,cancelled);app.downloads.retry(manager,cancelled);return null;});
                await("Retry journal resolving or queued",()->{
                    var row=app.database.downloads().bySource(key);return row!=null && !DownloadTask.CANCELLED.equals(row.state);
                },5000);
                SystemClock.sleep(200);shot("04-refreshing");
                DownloadTask done=null;until=SystemClock.elapsedRealtime()+180000;
                while(SystemClock.elapsedRealtime()<until){
                    done=app.database.downloads().bySource(key);states.add(done.state);
                    if(DownloadTask.terminal(done.state))break;SystemClock.sleep(80);
                }
                assertNotNull(done);
                android.util.Log.i("Task09E","LIVE_OUTCOME state="+done.state+" failure="+done.failure+" states="+states);
                assertEquals(DownloadTask.COMPLETED,done.state);assertEquals(2,done.attempts);
                assertEquals(cancelled.id,done.id);assertTrue(done.createdAt>=started);
                assertTrue(states.contains(DownloadTask.RESOLVING));assertTrue(states.contains(DownloadTask.CONVERTING));
                assertEquals("",done.url);assertEquals("audio/mpeg",done.mime);assertTrue(done.bytes>1000000);
                assertEquals(completedBefore+1,app.database.downloads().completed().size());
                assertNotEquals(expired,app.downloads.resolver.resolve(key).url());
                try(var cursor=app.getContentResolver().query(android.net.Uri.parse(done.localUri),new String[]{"relative_path","_size","is_pending","title","artist"},null,null,null)){
                    assertNotNull(cursor);assertTrue(cursor.moveToFirst());assertEquals("Music/NgheNhac/",cursor.getString(0));
                    assertEquals(done.bytes,cursor.getLong(1));assertEquals(0,cursor.getInt(2));assertNotNull(cursor.getString(3));assertNotNull(cursor.getString(4));
                }
                int bitrate=0;
                try(var in=app.getContentResolver().openInputStream(android.net.Uri.parse(done.localUri))){
                    assertNotNull(in);byte[] b=new byte[65536];int n=in.read(b);
                    for(int i=0;i+3<n;i++){
                        int h=(b[i]&255)<<24|(b[i+1]&255)<<16|(b[i+2]&255)<<8|(b[i+3]&255);
                        if((h&0xffe00000)==0xffe00000 && ((h>>>19)&3)==3 && ((h>>>17)&3)==1 && ((h>>>10)&3)!=3){
                            int[] rates={0,32,40,48,56,64,80,96,112,128,160,192,224,256,320,0};
                            bitrate=rates[(h>>>12)&15]*1000;if(bitrate>0)break;
                        }
                    }
                }
                assertEquals(192000,bitrate);shot("05-new-mp3");
                var source=app.downloads.resolver.resolve(key);String output=done.localUri;String journalId=done.id;
                main(()->{app.downloads.start(manager,source);app.downloads.start(manager,source);return null;});
                SystemClock.sleep(700);
                var same=app.database.downloads().bySource(key);
                assertEquals(journalId,same.id);assertEquals(output,same.localUri);assertEquals(2,same.attempts);
                assertFalse(new File(app.getCacheDir(),"downloads/"+same.id+".part").exists());
                assertFalse(new File(app.getCacheDir(),"downloads/"+same.id+".encoded.part").exists());
                android.util.Log.i("Task09E","NEW_MP3 videoId="+id+" bytes="+same.bytes+" durationMs="+same.durationMs+" bitrate="+bitrate+" attempts=2 expiredCacheReplaced=true duplicateOutput=false mapping=false");
                // Return to the original player: its button must receive completion from the shared journal.
                main(()->{manager.finish();return null;});
                await("Player shows completed status",()->main(()->((TextView)player.findViewById(R.id.download)).getText().toString().equals(player.getString(R.string.download_done))),12000);
                shot("06-player-completed");
                shell("svc wifi disable");shell("svc data disable");
                await("Network disabled",()->app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null,10000);
                main(()->{app.playback.connect();player.findViewById(R.id.download).performClick();return null;});
                assertNotNull(test.waitForMonitorWithTimeout(nativeMonitor,12000));
                await("New file playing offline",()->main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing),12000);
                SystemClock.sleep(1300);shot("07-full-offline");
                String entry=main(()->app.playback.state().getValue().item.mediaId);
                main(()->{player.startActivity(new Intent(player,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));return null;});
                final MainActivity[] home=new MainActivity[1];scenario.onActivity(host->home[0]=host);
                await("Mini player visible",()->main(()->home[0].findViewById(R.id.mini_player).isShown()),8000);
                shot("08-mini-offline");
                shell("input keyevent KEYCODE_HOME");SystemClock.sleep(250);
                long a=main(()->app.playback.positionInItem(entry));SystemClock.sleep(1100);long b=main(()->app.playback.positionInItem(entry));assertTrue(b-a>650);
                shell("input keyevent KEYCODE_SLEEP");SystemClock.sleep(250);
                long c=main(()->app.playback.positionInItem(entry));SystemClock.sleep(1100);long d=main(()->app.playback.positionInItem(entry));assertTrue(d-c>650);
                assertTrue(app.getSystemService(android.app.NotificationManager.class).getActiveNotifications().length>0);
                android.util.Log.i("Task09E","OFFLINE_NEW_MP3 home="+a+"->"+b+" screenOff="+c+"->"+d+" mini=true notification=true");
            }finally{main(()->{observed.removeObserver(observer);app.playback.pauseNativePlayback();app.playback.disconnect();return null;});}
        }finally{
            shell("input keyevent KEYCODE_WAKEUP");shell("input keyevent KEYCODE_MENU");shell("svc wifi enable");shell("svc data enable");
            test.removeMonitor(ytMonitor);test.removeMonitor(managerMonitor);test.removeMonitor(nativeMonitor);
        }
    }
}
