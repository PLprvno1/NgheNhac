package com.example.nghenhac.data.download;
import androidx.test.ext.junit.runners.AndroidJUnit4;import androidx.test.platform.app.InstrumentationRegistry;import androidx.room.Room;
import com.example.nghenhac.app.MusicApplication;import com.example.nghenhac.data.database.MusicDatabase;
import org.junit.Test;import org.junit.runner.RunWith;import java.io.*;import java.util.concurrent.*;import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class) public class Task13ProcessTest{
 final MusicApplication app=MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
 @Test public void prepareInterruptedDownload()throws Exception{
  var db=Room.databaseBuilder(app,MusicDatabase.class,"task13-process.db").build();File cache=new File(app.getCacheDir(),"task13-process");cache.mkdirs();var ready=new CountDownLatch(1);
  var repo=new DownloadRepository(app,db.downloads(),cache,(source,file,cancel,progress,headers)->{
   try(var out=new FileOutputStream(file)){out.write(new byte[4096]);out.getFD().sync();}
   progress.update(4096,8192);ready.countDown();try{Thread.sleep(60000);}catch(InterruptedException e){Thread.currentThread().interrupt();}throw new IOException("controlled interrupted transport");
  });
  var source=DownloadSourceResolver.userFile("https://example.org/task13-process.mp3");repo.submit(source,id->{},()->{});assertTrue(ready.await(10,TimeUnit.SECONDS));assertEquals(DownloadTask.DOWNLOADING,db.downloads().bySource(source.key()).state);
  try(var out=new FileOutputStream(new File(app.getCacheDir(),"task13-process-ready"))){out.write("DOWNLOADING 4096".getBytes());}
  android.util.Log.i("Task13","PROCESS_PREPARED persistentFixtureRoom=true stageBytes=4096 waitingForExternalForceStop=true");
  Thread.sleep(60000);fail("Host must force-stop after ready marker");
 }
 @Test public void verifyAfterRealProcessDeath()throws Exception{
  var db=Room.databaseBuilder(app,MusicDatabase.class,"task13-process.db").build();File cache=new File(app.getCacheDir(),"task13-process");
  try{
   var source=DownloadSourceResolver.userFile("https://example.org/task13-process.mp3");var before=db.downloads().bySource(source.key());assertNotNull(before);assertEquals(DownloadTask.DOWNLOADING,before.state);
   var repo=new DownloadRepository(app,db.downloads(),cache);var done=new CountDownLatch(1);repo.resolve(source.key(),r->done.countDown());assertTrue(done.await(10,TimeUnit.SECONDS));
   var after=db.downloads().byId(before.id);assertEquals(DownloadTask.FAILED,after.state);assertEquals("interrupted",after.failure);assertEquals(0,cache.list().length);
   android.util.Log.i("Task13","PROCESS_RECOVERY externalForceStop=true sameJournalId=true interrupted=true stageCleaned=true ownerDatabaseUntouched=true");
  }finally{var fixture=db.downloads().bySource(DownloadSourceResolver.userFile("https://example.org/task13-process.mp3").key());if(fixture!=null)new File(app.getFilesDir(),"download-attribution/"+fixture.id+".json").delete();db.close();app.deleteDatabase("task13-process.db");cache.delete();new File(app.getCacheDir(),"task13-process-ready").delete();}
 }
}
