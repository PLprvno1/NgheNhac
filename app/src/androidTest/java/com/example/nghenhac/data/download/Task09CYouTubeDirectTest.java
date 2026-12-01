package com.example.nghenhac.data.download;

import android.app.Instrumentation;
import android.os.SystemClock;
import android.webkit.WebView;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.resolver.*;
import com.example.nghenhac.domain.model.*;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task09CYouTubeDirectTest {
    private final Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private <T>T main(Supplier<T> action){
        var result=new AtomicReference<T>();test.runOnMainSync(()->result.set(action.get()));return result.get();
    }
    private void await(String title,BooleanSupplier value,long ms){
        long end=SystemClock.elapsedRealtime()+ms;
        while(SystemClock.elapsedRealtime()<end){if(value.getAsBoolean())return;SystemClock.sleep(70);}
        fail(title);
    }
    private String logcat()throws Exception{
        try(var input=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand("logcat -d -s Task09C:I '*:S'"))){
            var bytes=new ByteArrayOutputStream();byte[] block=new byte[4096];int n;
            while((n=input.read(block))!=-1)bytes.write(block,0,n);
            return bytes.toString("UTF-8");
        }
    }
    private void shot(String name)throws Exception{
        var bitmap=test.getUiAutomation().takeScreenshot();assertNotNull(bitmap);
        try(var out=new FileOutputStream(new File(app.getCacheDir(),"09c-"+name+".png"))){
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);
        }finally{bitmap.recycle();}
    }
    @Test public void actualPlayerClickInvokesAndroidYoutubeExtractorWithoutMapping() throws Exception{
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task09cLive")));
        assertTrue(BuildConfig.YOUTUBE_DIRECT_RESOLVER_ENABLED);
        var baseline=app.database.downloads().completed().size();
        String id="vxZL0Fizx-E";
        var track=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,id),"Fugue No. 2 in C minor, BWV 847","Kimiko Ishizaka",
            null,null,null,null,MusicTrack.Availability.UNKNOWN);
        var monitor=new Instrumentation.ActivityMonitor(YouTubePlayerActivity.class.getName(),null,false);
        test.addMonitor(monitor);
        try(ActivityScenario<MainActivity> main=ActivityScenario.launch(MainActivity.class)){
            main.onActivity(host->YouTubePlayerActivity.open(host,track,Arrays.asList(track)));
            var player=(YouTubePlayerActivity)test.waitForMonitorWithTimeout(monitor,10000);assertNotNull(player);
            await("IFrame ready",()->main(()->((TextView)player.findViewById(R.id.player_status)).getText().toString()
                .equals(player.getString(R.string.player_ready))),25000);
            SystemClock.sleep(1000);
            assertEquals(player.getString(R.string.download_mp3),main(()->((TextView)player.findViewById(R.id.download)).getText().toString()));
            shot("01-direct-player");
            int start=logcat().length();
            main(()->player.findViewById(R.id.download).performClick());
            String result=null;
            long until=SystemClock.elapsedRealtime()+50000;
            while(SystemClock.elapsedRealtime()<until){
                String tail=logcat();tail=tail.substring(Math.min(start,tail.length()));
                for(String line:tail.split("\n")){
                    int pos=line.indexOf("DIRECT_RESULT ");
                    if(pos>=0){result=line.substring(pos+"DIRECT_RESULT ".length()).trim();break;}
                }
                if(result!=null)break;SystemClock.sleep(200);
            }
            assertNotNull("Need actual Android extractor result",result);
            var json=new JSONObject(result);
            assertTrue(json.has("status"));
            try(var out=new FileOutputStream(new File(app.getCacheDir(),"09c-result.json"))){
                out.write(json.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            shot("02-direct-result");
            assertEquals("No static mapping/cached file may become the result",baseline,app.database.downloads().completed().size());
            android.util.Log.i("Task09C","PROBE_TEST status="+json.optString("status")+" stage="+json.optString("stage")+" code="+json.optString("code")+" newMp3=0 mappingFallback=false");
            // This test verifies an attempt/result, NOT end-to-end download success.
        }finally{test.removeMonitor(monitor);}
    }
    @Test public void directUrlProducesNewMp3OnAndroid()throws Exception{
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task09cDownload")));
        assertTrue(BuildConfig.YOUTUBE_DIRECT_RESOLVER_ENABLED);
        String id="vxZL0Fizx-E",key=YouTubeDirectDescriptor.PREFIX+id;
        assertNull("No cached direct output may count",app.database.downloads().bySource(key));
        long started=System.currentTimeMillis();
        var track=new MusicTrack(new TrackKey(MusicSource.YOUTUBE,id),"Fugue No. 2 in C minor, BWV 847","Kimiko Ishizaka",
            null,null,null,null,MusicTrack.Availability.UNKNOWN);
        var monitor=new Instrumentation.ActivityMonitor(YouTubePlayerActivity.class.getName(),null,false);
        var nativeMonitor=new Instrumentation.ActivityMonitor(com.example.nghenhac.ui.player.AudioPlayerActivity.class.getName(),null,false);
        test.addMonitor(monitor);test.addMonitor(nativeMonitor);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(host->YouTubePlayerActivity.open(host,track,Arrays.asList(track)));
            var player=(YouTubePlayerActivity)test.waitForMonitorWithTimeout(monitor,10000);assertNotNull(player);
            await("IFrame ready",()->main(()->((TextView)player.findViewById(R.id.player_status)).getText().toString()
                .equals(player.getString(R.string.player_ready))),25000);
            SystemClock.sleep(1000);
            main(()->player.findViewById(R.id.download).performClick());
            var start=new AtomicReference<android.view.View>();
            long limit=SystemClock.elapsedRealtime()+45000;
            while(SystemClock.elapsedRealtime()<limit && start.get()==null){
                androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withId(R.id.start_download))
                    .check((view,error)->{if(error==null)start.set(view);});
                if(start.get()==null)SystemClock.sleep(100);
            }
            assertNotNull("Need validated first-party descriptor, not mapping",start.get());
            shot("03-first-party-confirm");
            main(()->start.get().performClick());
            await("direct journal row",()->app.database.downloads().bySource(key)!=null,10000);
            main(()->{com.example.nghenhac.ui.download.DownloadManagerActivity.open(player);return null;});
            var states=Collections.synchronizedSet(new LinkedHashSet<String>());
            androidx.lifecycle.Observer<List<DownloadTask>> observe=rows->{for(var row:rows)if(key.equals(row.sourceKey))states.add(row.state);};
            main(()->{app.downloads.tasks().observeForever(observe);return null;});
            DownloadTask row=null;boolean picture=false;limit=SystemClock.elapsedRealtime()+90000;
            try{
                while(SystemClock.elapsedRealtime()<limit){
                    row=app.database.downloads().bySource(key);
                    if(row!=null){
                        states.add(row.state);
                        if(!picture && (DownloadTask.DOWNLOADING.equals(row.state)||DownloadTask.CONVERTING.equals(row.state))){
                            shot("04-direct-progress");picture=true;
                        }
                        if(DownloadTask.terminal(row.state))break;
                    }
                    SystemClock.sleep(50);
                }
            }finally{main(()->{app.downloads.tasks().removeObserver(observe);return null;});}
            assertNotNull(row);
            android.util.Log.i("Task09C","DOWNLOAD_OUTCOME state="+row.state+" failure="+row.failure+" bytes="+row.bytes+" states="+states);
            assertEquals("First-party source must create a real file; failure="+row.failure,DownloadTask.COMPLETED,row.state);
            assertTrue(row.createdAt>=started);assertEquals("",row.url);assertEquals("audio/mpeg",row.mime);
            assertTrue(states.contains(DownloadTask.CONVERTING));
            int bitrate=0;
            try(var input=app.getContentResolver().openInputStream(android.net.Uri.parse(row.localUri))){
                assertNotNull(input);byte[] bytes=new byte[65536];int n=input.read(bytes);
                for(int i=0;i+3<n;i++){
                    int h=(bytes[i]&255)<<24|(bytes[i+1]&255)<<16|(bytes[i+2]&255)<<8|(bytes[i+3]&255);
                    if((h&0xffe00000)==0xffe00000 && ((h>>>19)&3)==3 && ((h>>>17)&3)==1 && ((h>>>10)&3)!=3){
                        int[] rates={0,32,40,48,56,64,80,96,112,128,160,192,224,256,320,0};
                        bitrate=rates[(h>>>12)&15]*1000;if(bitrate>0)break;
                    }
                }
            }
            assertEquals(192000,bitrate);
            try(var cursor=app.getContentResolver().query(android.net.Uri.parse(row.localUri),
                    new String[]{"relative_path","_size","is_pending"},null,null,null)){
                assertNotNull(cursor);assertTrue(cursor.moveToFirst());assertEquals("Music/NgheNhac/",cursor.getString(0));
                assertEquals(row.bytes,cursor.getLong(1));assertEquals(0,cursor.getInt(2));
            }
            android.util.Log.i("Task09C","MP3_NEW bytes="+row.bytes+" bitrate="+bitrate+" durationMs="+row.durationMs+" mapping=false locatorInRoom=false");
            shot("05-direct-completed");
            String target=row.trackKey;
            try{
                shell("svc wifi disable");shell("svc data disable");
                await("offline",()->app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null,10000);
                main(()->{app.playback.connect();com.example.nghenhac.ui.download.OfflineMusicActivity.open(player,target,false);return null;});
                assertNotNull(test.waitForMonitorWithTimeout(nativeMonitor,12000));
                await("native audio",()->main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing),10000);
                shot("06-direct-offline");
                String entry=main(()->app.playback.state().getValue().item.mediaId);
                shell("input keyevent KEYCODE_HOME");SystemClock.sleep(300);
                long a=main(()->app.playback.positionInItem(entry));SystemClock.sleep(1000);long b=main(()->app.playback.positionInItem(entry));
                assertTrue(b-a>650);
                shell("input keyevent KEYCODE_SLEEP");SystemClock.sleep(350);
                long c=main(()->app.playback.positionInItem(entry));SystemClock.sleep(1000);long d=main(()->app.playback.positionInItem(entry));
                assertTrue(d-c>650);
                assertTrue(app.getSystemService(android.app.NotificationManager.class).getActiveNotifications().length>0);
                android.util.Log.i("Task09C","OFFLINE_BACKGROUND homePositionA="+a+" homePositionB="+b+" screenOffA="+c+" screenOffB="+d+" notification=true");
            }finally{
                main(()->{app.playback.pauseNativePlayback();app.playback.disconnect();return null;});
                shell("input keyevent KEYCODE_WAKEUP");shell("input keyevent KEYCODE_MENU");
                shell("svc wifi enable");shell("svc data enable");
            }
        }finally{test.removeMonitor(monitor);test.removeMonitor(nativeMonitor);}
    }
    private void shell(String command)throws Exception{
        try(var input=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(command))){
            byte[] block=new byte[4096];while(input.read(block)!=-1){}
        }
    }

}
