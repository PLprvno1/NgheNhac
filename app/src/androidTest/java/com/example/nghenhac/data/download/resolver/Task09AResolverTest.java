package com.example.nghenhac.data.download.resolver;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.BuildConfig;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task09AResolverTest {
    private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private static String descriptor(ResolverRequest r) throws Exception {
        return new JSONObject().put("request",r.requestId()).put("generation",r.generation()).put("provider","CCC")
            .put("content",r.contentId()).put("page",r.page()).put("authorization",r.authorization())
            .put("extractor_id","123").put("title","Lightningtalks").put("creator","Sarah")
            .put("url","https://cdn.media.ccc.de/events/gpn/gpn21/mp3/gpn21-6-eng-Lightningtalks_mp3.mp3")
            .put("format","mp3").put("codec",JSONObject.NULL).put("duration",2600)
            .put("content_length",JSONObject.NULL).put("expiry",JSONObject.NULL).put("headers",new JSONObject())
            .put("license","CC BY 4.0").toString();
    }
    @Test public void descriptorRejectsForeignIdentityHeadersAndMissingFields() throws Exception {
        var r=ResolverRequest.approvedCcc(1);
        var good=ResolvedAudioSource.validate(r,descriptor(r));
        assertEquals("MP3",good.source().format());
        assertNull(good.codec());
        for(String field:new String[]{"request","content","authorization","license","url","format"}){
            var value=new JSONObject(descriptor(r)).put(field,"foreign");
            assertThrows(Exception.class,()->ResolvedAudioSource.validate(r,value.toString()));
        }
        var stale=new JSONObject(descriptor(r)).put("generation",r.generation()+1);
        assertThrows(ResolverException.class,()->ResolvedAudioSource.validate(r,stale.toString()));
        var headers=new JSONObject(descriptor(r)).put("headers",new JSONObject().put("Cookie","forbidden-test"));
        assertThrows(ResolverException.class,()->ResolvedAudioSource.validate(r,headers.toString()));
        assertThrows(Exception.class,()->ResolvedAudioSource.validate(r,"{}"));
        r.cancel();assertThrows(ResolverException.class,()->ResolvedAudioSource.validate(r,descriptor(r)));
    }
    @Test public void cancellationBeforeStartNeverCallsTransport() throws Exception {
        var calls=new AtomicInteger();var latch=new CountDownLatch(1);var error=new AtomicReference<String>();
        var adapter=new PythonMediaResolver(context,(a,b)->{calls.incrementAndGet();return "{}";},500);
        var r=ResolverRequest.approvedCcc(2);r.cancel();
        adapter.resolve(r,x->fail("Cancelled result delivered"),x->{error.set(x);latch.countDown();});
        assertTrue(latch.await(3,TimeUnit.SECONDS));assertEquals("CANCELLED",error.get());assertEquals(0,calls.get());
    }
    @Test public void lateExtractionCannotPassToDownloadAfterCancellation() throws Exception {
        var began=new CountDownLatch(1);var release=new CountDownLatch(1);var done=new CountDownLatch(1);
        var r=ResolverRequest.approvedCcc(3);var successes=new AtomicInteger();
        var adapter=new PythonMediaResolver(context,(a,b)->{began.countDown();release.await(2,TimeUnit.SECONDS);return descriptor(r);},2000);
        adapter.resolve(r,x->{successes.incrementAndGet();done.countDown();},x->done.countDown());
        assertTrue(began.await(2,TimeUnit.SECONDS));r.cancel();release.countDown();
        assertTrue(done.await(3,TimeUnit.SECONDS));assertEquals(0,successes.get());
    }
    @Test public void deadlineDropsLateDescriptorAndTypedFailureIsReported() throws Exception {
        var r=ResolverRequest.approvedCcc(4);var latch=new CountDownLatch(1);var error=new AtomicReference<String>();
        var successes=new AtomicInteger();
        new PythonMediaResolver(context,(a,b)->{Thread.sleep(160);return descriptor(r);},40)
            .resolve(r,x->successes.incrementAndGet(),x->{error.set(x);latch.countDown();});
        assertTrue(latch.await(3,TimeUnit.SECONDS));assertEquals("TIMEOUT",error.get());Thread.sleep(220);
        assertEquals(0,successes.get());assertTrue(r.cancelled().get());
        var failed=new CountDownLatch(1);
        new PythonMediaResolver(context,(a,b)->{throw new ResolverException("PYTHON_INITIALIZATION_FAILED");},1000)
            .resolve(ResolverRequest.approvedCcc(5),x->fail("failure delivered as success"),x->{error.set(x);failed.countDown();});
        assertTrue(failed.await(3,TimeUnit.SECONDS));assertEquals("PYTHON_INITIALIZATION_FAILED",error.get());
    }
    @Test public void livePageResolvesOnAndroidWhenExplicitlyEnabled() throws Exception {
        assumeTrue(BuildConfig.PYTHON_RESOLVER_ENABLED && "true".equals(
            InstrumentationRegistry.getArguments().getString("task09aResolve")));
        var done=new CountDownLatch(1);var result=new AtomicReference<ResolvedAudioSource>();var error=new AtomicReference<String>();
        new PythonMediaResolver(context).resolve(ResolverRequest.approvedCcc(90),
            x->{result.set(x);done.countDown();},x->{error.set(x);done.countDown();});
        assertTrue(done.await(45,TimeUnit.SECONDS));assertNull(error.get());assertNotNull(result.get());
        assertEquals("mp3",result.get().format());assertEquals("Lightningtalks",result.get().title());
        assertEquals(2_635_000,result.get().durationMs());
        android.util.Log.i("Task09A","LIVE_RESOLVER_FINAL pageIdentity=CCC:gpn21-6-lightningtalks format=mp3 verified=true");
    }
    @Test public void androidPythonAndYtdlpReallyRunOrNormalBuildStaysDisabled() throws Exception {
        var latch=new CountDownLatch(1);var value=new AtomicReference<String>();var error=new AtomicReference<String>();
        new PythonMediaResolver(context).status(x->{value.set(x);latch.countDown();},x->{error.set(x);latch.countDown();});
        assertTrue(latch.await(40,TimeUnit.SECONDS));
        if(BuildConfig.PYTHON_RESOLVER_ENABLED){
            assertNull(error.get());var json=new JSONObject(value.get());
            assertTrue(json.getString("python").startsWith("3.13."));
            assertEquals("2026.11.23",json.getString("ytdlp"));assertEquals(5,json.getInt("hello"));
            assertTrue(json.getBoolean("youtube_dl"));
            var bridge=Class.forName("com.example.nghenhac.python.EmbeddedPythonBridge");
            String invalid=(String)bridge.getMethod("resolve",Context.class,String.class).invoke(null,context,"{broken");
            assertEquals("EXTRACTION_FAILED",new JSONObject(invalid).getString("error"));
            android.util.Log.i("Task09A","ANDROID_RUNTIME_TEST python="+json.getString("python")+" ytdlp="+json.getString("ytdlp"));
        }else assertEquals("DISABLED",error.get());
    }
}
