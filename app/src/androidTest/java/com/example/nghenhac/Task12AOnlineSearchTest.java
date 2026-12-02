package com.example.nghenhac;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import android.view.View;
import android.widget.TextView;
import org.junit.Test;import org.junit.runner.RunWith;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
@RunWith(AndroidJUnit4.class)
public class Task12AOnlineSearchTest {
 final android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
 @Test public void youtubeSearchLive()throws Exception{search(0);}
 @Test public void soundcloudSearchLive()throws Exception{search(1);}
 void shell(String command)throws Exception{try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(inst.getUiAutomation().executeShellCommand(command))){while(in.read()!=-1){}}}
 @Test public void youtubeOfflineErrorThenRetry()throws Exception{
  var app=com.example.nghenhac.app.MusicApplication.from(inst.getTargetContext());
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   onView(withId(R.id.nav_search)).perform(click());onView(org.hamcrest.Matchers.allOf(withText("YouTube"),isDisplayed())).perform(click());
   onView(withId(R.id.query)).perform(replaceText("Open Goldberg Bach"),closeSoftKeyboard());
   try{
    shell("svc wifi disable");shell("svc data disable");Thread.sleep(2000);
    onView(withId(R.id.search)).perform(click());Thread.sleep(600);
    onView(withId(R.id.retry)).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));
   }finally{shell("svc wifi enable");shell("svc data enable");}
   long until=android.os.SystemClock.elapsedRealtime()+10000;
   while(app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null && android.os.SystemClock.elapsedRealtime()<until)Thread.sleep(100);
   onView(withId(R.id.retry)).perform(click());Thread.sleep(1500);
   var count=new AtomicInteger();until=android.os.SystemClock.elapsedRealtime()+30000;
   do{scenario.onActivity(host->{var list=(androidx.recyclerview.widget.RecyclerView)host.getSupportFragmentManager().getPrimaryNavigationFragment().requireView().findViewById(R.id.tracks);count.set(list.getAdapter().getItemCount());});if(count.get()>0)break;Thread.sleep(100);}while(android.os.SystemClock.elapsedRealtime()<until);
   assertTrue("Retry restored search results",count.get()>0);
   android.util.Log.i("Task12A","SEARCH_RECOVERY offlineError=true retryResults="+count.get());
  }
 }
 void search(int source)throws Exception{
  var app=com.example.nghenhac.app.MusicApplication.from(inst.getTargetContext());
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   onView(withId(R.id.nav_search)).perform(click());
   onView(org.hamcrest.Matchers.allOf(withText(app.getResources().getStringArray(R.array.search_sources)[source]),isDisplayed())).perform(click());
   onView(withId(R.id.query)).perform(replaceText("Open Goldberg Bach"),closeSoftKeyboard());
   onView(withId(R.id.search)).perform(click());
   // Existing consent remains user configuration; log and fail explicitly if it blocks this search.
   Thread.sleep(1200);
   var status=new AtomicReference<String>("");var count=new AtomicInteger();var loading=new AtomicBoolean(true);
   long end=android.os.SystemClock.elapsedRealtime()+45000;
   do{
    scenario.onActivity(host->{status.set(((TextView)host.findViewById(R.id.status)).getText().toString());loading.set(host.findViewById(R.id.loading).getVisibility()==View.VISIBLE);
     var list=(androidx.recyclerview.widget.RecyclerView)host.getSupportFragmentManager().getPrimaryNavigationFragment().requireView().findViewById(R.id.tracks);count.set(list.getAdapter().getItemCount());});
    if(!loading.get())break;Thread.sleep(150);
   }while(android.os.SystemClock.elapsedRealtime()<end);
   android.util.Log.i("Task12A","SEARCH source="+source+" count="+count.get()+" loading="+loading.get()+" status="+status.get());
   var bitmap=inst.getUiAutomation().takeScreenshot();try(var out=new java.io.FileOutputStream(new java.io.File(app.getCacheDir(),"task12a-search-"+source+".png"))){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}bitmap.recycle();
   assertFalse("bounded loading: "+status.get(),loading.get());
   if(count.get()==0){assertFalse("error or empty has meaningful text",status.get().isBlank());throw new AssertionError("LIVE_SEARCH_BLOCKED source="+source+" "+status.get());}
   onView(Task12AFlowTest.first(org.hamcrest.Matchers.allOf(withId(source==0?R.id.track_title:R.id.online_title),isDisplayed()))).perform(click());
   Thread.sleep(4000);
   android.util.Log.i("Task12A","SEARCH_OPEN source="+source+" activeSource="+app.playback.activeSource());
  }
 }
}
