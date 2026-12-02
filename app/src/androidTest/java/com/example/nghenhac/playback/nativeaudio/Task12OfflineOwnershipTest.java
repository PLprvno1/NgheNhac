package com.example.nghenhac.playback.nativeaudio;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.download.OfflineMusicActivity;
import com.example.nghenhac.R;
import android.view.View;
import android.net.Uri;
import com.example.nghenhac.TestAudioFixture;
import com.example.nghenhac.data.local.LocalMusicProvider;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
@androidx.test.filters.SdkSuppress(minSdkVersion = 29)
public class Task12OfflineOwnershipTest {
 @Test public void offlineMiniDoesNotExposeParkedNativeQueue() throws Exception {
  var test=InstrumentationRegistry.getInstrumentation();
  var app=MusicApplication.from(test.getTargetContext());
  Object owner=new Object();
  Uri fixture=TestAudioFixture.create(app,"Task14 ownership test","NgheNhacOwnershipTest",30,440);
  var track=LocalMusicProvider.track(fixture,"Ownership test",null,null,30000L);
  try(ActivityScenario<OfflineMusicActivity> scenario=ActivityScenario.launch(OfflineMusicActivity.class)){
   scenario.onActivity(host->app.playback.play(java.util.List.of(track),track));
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
  }finally{
   test.runOnMainSync(()->{app.playback.leaveEmbeddedPlayback(owner);app.playback.pauseNativePlayback();});
   app.libraryWorker.submit(()->{}).get(10,java.util.concurrent.TimeUnit.SECONDS);
   app.database.getOpenHelper().getWritableDatabase().execSQL(
    "DELETE FROM local_tracks WHERE trackKey=?",new Object[]{track.key.storageKey()});
   app.getContentResolver().delete(fixture,null,null);
  }
 }
}
