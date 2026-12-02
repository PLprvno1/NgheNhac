package com.example.nghenhac.data.download;
import androidx.test.ext.junit.runners.AndroidJUnit4;import androidx.test.platform.app.InstrumentationRegistry;import androidx.room.Room;
import com.example.nghenhac.app.MusicApplication;import com.example.nghenhac.data.database.MusicDatabase;
import org.junit.*;import org.junit.runner.RunWith;import java.io.*;import java.util.*;import java.util.concurrent.*;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class) public class Task13IntegrityTest{
 final MusicApplication app=MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
 void barrier(DownloadRepository repo)throws Exception{var done=new CountDownLatch(1);repo.resolve("barrier",r->done.countDown());assertTrue(done.await(10,TimeUnit.SECONDS));}
 void le(DataOutputStream out,int n,int count)throws IOException{for(int i=0;i<count;i++)out.write(n>>>(8*i));}
 @Test public void sameSizeCorruptionAndRepairRetainIdentity()throws Exception{
  var room=Room.inMemoryDatabaseBuilder(app,MusicDatabase.class).build();
  File dir=new File(app.getFilesDir(),"Music/NgheNhac");assertTrue(dir.isDirectory()||dir.mkdirs());
  File file=new File(dir,"task13-integrity-"+UUID.randomUUID()+".mp3"),cache=new File(app.getCacheDir(),"task13-integrity-"+UUID.randomUUID());assertTrue(cache.mkdirs());
  try{
   File wav=File.createTempFile("task13-owned",".wav",app.getCacheDir());
   try{
    try(var out=new DataOutputStream(new FileOutputStream(wav))){int n=44100;out.writeBytes("RIFF");le(out,36+n*2,4);out.writeBytes("WAVEfmt ");le(out,16,4);le(out,1,2);le(out,1,2);le(out,44100,4);le(out,88200,4);le(out,2,2);le(out,16,2);out.writeBytes("data");le(out,n*2,4);for(int i=0;i<n;i++)le(out,(short)(Math.sin(i*2*Math.PI*300/44100)*1000),2);}
    var meta=new DownloadTask();meta.title="Task13 owned fixture";new AudioConverter().convert(wav,file,meta,()->false,(a,b)->{});
   }finally{wav.delete();}
   byte[] original=java.nio.file.Files.readAllBytes(file.toPath());
   var uri=androidx.core.content.FileProvider.getUriForFile(app,app.getPackageName()+".downloadfiles",file);
   var row=new DownloadTask();row.id=UUID.randomUUID().toString();row.sourceKey="TASK13:"+row.id;row.title="Owned";row.localUri=uri.toString();row.trackKey="LOCAL:"+uri;row.bytes=file.length();row.state=DownloadTask.COMPLETED;row.completedAt=1234;room.downloads().insert(row);
   var repo=new DownloadRepository(app,room.downloads(),cache);barrier(repo);assertTrue(new DownloadFileStore(app).published(row));
   try(var out=new FileOutputStream(file)){out.write(new byte[original.length]);}
   assertEquals(row.bytes,file.length());assertFalse(new DownloadFileStore(app).published(row));repo.reconcileFiles();barrier(repo);
   var missing=room.downloads().byId(row.id);assertEquals(DownloadTask.FAILED,missing.state);assertEquals("missing",missing.failure);assertEquals(row.localUri,missing.localUri);assertEquals(row.trackKey,missing.trackKey);assertNull(repo.asLocal(missing));assertTrue(file.exists());
   try(var out=new FileOutputStream(file)){out.write(original);}
   repo.reconcileFiles();barrier(repo);var repaired=room.downloads().byId(row.id);assertEquals(DownloadTask.COMPLETED,repaired.state);assertNull(repaired.failure);assertEquals(1234,repaired.completedAt);
   repaired.trackKey="LOCAL:incorrect";room.downloads().update(repaired);repo.reconcileFiles();barrier(repo);assertEquals("LOCAL:"+uri,room.downloads().byId(row.id).trackKey);
   assertTrue(file.delete());repo.reconcileFiles();barrier(repo);assertEquals("missing",room.downloads().byId(row.id).failure);
   android.util.Log.i("Task13","RECONCILE sameSizeCorruptionRejected=true identityRetained=true restoredFileCompleted=true missingFailed=true isolatedRoom=true");
  }finally{room.close();file.delete();cache.delete();}
 }
 @Test public void startupCleansOnlyOwnedNamesAndChecksCompleted()throws Exception{
  var room=Room.inMemoryDatabaseBuilder(app,MusicDatabase.class).build();File cache=new File(app.getCacheDir(),"task13-stage-"+UUID.randomUUID());assertTrue(cache.mkdirs());
  File owned=new File(cache,UUID.randomUUID()+".encoded.part"),other=new File(cache,"user-song.part");assertTrue(owned.createNewFile());assertTrue(other.createNewFile());
  try{
   var row=new DownloadTask();row.id=UUID.randomUUID().toString();row.sourceKey="TASK13:"+row.id;row.title="Missing";row.state=DownloadTask.COMPLETED;row.bytes=20;row.localUri="content://media/external_primary/audio/media/9223372036854";room.downloads().insert(row);
   var repo=new DownloadRepository(app,room.downloads(),cache);barrier(repo);assertFalse(owned.exists());assertTrue(other.exists());assertEquals("missing",room.downloads().byId(row.id).failure);
   android.util.Log.i("Task13","STARTUP missingCompletedReconciled=true uuidStageRemoved=true unrelatedPartPreserved=true");
  }finally{room.close();owned.delete();other.delete();cache.delete();}
 }
}
