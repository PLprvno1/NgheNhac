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
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task09ERecoveryTest {
    private final MusicApplication app=MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
    private void await(java.util.function.BooleanSupplier value)throws Exception{
        long end=android.os.SystemClock.elapsedRealtime()+5000;
        while(!value.getAsBoolean() && android.os.SystemClock.elapsedRealtime()<end)Thread.sleep(30);
        assertTrue(value.getAsBoolean());
    }
    @Test public void interruptedResolutionAndOrphanStagingRecoverWithoutOwnerChanges()throws Exception{
        var room=androidx.room.Room.inMemoryDatabaseBuilder(app,MusicDatabase.class).build();
        File cache=new File(app.getCacheDir(),"09e-recover-"+UUID.randomUUID());assertTrue(cache.mkdirs());
        File orphan=new File(cache,UUID.randomUUID()+".part");assertTrue(orphan.createNewFile());
        var row=new DownloadTask();row.id=UUID.randomUUID().toString();row.sourceKey="YTDLP_YOUTUBE:aaaaaaaaaaa";row.state=DownloadTask.RESOLVING;
        room.downloads().insert(row);
        var repository=new DownloadRepository(app,room.downloads(),cache);
        await(()->DownloadTask.FAILED.equals(room.downloads().byId(row.id).state) && !orphan.exists());
        assertEquals("interrupted",room.downloads().byId(row.id).failure);
        var manual=room.downloads().byId(row.id);manual.attempts=3;
        assertTrue("Manual retry must not be permanently locked after three attempts",repository.canRetryWithAddress(manual));
        var absent=new DownloadTask();absent.id=UUID.randomUUID().toString();absent.sourceKey="09E_MISSING";
        absent.state=DownloadTask.COMPLETED;absent.bytes=1;absent.localUri="content://media/external_primary/audio/media/999999999";
        room.downloads().insert(absent);
        var called=new AtomicBoolean();repository.resolve(absent.sourceKey,result->{assertNull(result);called.set(true);});
        await(called::get);assertEquals("missing",room.downloads().byId(absent.id).failure);
        assertEquals(0,room.downloads().byId(absent.id).attempts);
        android.util.Log.i("Task09E","RECOVERY orphanRemoved=true interruptedResolverFailed=true missingFileReconciled=true isolatedRoom=true");
        room.close();assertTrue(cache.delete());
    }
    @Test public void cancelledRefreshNonceCannotStartALateServiceSubmission()throws Exception{
        var room=androidx.room.Room.inMemoryDatabaseBuilder(app,MusicDatabase.class).build();
        File cache=new File(app.getCacheDir(),"09e-nonce-"+UUID.randomUUID());assertTrue(cache.mkdirs());
        var repository=new DownloadRepository(app,room.downloads(),cache);
        var barrier=new AtomicBoolean();repository.resolve("__barrier__",ignored->barrier.set(true));await(barrier::get);
        var row=new DownloadTask();row.id=UUID.randomUUID().toString();row.sourceKey="YTDLP_YOUTUBE:aaaaaaaaaaa";row.state=DownloadTask.RESOLVING;room.downloads().insert(row);
        var nested=Class.forName(DownloadRepository.class.getName()+"$Refresh");var constructor=nested.getDeclaredConstructor();constructor.setAccessible(true);
        Object ticket=constructor.newInstance();
        var field=DownloadRepository.class.getDeclaredField("refreshing");field.setAccessible(true);
        @SuppressWarnings("unchecked") var map=(Map<String,Object>)field.get(repository);map.put(row.id,ticket);
        var nonceField=nested.getDeclaredField("nonce");nonceField.setAccessible(true);String nonce=(String)nonceField.get(ticket);
        repository.cancel(row.id);await(()->DownloadTask.CANCELLED.equals(room.downloads().byId(row.id).state));
        var request=new com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest("aaaaaaaaaaa","https://www.youtube.com/watch?v=aaaaaaaaaaa",1);
        var source=repository.resolver.registerYouTubeDirect(new com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor(request,"Never download","Unit","https://r1.googlevideo.com/videoplayback?id=unit&itag=140&expire="+(System.currentTimeMillis()/1000+600),"m4a","CC0",Collections.emptyMap(),""));
        var registered=new AtomicBoolean();var done=new CountDownLatch(1);
        repository.submit(source,id->registered.set(true),done::countDown,nonce);
        assertTrue(done.await(3,TimeUnit.SECONDS));assertFalse(registered.get());
        assertEquals(DownloadTask.CANCELLED,room.downloads().byId(row.id).state);assertEquals(0,cache.list().length);
        android.util.Log.i("Task09E","CANCEL_RACE lateSubmissionRejected=true noNetwork=true");
        room.close();assertTrue(cache.delete());
    }
    @Test public void storageTimeoutAndImmediateCancellationHaveDistinctSafeErrors()throws Exception{
        assertEquals("storage",AudioDownloadClient.error(new IOException("outer",new android.system.ErrnoException("write",android.system.OsConstants.ENOSPC))));
        assertEquals("timeout",AudioDownloadClient.error(new IOException(new java.net.SocketTimeoutException())));
        File output=File.createTempFile("09e-cancel",".part",app.getCacheDir());
        try{
            var error=assertThrows(AudioDownloadClient.Failure.class,()->AudioDownloadClient.download(
                "https://example.org/audio.mp3",output,()->true,(a,b)->fail("No transport when cancelled")));
            assertEquals("cancelled",error.code);
        }finally{output.delete();}
    }
}
