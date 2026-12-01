package com.example.nghenhac.data.download;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.MusicDatabase;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task09EFailureTest {
    private final MusicApplication app=MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
    private void shell(String command)throws Exception{
        try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command))){byte[] b=new byte[4096];while(in.read(b)!=-1){}}
    }
    private void await(java.util.function.BooleanSupplier condition)throws Exception{
        long end=android.os.SystemClock.elapsedRealtime()+10000;
        while(!condition.getAsBoolean() && android.os.SystemClock.elapsedRealtime()<end)Thread.sleep(40);
        assertTrue(condition.getAsBoolean());
    }
    @Test public void transferTimeoutAndEnospcRollbackTheirPartialFiles()throws Exception{
        var room=androidx.room.Room.inMemoryDatabaseBuilder(app,MusicDatabase.class).build();
        File cache=new File(app.getCacheDir(),"09e-fault-"+UUID.randomUUID());assertTrue(cache.mkdirs());
        try{
            assertNotNull(app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork());
            for(String category:new String[]{"timeout","storage"}){
                var repo=new DownloadRepository(app,room.downloads(),cache,(source,file,cancelled,progress,headers)->{
                    try(var out=new FileOutputStream(file)){out.write(new byte[]{1,2,3});}
                    progress.update(3,10);
                    if(category.equals("timeout"))throw new java.net.SocketTimeoutException("controlled");
                    throw new IOException("controlled",new android.system.ErrnoException("write",android.system.OsConstants.ENOSPC));
                });
                var source=DownloadSourceResolver.userFile("https://example.org/"+category+"-"+UUID.randomUUID()+".mp3");
                var done=new CountDownLatch(1);repo.submit(source,id->{},done::countDown);assertTrue(done.await(5,TimeUnit.SECONDS));
                var row=room.downloads().bySource(source.key());
                assertEquals(DownloadTask.FAILED,row.state);assertEquals(category,row.failure);assertNull(row.localUri);
                assertEquals(0,cache.list().length);
                new File(app.getFilesDir(),"download-attribution/"+row.id+".json").delete();
                var restore=DownloadRepository.class.getDeclaredMethod("restoreStableSource",DownloadTask.class);restore.setAccessible(true);
                var fromRam=(DownloadSourceResolver.Source)restore.invoke(repo,row);
                assertNotNull(fromRam);assertEquals(source.url(),fromRam.url());
            }
            android.util.Log.i("Task09E","FAULT_TRANSFER timeoutAndEnospc=true partialFilesRemoved=true noPublishedOutput=true controlledTransport=true");
        }finally{room.close();cache.delete();}
    }
    @Test public void offlineFailureAndStableHttpsRetrySurviveLostRamState()throws Exception{
        var room=androidx.room.Room.inMemoryDatabaseBuilder(app,MusicDatabase.class).build();
        File cache=new File(app.getCacheDir(),"09e-offline-"+UUID.randomUUID());assertTrue(cache.mkdirs());
        DownloadTask row=null;
        try{
            shell("svc wifi disable");shell("svc data disable");
            await(()->app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null);
            var source=DownloadSourceResolver.userFile("https://example.org/09e-offline-"+UUID.randomUUID()+".mp3");
            var repo=new DownloadRepository(app,room.downloads(),cache);
            var done=new CountDownLatch(1);repo.submit(source,id->{},done::countDown);assertTrue(done.await(5,TimeUnit.SECONDS));
            row=room.downloads().bySource(source.key());assertEquals("offline",row.failure);
            var restarted=new DownloadRepository(app,room.downloads(),cache);
            assertNull(restarted.resolver.resolve(row.sourceKey));assertTrue(restarted.canRetry(row));
            var restore=DownloadRepository.class.getDeclaredMethod("restoreStableSource",DownloadTask.class);restore.setAccessible(true);
            var recovered=(DownloadSourceResolver.Source)restore.invoke(restarted,row);
            assertNotNull(recovered);assertEquals(source.url(),recovered.url());assertEquals(source.key(),recovered.key());
            var retried=new CountDownLatch(1);restarted.submit(recovered,id->{},retried::countDown);assertTrue(retried.await(5,TimeUnit.SECONDS));
            row=room.downloads().bySource(source.key());assertEquals(2,row.attempts);assertEquals("offline",row.failure);
            assertEquals("",row.url);assertEquals(0,cache.list().length);
            android.util.Log.i("Task09E","OFFLINE_RECOVERY stableHttpsRestoredFromPrivateSidecar=true attempts=2 signedLocatorPersisted=false noNetworkRequest=true");
        }finally{
            if(row!=null)new File(app.getFilesDir(),"download-attribution/"+row.id+".json").delete();
            room.close();cache.delete();shell("svc wifi enable");shell("svc data enable");
            await(()->app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()!=null);
        }
    }
    @Test public void conversionFailureRetainsInputAndCleansStaging()throws Exception{
        var room=androidx.room.Room.inMemoryDatabaseBuilder(app,MusicDatabase.class).build();
        File directory=new File(app.getFilesDir(),"Music/NgheNhac");assertTrue(directory.isDirectory() || directory.mkdirs());
        File input=new File(directory,"09e-invalid-"+UUID.randomUUID()+".wav");
        File cache=new File(app.getCacheDir(),"09e-conversion-"+UUID.randomUUID());assertTrue(cache.mkdirs());
        byte[] original="controlled invalid audio".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try{
            try(var out=new FileOutputStream(input)){out.write(original);}
            var uri=androidx.core.content.FileProvider.getUriForFile(app,app.getPackageName()+".downloadfiles",input);
            var source=DownloadSourceResolver.localFile(uri,input.getName());
            var repo=new DownloadRepository(app,room.downloads(),cache);var done=new CountDownLatch(1);
            repo.submit(source,id->{},done::countDown);assertTrue(done.await(5,TimeUnit.SECONDS));
            var row=room.downloads().bySource(source.key());assertEquals(DownloadTask.FAILED,row.state);
            assertTrue(row.failure.equals("format") || row.failure.equals("decode"));assertNull(row.localUri);
            assertEquals(original.length,input.length());assertEquals(0,cache.list().length);
            android.util.Log.i("Task09E","CONVERSION_FAILURE stagedFilesRemoved=true originalInputRetained=true noPublishedOutput=true");
        }finally{room.close();input.delete();cache.delete();}
    }
}
