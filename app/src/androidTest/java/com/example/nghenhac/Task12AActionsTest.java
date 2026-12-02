package com.example.nghenhac;
import android.widget.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.personal.*;
import com.example.nghenhac.ui.library.*;
import com.example.nghenhac.ui.settings.*;
import org.junit.Test;import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
@RunWith(AndroidJUnit4.class)
public class Task12AActionsTest {
 final android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
 final MusicApplication app=MusicApplication.from(inst.getTargetContext());
 void button(int text){onView(withText(text)).perform(scrollTo(),click());}
 Object field(Object host,String name){try{var f=host.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(host);}catch(Exception e){throw new AssertionError(e);}}
 void shot(String name)throws Exception{var b=inst.getUiAutomation().takeScreenshot();try(var out=new java.io.FileOutputStream(new java.io.File(app.getCacheDir(),"task12a-"+name+".png"))){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}b.recycle();}
 @Test public void smartMixHasRealTracksRefreshPlayShuffleAndSaveDialog()throws Exception{
  try(ActivityScenario<PersonalizationActivity> scenario=ActivityScenario.launch(PersonalizationActivity.class)){
   Thread.sleep(1500);
   scenario.onActivity(host->{var tracks=(java.util.List<com.example.nghenhac.domain.model.MusicTrack>)field(host,"snapshot");assertFalse(tracks.isEmpty());assertEquals(tracks.size(),tracks.stream().map(t->t.key.storageKey()).distinct().count());});
   button(R.string.polish_smart_refresh);Thread.sleep(700);button(R.string.polish_smart_play_all);Thread.sleep(500);
   androidx.test.espresso.Espresso.pressBack();Thread.sleep(450);button(R.string.polish_smart_shuffle);Thread.sleep(500);androidx.test.espresso.Espresso.pressBack();Thread.sleep(450);
   button(R.string.polish_smart_save);onView(withId(R.id.playlist_name)).perform(replaceText("TASK12A Cancelled"),androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
   onView(withId(android.R.id.button2)).perform(click());shot("05-smart-mix");
  }finally{inst.runOnMainSync(()->app.playback.pauseNativePlayback());}
 }
 @Test public void wrappedUsesRealHistoryAllPagesPeriodAndReplay()throws Exception{
  try(ActivityScenario<WrappedActivity> scenario=ActivityScenario.launch(WrappedActivity.class)){
   Thread.sleep(1200);scenario.onActivity(host->{var root=(android.view.ViewGroup)host.findViewById(android.R.id.content);findSpinner(root).setSelection(3);});Thread.sleep(700);
   scenario.onActivity(host->{assertNotNull(field(host,"stats"));});
   for(int i=1;i<=5;i++){button(R.string.polish_wrapped_next);final int page=i;scenario.onActivity(host->assertEquals(page,field(host,"page")));}
   button(R.string.polish_wrapped_previous);scenario.onActivity(host->assertEquals(4,field(host,"page")));
   button(R.string.polish_wrapped_replay);scenario.onActivity(host->assertEquals(0,field(host,"page")));shot("06-wrapped");
  }
 }
 Spinner findSpinner(android.view.View v){if(v instanceof Spinner s)return s;if(v instanceof android.view.ViewGroup g)for(int i=0;i<g.getChildCount();i++){var x=findSpinner(g.getChildAt(i));if(x!=null)return x;}return null;}
 @Test public void settingsActionsNavigateAndReturn()throws Exception{
  try(ActivityScenario<SettingsActivity> scenario=ActivityScenario.launch(SettingsActivity.class)){
   for(int id:new int[]{R.id.personalization,R.id.wrapped,R.id.library,R.id.downloads,R.id.equalizer,R.id.visualizer,R.id.about}){
    onView(withId(id)).perform(scrollTo(),click());Thread.sleep(350);
    var name=new java.util.concurrent.atomic.AtomicReference<String>();
    inst.runOnMainSync(()->name.set(androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED).iterator().next().getClass().getSimpleName()));
    assertNotEquals("SettingsActivity",name.get());android.util.Log.i("Task12A","SETTINGS action="+id+" opened="+name.get());
    androidx.test.espresso.Espresso.pressBack();Thread.sleep(450);
   }
   onView(isRoot()).perform(swipeUp());Thread.sleep(350);onView(withId(R.id.privacy)).perform(click()); onView(withId(android.R.id.button2)).perform(click()); shot("07-settings");
  }
 }
 @Test public void homeShortcutsAndPlayerButtons()throws Exception{
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   onView(withId(R.id.nav_home)).perform(click());
   for(int id:new int[]{R.id.quick_downloads,R.id.quick_recent,R.id.daily_mix}){
    onView(withId(id)).perform(scrollTo(),click());Thread.sleep(400);androidx.test.espresso.Espresso.pressBack();Thread.sleep(450);
   }
   var tracks=app.repository.localTracks().subList(0,2);
   scenario.onActivity(host->app.playback.playCollection(tracks,0,false));Thread.sleep(900);
   onView(withId(R.id.mini_toggle)).perform(click());Thread.sleep(200);
   scenario.onActivity(host->assertFalse(app.playback.state().getValue().willPlay));
   onView(withId(R.id.mini_toggle)).perform(click());onView(withId(R.id.mini_details)).perform(click());Thread.sleep(400);
   for(int id:new int[]{R.id.next,R.id.previous,R.id.shuffle,R.id.repeat})onView(withId(id)).perform(scrollTo(),click());
   onView(withId(R.id.seek)).perform(scrollTo(),swipeRight());
   onView(withId(R.id.open_queue)).perform(scrollTo(),click());Thread.sleep(300);shot("09-queue-ui");
   androidx.test.espresso.Espresso.pressBack();Thread.sleep(450);onView(withId(R.id.toggle)).perform(scrollTo(),click());
  }finally{inst.runOnMainSync(()->app.playback.pauseNativePlayback());}
 }
 @Test public void historyActualRowStartsPlayback()throws Exception{
  try(ActivityScenario<ListeningHistoryActivity> scenario=ActivityScenario.launch(ListeningHistoryActivity.class)){
   Thread.sleep(800);
   onView(Task12AFlowTest.first(org.hamcrest.Matchers.allOf(withId(R.id.name),isDisplayed(),org.hamcrest.Matchers.not(withText(R.string.personal_history_today))))).perform(click());
   Thread.sleep(700);
   var playing=new java.util.concurrent.atomic.AtomicBoolean();inst.runOnMainSync(()->playing.set(app.playback.state().getValue().playing));assertTrue(playing.get());shot("08-history-play");
  }finally{inst.runOnMainSync(()->app.playback.pauseNativePlayback());}
 }
}
