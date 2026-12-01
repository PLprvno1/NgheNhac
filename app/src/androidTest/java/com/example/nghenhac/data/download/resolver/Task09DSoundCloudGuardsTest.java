package com.example.nghenhac.data.download.resolver;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task09DSoundCloudGuardsTest {
    @Test public void changingSelectionDropsLateResolverResult()throws Exception{
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        var active=new AtomicBoolean(true);var delivered=new AtomicBoolean(false);
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var returned=new CountDownLatch(1);
        var resolver=new PythonMediaResolver(instrumentation.getTargetContext(),(method,payload)->{
            assertEquals("soundcloudResolve",method);entered.countDown();assertTrue(release.await(5,TimeUnit.SECONDS));
            returned.countDown();return "{\"status\":\"BLOCKED\",\"code\":\"CONTROLLED_TEST_RESULT\"}";
        },40000);
        try{
            instrumentation.runOnMainSync(()->resolver.soundcloudDirect(
                new SoundCloudDownloadRequest("https://soundcloud.com/artist/track",1),active::get,result->delivered.set(true)));
            assertTrue(entered.await(5,TimeUnit.SECONDS));active.set(false);release.countDown();
            assertTrue(returned.await(5,TimeUnit.SECONDS));android.os.SystemClock.sleep(250);instrumentation.waitForIdleSync();
            assertFalse(delivered.get());
        }finally{release.countDown();}
    }
    @Test public void descriptorRequiresCurrentIdentityPermissionAndAllowlistedHeaders()throws Exception{
        var request=new SoundCloudDownloadRequest("https://soundcloud.com/artist/track",8);
        var track=new JSONObject().put("id","123").put("permalink",request.page()).put("downloadable",true)
            .put("has_downloads_left",true).put("public",true).put("policy","ALLOW");
        var descriptor=new JSONObject().put("track_id","123").put("url","https://cf-media.sndcdn.com/original.wav?Policy=unit")
            .put("title","Track").put("creator","Artist").put("format","wav").put("license","cc-by")
            .put("headers",new JSONObject().put("User-Agent","unit"));
        var result=new JSONObject().put("status","CANDIDATE").put("page",request.page()).put("generation",8)
            .put("track",track).put("descriptor",descriptor);
        assertEquals("WAV",SoundCloudDirectDescriptor.parse(request,result).source().format());
        result.put("generation",9);
        assertThrows(IllegalArgumentException.class,()->SoundCloudDirectDescriptor.parse(request,result));
        result.put("generation",8);track.put("downloadable",false);
        assertThrows(IllegalArgumentException.class,()->SoundCloudDirectDescriptor.parse(request,result));
        track.put("downloadable",true);descriptor.getJSONObject("headers").put("Authorization","unit");
        assertThrows(IllegalArgumentException.class,()->SoundCloudDirectDescriptor.parse(request,result));
    }
}
