package com.example.nghenhac;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.*;
import com.example.nghenhac.ui.personal.PersonalizationActivity;
import com.example.nghenhac.ui.library.PlaylistDetailActivity;
import org.junit.Test;import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
@RunWith(AndroidJUnit4.class)
public class Task12ARecoveryTest{
 final android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
 final MusicApplication app=MusicApplication.from(inst.getTargetContext());
 @org.junit.After public void removeTestQueries(){for(String term:new java.util.ArrayList<>(app.searchHistory.terms()))if(term.startsWith("TASK12A no such track"))app.searchHistory.remove(term);}
 @Test public void missingFileCannotReplaceCurrentSession()throws Exception{
  var key=new TrackKey(MusicSource.LOCAL,"TASK12A-missing-"+java.util.UUID.randomUUID());
  var track=new MusicTrack(key,"TASK12A missing file","Test",null,null,1000L,"content://media/external/audio/media/9223372036854",MusicTrack.Availability.AVAILABLE);
  long id=app.personal.create("TASK12A missing recovery",null,java.util.List.of(track));
  var before=new java.util.concurrent.atomic.AtomicReference<String>();
  inst.runOnMainSync(()->{app.playback.pauseNativePlayback();before.set(app.playback.state().getValue().item==null?null:app.playback.state().getValue().item.mediaId);});
  try(ActivityScenario<PlaylistDetailActivity> scenario=ActivityScenario.launch(new android.content.Intent(app,PlaylistDetailActivity.class).putExtra("playlistId",id))){
   Thread.sleep(700);onView(withId(R.id.play_all)).perform(click());Thread.sleep(800);
   scenario.onActivity(host->{assertFalse(host.isFinishing());assertFalse(app.playback.state().getValue().playing);assertEquals(before.get(),app.playback.state().getValue().item==null?null:app.playback.state().getValue().item.mediaId);});
  }finally{app.personal.delete(id);app.database.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM local_tracks WHERE trackKey=?",new Object[]{key.storageKey()});}
 }
 @Test public void emptyFavoriteMixAndLocalNoResultsAreExplicit()throws Exception{
  if(!app.repository.localTracks().stream().noneMatch(t->app.repository.favoriteNow(t.key.storageKey())))throw new AssertionError("Requires empty user favorites; will not delete them");
  try(ActivityScenario<PersonalizationActivity> scenario=ActivityScenario.launch(new android.content.Intent(app,PersonalizationActivity.class).putExtra("mix",4))){
   Thread.sleep(1200);
   onView(withText(R.string.polish_smart_play_all)).check(androidx.test.espresso.assertion.ViewAssertions.matches(org.hamcrest.Matchers.not(isEnabled())));
   onView(withText(R.string.polish_smart_save)).check(androidx.test.espresso.assertion.ViewAssertions.matches(org.hamcrest.Matchers.not(isEnabled())));
  }
  String query="TASK12A no such track "+java.util.UUID.randomUUID(); try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   onView(withId(R.id.nav_search)).perform(click());onView(withText(app.getResources().getStringArray(R.array.search_sources)[2])).perform(click());
   onView(withId(R.id.query)).perform(replaceText(query),closeSoftKeyboard());onView(withId(R.id.search)).perform(click());Thread.sleep(700);
   scenario.onActivity(host->{var rows=(androidx.recyclerview.widget.RecyclerView)host.getSupportFragmentManager().getPrimaryNavigationFragment().requireView().findViewById(R.id.tracks);assertEquals(0,rows.getAdapter().getItemCount());assertTrue(((android.widget.TextView)host.findViewById(R.id.status)).getText().length()>0);});
  }
 }
}
