package com.example.nghenhac.data.download.resolver;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task09EDeadlineTest {
    private final android.app.Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private void await(java.util.function.BooleanSupplier value)throws Exception{
        long end=android.os.SystemClock.elapsedRealtime()+3000;
        while(!value.getAsBoolean() && android.os.SystemClock.elapsedRealtime()<end)Thread.sleep(15);
        assertTrue(value.getAsBoolean());
    }
    @Test public void deadlineWinsOverALatePythonResponse()throws Exception{
        var count=new AtomicInteger();var code=new AtomicReference<String>();var returned=new CountDownLatch(1);
        var resolver=new PythonMediaResolver(test.getTargetContext(),(method,payload)->{
            try{Thread.sleep(180);return "{\"status\":\"BLOCKED\",\"code\":\"LATE_CONTROLLED_RESULT\"}";}finally{returned.countDown();}
        },35);
        test.runOnMainSync(()->resolver.youtubeDirect(new YouTubeDownloadRequest("aaaaaaaaaaa","https://www.youtube.com/watch?v=aaaaaaaaaaa",1),
            ()->true,result->{code.set(result.optString("code"));count.incrementAndGet();}));
        await(()->code.get()!=null);assertEquals("TIMEOUT",code.get());assertTrue(returned.await(3,TimeUnit.SECONDS));
        Thread.sleep(80);test.waitForIdleSync();assertEquals(1,count.get());
    }
    @Test public void expiredQueuedRequestNeverStartsItsTransport()throws Exception{
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var started=new AtomicBoolean();
        var occupied=new PythonMediaResolver(test.getTargetContext(),(method,payload)->{
            entered.countDown();assertTrue(release.await(3,TimeUnit.SECONDS));return "{\"status\":\"BLOCKED\"}";
        },5000);
        var queued=new PythonMediaResolver(test.getTargetContext(),(method,payload)->{
            started.set(true);return "{\"status\":\"BLOCKED\"}";
        },35);
        var code=new AtomicReference<String>();
        try{
            test.runOnMainSync(()->occupied.soundcloudDirect(new SoundCloudDownloadRequest("https://soundcloud.com/artist/track",1),()->true,result->{}));
            assertTrue(entered.await(2,TimeUnit.SECONDS));
            test.runOnMainSync(()->queued.youtubeDirect(new YouTubeDownloadRequest("aaaaaaaaaaa","https://www.youtube.com/watch?v=aaaaaaaaaaa",2),
                ()->true,result->code.set(result.optString("code"))));
            await(()->code.get()!=null);assertEquals("TIMEOUT",code.get());release.countDown();
            Thread.sleep(150);test.waitForIdleSync();assertFalse(started.get());
            android.util.Log.i("Task09E","DEADLINE lateResultSuppressed=true expiredQueuedTransportSkipped=true controlledTransport=true");
        }finally{release.countDown();}
    }
}
