package com.example.nghenhac.playback.nativeaudio;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.download.OfflineMusicActivity;
import com.example.nghenhac.R;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
public class Task12OfflineOwnershipTest {
 @Test public void offlineMiniDoesNotExposeParkedNativeQueue() {
  var test=InstrumentationRegistry.getInstrumentation();
  var app=MusicApplication.from(test.getTargetContext());
  Object owner=new Object();
  try(ActivityScenario<OfflineMusicActivity> scenario=ActivityScenario.launch(OfflineMusicActivity.class)){
   long deadline=android.os.SystemClock.elapsedRealtime()+10000;
   var visible=new java.util.concurrent.atomic.AtomicBoolean();
   do {
    scenario.onActivity(host->visible.set(host.findViewById(R.id.mini).getVisibility()==View.VISIBLE));
    if(visible.get()) break;
    android.os.SystemClock.sleep(100);
   }while(android.os.SystemClock.elapsedRealtime()<deadline);
   assertTrue("Existing native session must be visible before online takes ownership",visible.get());
   scenario.onActivity(host->{
    app.playback.enterEmbeddedPlayback(owner,PlaybackOwnership.Source.YOUTUBE,()->{});
    assertEquals(View.GONE,host.findViewById(R.id.mini).getVisibility());
    app.playback.leaveEmbeddedPlayback(owner);
   });
  }finally{test.runOnMainSync(()->app.playback.leaveEmbeddedPlayback(owner));}
 }
}
