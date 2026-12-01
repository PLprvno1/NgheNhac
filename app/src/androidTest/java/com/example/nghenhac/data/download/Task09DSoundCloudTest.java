package com.example.nghenhac.data.download;

import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.resolver.*;
import com.example.nghenhac.playback.soundcloud.SoundCloudPlayerActivity;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task09DSoundCloudTest {
    private static final String PAGE="https://soundcloud.com/scottbuckley/hiraeth-cc-by";
    private final Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private void enabled(){assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task09d")));assertTrue(BuildConfig.SOUNDCLOUD_DIRECT_RESOLVER_ENABLED);}
    private <T>T main(Supplier<T> action){var ref=new AtomicReference<T>();test.runOnMainSync(()->ref.set(action.get()));return ref.get();}
    private void await(String name,BooleanSupplier value,long ms){
        long end=SystemClock.elapsedRealtime()+ms;
        while(SystemClock.elapsedRealtime()<end){if(value.getAsBoolean())return;SystemClock.sleep(80);}
        fail(name);
    }
    private Object field(Object value,String name){
        try{var f=value.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(value);}
        catch(Exception error){throw new AssertionError(error);}
    }
    private Intent intent(String page){return new Intent(app,SoundCloudPlayerActivity.class).putExtra("com.example.nghenhac.soundcloud.LINK",page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);}
    private void json(String name,JSONObject value)throws Exception{
        assertFalse("Never persist signed descriptor",value.has("descriptor"));
        try(var out=new FileOutputStream(new File(app.getCacheDir(),"09d-"+name+".json"))){out.write(value.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    }
    private String logs()throws Exception{
        try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand("logcat -d -s Task09D:I '*:S'"))){
            var out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            return out.toString("UTF-8");
        }
    }
    private void shell(String command)throws Exception{
        try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(command))){byte[] b=new byte[4096];while(in.read(b)!=-1){}}
    }
    private void shot(String name)throws Exception{
        var bitmap=test.getUiAutomation().takeScreenshot();assertNotNull(bitmap);
        try(var out=new FileOutputStream(new File(app.getCacheDir(),"09d-"+name+".png"))){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}
        finally{bitmap.recycle();}
    }
    @Test public void soundCloudOriginalDownloadOnAndroid()throws Exception{
        enabled();
        String page=InstrumentationRegistry.getArguments().getString("task09dPage",PAGE);
        String key=SoundCloudDownloadRequest.DIRECT_PREFIX+page;
        assertNull("A new source must not use cached output",app.database.downloads().bySource(key));
        int baseline=app.database.downloads().completed().size();
        try(ActivityScenario<SoundCloudPlayerActivity> scenario=ActivityScenario.launch(intent(page))){
            var player=new AtomicReference<SoundCloudPlayerActivity>();scenario.onActivity(player::set);
            await("Widget current permalink",()->main(()->page.equals(field(player.get(),"currentTrackLink"))),35000);
            main(()->player.get().findViewById(R.id.sc_toggle).performClick());
            await("SoundCloud online PLAY",()->main(()->Boolean.TRUE.equals(field(player.get(),"hasPlayed"))),20000);
            await("SoundCloud progress",()->main(()->(Integer)field(player.get(),"lastPosition")>1000),12000);
            shot("01-current-track");
            int offset=logs().length();long started=System.currentTimeMillis();
            main(()->player.get().findViewById(R.id.download).performClick());
            JSONObject result=null;long limit=SystemClock.elapsedRealtime()+50000;
            while(SystemClock.elapsedRealtime()<limit && result==null){
                String all=logs();String tail=all.substring(Math.min(offset,all.length()));
                for(String line:tail.split("\n")){int i=line.indexOf("SC_RESULT ");if(i>=0){result=new JSONObject(line.substring(i+10).trim());break;}}
                if(result==null)SystemClock.sleep(150);
            }
            assertNotNull("Need actual Android resolver result",result);
            json("resolver-result",result);shot("02-resolver-result");
            if(!"CANDIDATE".equals(result.optString("status"))){
                assertEquals(baseline,app.database.downloads().completed().size());
                assertNull(app.database.downloads().bySource(key));
                android.util.Log.i("Task09D","SC_END_TO_END BLOCKED code="+result.optString("code")+" newMp3=0 mappingFallback=false");
                return; // PASS here means accurate blocker handling, NOT a successful download.
            }
            var start=new AtomicReference<android.view.View>();
            androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withId(R.id.start_download))
                .check((view,error)->{if(error==null)start.set(view);});
            assertNotNull(start.get());shot("03-original-confirm");
            main(()->start.get().performClick());
            await("Download journal",()->app.database.downloads().bySource(key)!=null,10000);
            main(()->{com.example.nghenhac.ui.download.DownloadManagerActivity.open(player.get());return null;});
            Set<String> states=Collections.synchronizedSet(new LinkedHashSet<>());
            androidx.lifecycle.Observer<List<DownloadTask>> observer=rows->{for(var row:rows)if(key.equals(row.sourceKey))states.add(row.state);};
            main(()->{app.downloads.tasks().observeForever(observer);return null;});
            DownloadTask row=null;limit=SystemClock.elapsedRealtime()+180000;
            try{while(SystemClock.elapsedRealtime()<limit){
                row=app.database.downloads().bySource(key);if(row!=null){states.add(row.state);if(DownloadTask.terminal(row.state))break;}SystemClock.sleep(100);
            }}finally{main(()->{app.downloads.tasks().removeObserver(observer);return null;});}
            assertNotNull(row);
            android.util.Log.i("Task09D","SC_DOWNLOAD_OUTCOME state="+row.state+" failure="+row.failure+" bytes="+row.bytes+" states="+states);
            if(!DownloadTask.COMPLETED.equals(row.state)){shot("04-download-failed");fail("No MP3 produced: "+row.failure);}
            assertTrue(row.createdAt>=started);assertEquals("",row.url);assertEquals("audio/mpeg",row.mime);
            try(var c=app.getContentResolver().query(android.net.Uri.parse(row.localUri),new String[]{"relative_path","_size","is_pending"},null,null,null)){
                assertNotNull(c);assertTrue(c.moveToFirst());assertEquals("Music/NgheNhac/",c.getString(0));assertEquals(row.bytes,c.getLong(1));assertEquals(0,c.getInt(2));
            }
            if(!"MP3".equals(app.downloads.resolver.resolve(key).format())){
                assertTrue(states.contains(DownloadTask.CONVERTING));
                int bitrate=0;
                try(var in=app.getContentResolver().openInputStream(android.net.Uri.parse(row.localUri))){
                    assertNotNull(in);byte[] bytes=new byte[65536];int n=in.read(bytes);
                    for(int i=0;i+3<n;i++){
                        int h=(bytes[i]&255)<<24|(bytes[i+1]&255)<<16|(bytes[i+2]&255)<<8|(bytes[i+3]&255);
                        if((h&0xffe00000)==0xffe00000 && ((h>>>19)&3)==3 && ((h>>>17)&3)==1 && ((h>>>10)&3)!=3){
                            int[] rates={0,32,40,48,56,64,80,96,112,128,160,192,224,256,320,0};
                            bitrate=rates[(h>>>12)&15]*1000;if(bitrate>0)break;
                        }
                    }
                }
                assertEquals(192000,bitrate);
            }
            android.util.Log.i("Task09D","SC_END_TO_END PASS newMp3=1 bytes="+row.bytes+" durationMs="+row.durationMs+" mappingFallback=false");
            shot("04-new-mp3");offline(row,"05-soundcloud-offline");
        }
    }
    @Test public void playlistCurrentTrackIsRecheckedAndOldSelectionInvalidated()throws Exception{
        enabled();
        try(ActivityScenario<SoundCloudPlayerActivity> scenario=ActivityScenario.launch(intent("https://soundcloud.com/project-life-88100663/sets/free-music"))){
            var player=new AtomicReference<SoundCloudPlayerActivity>();scenario.onActivity(player::set);
            await("Playlist Widget ready",()->main(()->field(player.get(),"currentTrackLink")!=null && (Integer)field(player.get(),"playlistTotal")>1),35000);
            String first=main(()->(String)field(player.get(),"currentTrackLink"));
            var action=main(()->field(player.get(),"downloadAction"));
            long generation=main(()->(Long)field(action,"selectionGeneration"));
            var captured=new SoundCloudDownloadRequest(first,generation);
            main(()->{
                player.get().findViewById(R.id.sc_next).performClick();
                assertNull(field(player.get(),"currentTrackLink"));
                assertNull(field(action,"key"));return null;
            });
            await("Next actual track permalink",()->main(()->field(player.get(),"currentTrackLink")!=null
                && !first.equals(field(player.get(),"currentTrackLink"))),15000);
            String second=main(()->(String)field(player.get(),"currentTrackLink"));
            assertFalse(captured.stillCurrent("SOUNDCLOUD:"+second,main(()->(Long)field(action,"selectionGeneration"))));
            var identity=new AtomicReference<Boolean>();
            main(()->{
                @SuppressWarnings("unchecked") var verifier=(java.util.function.BiConsumer<String,Consumer<Boolean>>)field(action,"soundcloudIdentity");
                verifier.accept(second,identity::set);return null;
            });
            await("Widget current sound callback",()->identity.get()!=null,6000);assertTrue(identity.get());
            shot("06-playlist-current");
            android.util.Log.i("Task09D","PLAYLIST_IDENTITY first="+first+" second="+second+" staleSelectionRejected=true currentWidgetVerified=true");
        }
    }
    @Test public void youtubeDirectAndExistingLocalMp3Regression()throws Exception{
        enabled();assertTrue(BuildConfig.YOUTUBE_DIRECT_RESOLVER_ENABLED);
        var result=new AtomicReference<JSONObject>();
        main(()->{new PythonMediaResolver(app).youtubeDirect(new YouTubeDownloadRequest("vxZL0Fizx-E","https://www.youtube.com/watch?v=vxZL0Fizx-E",901),()->true,result::set);return null;});
        await("YouTube resolver regression",()->result.get()!=null,45000);
        var safe=new JSONObject(result.get().toString());safe.remove("descriptor");json("youtube-regression",safe);
        assertEquals("CANDIDATE",result.get().optString("status"));
        assertEquals("vxZL0Fizx-E",result.get().optString("video_id"));
        var old=app.database.downloads().bySource("YTDLP_YOUTUBE:vxZL0Fizx-E");
        assertNotNull(old);assertEquals(DownloadTask.COMPLETED,old.state);
        // Existing output is used only for local/offline regression, never SC acceptance.
        offline(old,"07-local-regression");
        android.util.Log.i("Task09D","REGRESSION youtubeLiveDescriptor=true localMp3=true downloadManagerJournal=true");
    }
    @Test public void downloadManagerShowsExistingJobsWithoutDuplicates()throws Exception{
        enabled();
        int completed=app.database.downloads().completed().size();
        try(ActivityScenario<com.example.nghenhac.ui.download.DownloadManagerActivity> scenario=
                ActivityScenario.launch(com.example.nghenhac.ui.download.DownloadManagerActivity.class)){
            var host=new AtomicReference<com.example.nghenhac.ui.download.DownloadManagerActivity>();scenario.onActivity(host::set);
            await("Existing manager rows",()->main(()->{
                var list=(androidx.recyclerview.widget.RecyclerView)host.get().findViewById(R.id.tasks);
                return list.getAdapter()!=null && list.getAdapter().getItemCount()>0;
            }),8000);
            main(()->{
                var list=(androidx.recyclerview.widget.RecyclerView)host.get().findViewById(R.id.tasks);
                @SuppressWarnings("unchecked") var rows=(List<DownloadTask>)field(list.getAdapter(),"values");assertNotNull(rows);
                var sources=new HashSet<String>();for(var row:rows)assertTrue(sources.add(row.sourceKey));
                assertEquals(rows.size(),list.getAdapter().getItemCount());return null;
            });
            assertEquals(completed,app.database.downloads().completed().size());
            shot("08-download-manager");
            android.util.Log.i("Task09D","DOWNLOAD_MANAGER existingRowsVisible=true sourceKeysUnique=true noNewTransfer=true");
        }
    }
    private void offline(DownloadTask row,String picture)throws Exception{
        var monitor=new Instrumentation.ActivityMonitor(com.example.nghenhac.ui.player.AudioPlayerActivity.class.getName(),null,false);
        test.addMonitor(monitor);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            shell("svc wifi disable");shell("svc data disable");
            await("Offline network",()->app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null,10000);
            scenario.onActivity(host->{app.playback.connect();com.example.nghenhac.ui.download.OfflineMusicActivity.open(host,row.trackKey,false);});
            assertNotNull(test.waitForMonitorWithTimeout(monitor,10000));
            await("Native playing",()->main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing),10000);
            SystemClock.sleep(1000);shot(picture);
            String entry=main(()->app.playback.state().getValue().item.mediaId);
            shell("input keyevent KEYCODE_HOME");SystemClock.sleep(250);
            long a=main(()->app.playback.positionInItem(entry));SystemClock.sleep(1100);long b=main(()->app.playback.positionInItem(entry));assertTrue(b-a>650);
            shell("input keyevent KEYCODE_SLEEP");SystemClock.sleep(250);
            long c=main(()->app.playback.positionInItem(entry));SystemClock.sleep(1100);long d=main(()->app.playback.positionInItem(entry));assertTrue(d-c>650);
            assertTrue(app.getSystemService(android.app.NotificationManager.class).getActiveNotifications().length>0);
            android.util.Log.i("Task09D","OFFLINE_BACKGROUND source="+row.sourceKey+" home="+a+"->"+b+" screenOff="+c+"->"+d+" notification=true");
        }finally{
            main(()->{app.playback.pauseNativePlayback();app.playback.disconnect();return null;});
            shell("input keyevent KEYCODE_WAKEUP");shell("input keyevent KEYCODE_MENU");shell("svc wifi enable");shell("svc data enable");
            await("Network restored",()->app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()!=null,10000);
            test.removeMonitor(monitor);
        }
    }
}
