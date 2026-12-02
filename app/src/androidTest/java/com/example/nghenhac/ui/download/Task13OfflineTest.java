package com.example.nghenhac.ui.download;
import androidx.test.core.app.ActivityScenario;import androidx.test.ext.junit.runners.AndroidJUnit4;import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.*;import com.example.nghenhac.app.MusicApplication;import com.example.nghenhac.data.download.*;
import org.junit.Test;import org.junit.runner.RunWith;import java.io.*;import java.util.concurrent.atomic.*;import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class) public class Task13OfflineTest{
 final android.app.Instrumentation test=InstrumentationRegistry.getInstrumentation();final MusicApplication app=MusicApplication.from(test.getTargetContext());
 void shell(String cmd)throws Exception{try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(cmd))){while(in.read()!=-1){}}}
 boolean pythonStarted()throws Exception{try{return (boolean)Class.forName("com.chaquo.python.Python").getMethod("isStarted").invoke(null);}catch(ClassNotFoundException absent){return false;}}
 @Test public void newTask13FileUsesLocalFirstWithoutNetworkOrPython()throws Exception{
  var source=DownloadSourceResolver.userFile("https://upload.wikimedia.org/wikipedia/commons/c/ca/Chopin.Nocturne.Es-Dur.opus.9.2.ogg");
  var row=app.database.downloads().bySource(source.key());assertNotNull("Fresh Task13 output required",row);assertEquals(DownloadTask.COMPLETED,row.state);assertFalse(pythonStarted());
  var monitor=new android.app.Instrumentation.ActivityMonitor(com.example.nghenhac.ui.player.AudioPlayerActivity.class.getName(),null,false);test.addMonitor(monitor);
  try{
   shell("svc wifi disable");shell("svc data disable");Thread.sleep(1200);
   try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
    scenario.onActivity(host->com.example.nghenhac.ui.Ui.openLocalFirst(host,source.key(),()->fail("Online fallback forbidden while output exists")));
    assertNotNull(test.waitForMonitorWithTimeout(monitor,12000));Thread.sleep(1200);
    var matches=new AtomicBoolean();test.runOnMainSync(()->matches.set(app.playback.state().getValue().playing && row.trackKey.equals(com.example.nghenhac.playback.nativeaudio.QueueMedia.trackKey(app.playback.state().getValue().item))));
    assertTrue(matches.get());assertFalse(pythonStarted());
    var b=test.getUiAutomation().takeScreenshot();try(var out=new FileOutputStream(new File(app.getCacheDir(),"task13-offline-"+(BuildConfig.PYTHON_RESOLVER_ENABLED?"demo":"standard")+".png"))){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}b.recycle();
    android.util.Log.i("Task13","LOCAL_FIRST freshTask13Output=true profile="+(BuildConfig.PYTHON_RESOLVER_ENABLED?"demo":"standard")+" pythonStarted=false playing=true");
   }
  }finally{test.runOnMainSync(()->app.playback.pauseNativePlayback());test.removeMonitor(monitor);shell("svc wifi enable");shell("svc data enable");}
 }
}
