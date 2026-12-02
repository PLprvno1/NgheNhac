package com.example.nghenhac.ui.download;
import android.net.Uri;import android.os.SystemClock;
import androidx.test.core.app.ActivityScenario;import androidx.test.ext.junit.runners.AndroidJUnit4;import androidx.test.platform.app.InstrumentationRegistry;import androidx.lifecycle.Observer;
import com.example.nghenhac.*;import com.example.nghenhac.app.MusicApplication;import com.example.nghenhac.data.download.*;
import org.junit.*;import org.junit.runner.RunWith;import java.io.*;import java.util.*;import java.util.concurrent.atomic.*;import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;import static androidx.test.espresso.action.ViewActions.click;import static androidx.test.espresso.matcher.ViewMatchers.withId;
@RunWith(AndroidJUnit4.class) public class Task13LiveTest{
 final android.app.Instrumentation test=InstrumentationRegistry.getInstrumentation();final MusicApplication app=MusicApplication.from(test.getTargetContext());
 final String address="https://upload.wikimedia.org/wikipedia/commons/c/ca/Chopin.Nocturne.Es-Dur.opus.9.2.ogg";
 void await(String message,java.util.function.BooleanSupplier condition,long timeout)throws Exception{long end=SystemClock.elapsedRealtime()+timeout;while(!condition.getAsBoolean()&&SystemClock.elapsedRealtime()<end)Thread.sleep(60);assertTrue(message,condition.getAsBoolean());}
 <T>T main(java.util.function.Supplier<T> f){var v=new AtomicReference<T>();test.runOnMainSync(()->v.set(f.get()));return v.get();}
 void shell(String cmd)throws Exception{try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(cmd))){byte[] b=new byte[2048];while(in.read(b)!=-1){}}}
 void assertSystemPlaying(String phase)throws Exception{try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand("dumpsys media_session"))){var bytes=new ByteArrayOutputStream();in.transferTo(bytes);String dump=bytes.toString("UTF-8");try(var out=new FileOutputStream(new File(app.getCacheDir(),"task13-session-"+phase+".txt"))){out.write(bytes.toByteArray());}assertTrue("System session must remain PLAYING at "+phase,dump.contains("state=PLAYING(3)"));}}
 void shot(String name)throws Exception{var b=test.getUiAutomation().takeScreenshot();try(var out=new FileOutputStream(new File(app.getCacheDir(),"task13-"+name+".png"))){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}b.recycle();}
 @Test public void newPermittedHttpsDownloadCancelRetryAndOfflinePlayback()throws Exception{
  var source=DownloadSourceResolver.userFile(address);assertNull("This must be a fresh task, not an old output",app.database.downloads().bySource(source.key()));
  long started=System.currentTimeMillis();var states=Collections.synchronizedSet(new LinkedHashSet<String>());var cancelled=new AtomicBoolean();
  Observer<List<DownloadTask>> observer=rows->{for(var row:rows)if(row.sourceKey.equals(source.key())){states.add(row.state);if((DownloadTask.DOWNLOADING.equals(row.state)||DownloadTask.CONVERTING.equals(row.state))&&cancelled.compareAndSet(false,true))app.downloads.cancel(row.id);}};
  try(ActivityScenario<DownloadManagerActivity> scenario=ActivityScenario.launch(DownloadManagerActivity.class)){
   main(()->{app.downloads.tasks().observeForever(observer);return null;});
   try{
    scenario.onActivity(host->DownloadUi.confirm(host,source));shot("01-confirm");onView(withId(R.id.start_download)).perform(click());
    await("First attempt cancelled",()->{var r=app.database.downloads().bySource(source.key());return r!=null&&DownloadTask.CANCELLED.equals(r.state);},45000);
    var first=app.database.downloads().bySource(source.key());assertEquals(1,first.attempts);
    await("Cancellation staging cleaned",()->!new File(app.getCacheDir(),"downloads/"+first.id+".part").exists()&&!new File(app.getCacheDir(),"downloads/"+first.id+".encoded.part").exists(),10000);shot("02-cancelled");
    scenario.onActivity(host->{app.downloads.retry(host,first);app.downloads.retry(host,first);});
    await("Retry completes or fails",()->{var r=app.database.downloads().byId(first.id);return r.attempts>=2 && (DownloadTask.COMPLETED.equals(r.state)||DownloadTask.FAILED.equals(r.state));},180000);
    var done=app.database.downloads().byId(first.id);assertEquals("Failure code: "+done.failure,DownloadTask.COMPLETED,done.state);assertEquals(2,done.attempts);assertTrue(done.completedAt>=started);
    scenario.onActivity(host->{app.downloads.start(host,source);app.downloads.start(host,source);});Thread.sleep(700);assertEquals(2,app.database.downloads().byId(done.id).attempts);assertEquals(done.localUri,app.database.downloads().byId(done.id).localUri);
    assertTrue(done.bytes>1000000);assertTrue(done.durationMs>200000&&done.durationMs<300000);assertEquals("audio/mpeg",done.mime);assertTrue(states.contains(DownloadTask.CONVERTING));
    try(var cursor=app.getContentResolver().query(Uri.parse(done.localUri),new String[]{"_size","is_pending","relative_path"},null,null,null)){assertNotNull(cursor);assertTrue(cursor.moveToFirst());assertEquals(done.bytes,cursor.getLong(0));assertEquals(0,cursor.getInt(1));assertEquals("Music/NgheNhac/",cursor.getString(2));}
    var tags=new android.media.MediaMetadataRetriever();try{tags.setDataSource(app,Uri.parse(done.localUri));assertEquals(done.title,tags.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE));assertTrue(Long.parseLong(tags.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION))>200000);}finally{tags.release();}
    shot("03-completed");
    shell("svc wifi disable");shell("svc data disable");await("Network disabled",()->app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null,10000);
    var player=new android.app.Instrumentation.ActivityMonitor(com.example.nghenhac.ui.player.AudioPlayerActivity.class.getName(),null,false);test.addMonitor(player);
    try{
     scenario.onActivity(host->com.example.nghenhac.ui.Ui.openLocalFirst(host,source.key(),()->fail("Must choose downloaded file without network")));
     assertNotNull(test.waitForMonitorWithTimeout(player,12000));await("Offline native plays",()->main(()->app.playback.state().getValue()!=null&&app.playback.state().getValue().playing),10000);
     long pos=main(()->app.playback.state().getValue().positionMs);Thread.sleep(1500);long later=main(()->app.playback.state().getValue().positionMs);assertTrue(later>pos+500);shot("04-offline-player");
     shell("input keyevent KEYCODE_HOME");Thread.sleep(1200);assertSystemPlaying("home");shell("input keyevent KEYCODE_SLEEP");Thread.sleep(1200);assertSystemPlaying("screen-off");shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");
     var json=new org.json.JSONObject().put("taskId",done.id).put("sourceKey",done.sourceKey).put("newDownload",true).put("createdAt",done.createdAt).put("testStartedAt",started).put("outputUri",done.localUri).put("bytes",done.bytes).put("durationMs",done.durationMs).put("title",done.title).put("artist",done.artist).put("album",done.album).put("states",new org.json.JSONArray(states)).put("attempts",done.attempts).put("offlineProgressFrom",pos).put("offlineProgressTo",later).put("background",true).put("screenOff",true);
     try(var out=new FileOutputStream(new File(app.getCacheDir(),"task13-live.json"))){out.write(json.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
     android.util.Log.i("Task13","LIVE_DOWNLOAD new=true cancelRetry=true duplicateIgnored=true conversion=true mediaStore=true offlineNative=true background=true screenOff=true bytes="+done.bytes+" durationMs="+done.durationMs);
    }finally{test.removeMonitor(player);}
   }finally{main(()->{app.downloads.tasks().removeObserver(observer);app.playback.pauseNativePlayback();return null;});}
  }finally{shell("svc wifi enable");shell("svc data enable");}
 }
}
