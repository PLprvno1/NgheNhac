package com.example.nghenhac;
import android.view.View;
import android.widget.*;
import android.content.Intent;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.library.*;
import com.example.nghenhac.ui.download.OfflineMusicActivity;
import org.junit.*;
import org.junit.runner.RunWith;
import org.hamcrest.*;
import android.view.View;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
@RunWith(AndroidJUnit4.class)
public class Task12AFlowTest {
 final android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
 final MusicApplication app=MusicApplication.from(inst.getTargetContext());
 static Matcher<View> first(Matcher<View> matcher){return new BaseMatcher<View>(){
  boolean found;public boolean matches(Object v){if(!found && matcher.matches(v)){found=true;return true;}return false;}
  public void describeTo(Description d){d.appendText("first ").appendDescriptionOf(matcher);}
 };}
 void tap(int id){onView(withId(id)).perform(click());}
 private void openPlaylistEditor() {
  onView(Matchers.allOf(withId(R.id.create), isDisplayed())).perform(new ViewAction() {
   @Override public Matcher<View> getConstraints() {
    return Matchers.allOf(isDisplayed(), isEnabled(), isClickable());
   }

   @Override public String getDescription() {
    return "activate the visible create-playlist button";
   }

   @Override public void perform(UiController controller, View view) {
    controller.loopMainThreadForAtLeast(350);
    assertTrue(view.performClick());
    controller.loopMainThreadUntilIdle();
   }
  });
 }

 void text(int id,String value){
  long until=android.os.SystemClock.elapsedRealtime()+5000;
  var target=onView(org.hamcrest.Matchers.allOf(withId(id),isDisplayed()));
  while(true){
   try{target.check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));break;}
   catch(androidx.test.espresso.NoMatchingViewException missing){
    if(android.os.SystemClock.elapsedRealtime()>=until)throw missing;
    android.os.SystemClock.sleep(50);
   }
  }
  target.perform(replaceText(value),androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
 }
 void label(int id){long until=android.os.SystemClock.elapsedRealtime()+5000;while(true){try{onView(org.hamcrest.Matchers.allOf(withText(id),isDisplayed())).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));break;}catch(androidx.test.espresso.NoMatchingViewException missing){if(android.os.SystemClock.elapsedRealtime()>=until)throw missing;android.os.SystemClock.sleep(50);}}onView(org.hamcrest.Matchers.allOf(withText(id),isDisplayed())).perform(click());}
 void waitFor(String label,java.util.function.BooleanSupplier check)throws Exception{long end=android.os.SystemClock.elapsedRealtime()+12000;while(!check.getAsBoolean() && android.os.SystemClock.elapsedRealtime()<end)Thread.sleep(100);assertTrue(label,check.getAsBoolean());inst.waitForIdleSync();}
 <T>T main(java.util.function.Supplier<T> f){var ref=new java.util.concurrent.atomic.AtomicReference<T>();inst.runOnMainSync(()->ref.set(f.get()));return ref.get();}
 long playlistId(String title){try(var c=app.database.query("SELECT id FROM playlists WHERE name=?",new Object[]{title})){return c.moveToFirst()?c.getLong(0):-1;}}
 void shot(String name)throws Exception{var b=inst.getUiAutomation().takeScreenshot();try(var out=new java.io.FileOutputStream(new java.io.File(app.getCacheDir(),"task12a-"+name+".png"))){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}b.recycle();}
 @Test public void localSearchFavoritePlaylistReopenAndPlayback()throws Exception{
  var track=app.repository.localTracks().stream().filter(t->!app.repository.favoriteNow(t.key.storageKey())).findFirst().orElseThrow();
  String name="TASK12A-"+UUID.randomUUID(),renamed=name+" edited";long id=-1;
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   tap(R.id.nav_search);onView(withText(app.getResources().getStringArray(R.array.search_sources)[2])).perform(click()); // chip label verified below
   text(R.id.query,track.title);tap(R.id.search);

   Thread.sleep(1200);
   onView(first(org.hamcrest.Matchers.allOf(withId(R.id.track_personal),isDisplayed()))).perform(click());
   waitFor("favorite committed",()->app.repository.favoriteNow(track.key.storageKey()));
   onView(org.hamcrest.Matchers.allOf(withId(R.id.track_title),withText(track.title),isDisplayed())).perform(click());
   waitFor("search result plays",()->main(()->{
    var state=app.playback.state().getValue();
    return state!=null && state.playing && track.key.storageKey().equals(
      com.example.nghenhac.playback.nativeaudio.QueueMedia.trackKey(state.item));
   }));
   shot("01-search-playing");
   tap(R.id.nav_favorites);Thread.sleep(500);
   onView(first(org.hamcrest.Matchers.allOf(withId(R.id.track_more),isDisplayed()))).perform(click());label(R.string.personal_add_playlist);
   openPlaylistEditor();text(R.id.playlist_name,name);label(R.string.personal_save);
   waitFor("playlist created",()->playlistId(name)>0);id=playlistId(name);final long pid=id;
   Thread.sleep(800);tap(R.id.edit);text(R.id.playlist_name,renamed);label(R.string.personal_save);
   waitFor("playlist renamed",()->playlistId(renamed)==pid);
   tap(R.id.add);Thread.sleep(500);
   onData(org.hamcrest.Matchers.anything()).atPosition(0).perform(click()); onData(org.hamcrest.Matchers.anything()).atPosition(1).perform(click());label(R.string.personal_save);
   Thread.sleep(500);assertTrue("tracks added",app.database.library().playlistEntries(id).size()>=2); var orderBefore=app.database.library().playlistEntries(id); onView(first(org.hamcrest.Matchers.allOf(withId(R.id.more),isDisplayed()))).perform(click());label(R.string.queue_move_down); waitFor("reorder persisted",()->!app.database.library().playlistEntries(pid).get(0).entryId.equals(orderBefore.get(0).entryId));
   tap(R.id.play_all);waitFor("playlist plays",()->main(()->app.playback.state().getValue().playing));
   shot("02-playlist");
   androidx.test.espresso.Espresso.pressBack();tap(R.id.nav_library);text(R.id.library_query,renamed);Thread.sleep(700);
   onView(org.hamcrest.Matchers.allOf(withId(R.id.name),withText(renamed))).perform(click());Thread.sleep(500);tap(R.id.play_all);
   String expectedKey=app.database.library().playlistEntries(pid).get(0).trackKey; waitFor("reopened playlist plays selected track",()->main(()->expectedKey.equals(com.example.nghenhac.playback.nativeaudio.QueueMedia.trackKey(app.playback.state().getValue().item))));
   shot("03-playlist-reopened");
   int previousSize=app.database.library().playlistEntries(pid).size(); onView(first(org.hamcrest.Matchers.allOf(withId(R.id.more),isDisplayed()))).perform(click());label(R.string.personal_remove_track);
   waitFor("remove entry",()->app.database.library().playlistEntries(pid).size()==previousSize-1);
   onView(withContentDescription(androidx.appcompat.R.string.abc_action_menu_overflow_description)).perform(click());label(R.string.personal_delete);label(R.string.personal_delete);
   waitFor("playlist deleted",()->playlistId(renamed)<0);
   tap(R.id.nav_favorites);Thread.sleep(400);onView(first(org.hamcrest.Matchers.allOf(withId(R.id.track_personal),isDisplayed()))).perform(click());
   waitFor("favorite removed",()->!app.repository.favoriteNow(track.key.storageKey()));
  }finally{
   if(id>0)app.personal.delete(id);
   long remaining=playlistId(name);if(remaining>0)app.personal.delete(remaining);
   remaining=playlistId(renamed);if(remaining>0)app.personal.delete(remaining);
   app.repository.setFavorite(track,false);
   inst.runOnMainSync(()->{app.playback.pauseNativePlayback(); for(var stage:androidx.test.runner.lifecycle.Stage.values()) for(var activity:new java.util.ArrayList<>(androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(stage))) if(!activity.isFinishing())activity.finish();});
  }
 }
 @Test public void offlineReloadGenerationInvalidatesStoppedWork()throws Exception{
  var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
  app.libraryWorker.execute(()->{entered.countDown();try{release.await(10,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
  assertTrue(entered.await(3,TimeUnit.SECONDS));
  try(ActivityScenario<OfflineMusicActivity> scenario=ActivityScenario.launch(OfflineMusicActivity.class)){
   var before=new java.util.concurrent.atomic.AtomicInteger();
   scenario.onActivity(host->{try{var f=OfflineMusicActivity.class.getDeclaredField("generation");f.setAccessible(true);before.set(f.getInt(host));}catch(Exception e){throw new AssertionError(e);}});
   scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED);
   scenario.onActivity(host->{try{var f=OfflineMusicActivity.class.getDeclaredField("generation");f.setAccessible(true);assertTrue(f.getInt(host)>before.get());}catch(Exception e){throw new AssertionError(e);}});
   scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);release.countDown();Thread.sleep(700);
   scenario.onActivity(host->assertFalse(host.isFinishing()));shot("04-offline-reload-race");
  }finally{release.countDown();}
 }
}
