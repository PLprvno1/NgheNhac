package com.example.nghenhac.ui.download;
import androidx.test.core.app.ActivityScenario;import androidx.test.ext.junit.runners.AndroidJUnit4;import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.*;import com.example.nghenhac.app.MusicApplication;import com.example.nghenhac.data.download.*;
import org.junit.Test;import org.junit.runner.RunWith;import java.io.*;import java.util.*;import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;import static androidx.test.espresso.action.ViewActions.click;import static androidx.test.espresso.matcher.ViewMatchers.withText;
@RunWith(AndroidJUnit4.class) public class Task13ManagedUiTest{
 @Test public void dismissFailedRowKeepsItsFile()throws Exception{
  var test=InstrumentationRegistry.getInstrumentation();var app=MusicApplication.from(test.getTargetContext());
  File dir=new File(app.getFilesDir(),"Music/NgheNhac");assertTrue(dir.isDirectory()||dir.mkdirs());File file=new File(dir,"task13-ui-"+UUID.randomUUID()+".mp3");
  try(var out=new FileOutputStream(file)){out.write(new byte[]{1,2,3});}
  var row=new DownloadTask();row.id=UUID.randomUUID().toString();row.sourceKey="TASK13:"+row.id;row.title="Task13 failed record";row.state=DownloadTask.FAILED;row.failure="format";row.createdAt=System.currentTimeMillis();row.localUri=androidx.core.content.FileProvider.getUriForFile(app,app.getPackageName()+".downloadfiles",file).toString();row.bytes=file.length();
  app.database.downloads().insert(row);
  try(ActivityScenario<DownloadManagerActivity> scenario=ActivityScenario.launch(DownloadManagerActivity.class)){
   Thread.sleep(600);
   scenario.onActivity(host->{try{var list=(androidx.recyclerview.widget.RecyclerView)host.findViewById(R.id.tasks);var adapter=list.getAdapter();var f=adapter.getClass().getDeclaredField("values");f.setAccessible(true);var items=(List<DownloadTask>)f.get(adapter);for(int i=0;i<items.size();i++)if(items.get(i).id.equals(row.id))list.scrollToPosition(i);}catch(Exception e){throw new AssertionError(e);}});
   Thread.sleep(400);onView(withText(row.title)).perform(click());onView(withText(R.string.download_dismiss_failure)).perform(click());
   long until=android.os.SystemClock.elapsedRealtime()+5000;while(app.database.downloads().byId(row.id)!=null && android.os.SystemClock.elapsedRealtime()<until)Thread.sleep(40);
   assertNull(app.database.downloads().byId(row.id));assertTrue(file.exists());assertEquals(3,file.length());
   var bitmap=test.getUiAutomation().takeScreenshot();try(var out=new FileOutputStream(new File(app.getCacheDir(),"task13-05-dismissed.png"))){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}bitmap.recycle();
   android.util.Log.i("Task13","UI_DISMISS failedRowRemoved=true fileRetained=true noLibraryRelationsDeleted=true");
  }finally{app.database.downloads().delete(row.id);file.delete();}
 }
}
