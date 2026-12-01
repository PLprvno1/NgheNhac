package com.example.nghenhac.data.download;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.resolver.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task09EFinalSourceTest {
    @Test public void finalDefaultBridgeStillResolvesTheNewLicensedVideo()throws Exception{
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task09eSource")));
        assertTrue(BuildConfig.YOUTUBE_DIRECT_RESOLVER_ENABLED);
        assertNotNull(Class.forName("com.example.nghenhac.python.EmbeddedPythonBridge"));
        var test=InstrumentationRegistry.getInstrumentation();var app=MusicApplication.from(test.getTargetContext());
        int before=app.database.downloads().completed().size();
        var request=new YouTubeDownloadRequest("lGvl_94Bb_M","https://www.youtube.com/watch?v=lGvl_94Bb_M",99);
        var result=new AtomicReference<org.json.JSONObject>();
        test.runOnMainSync(()->new PythonMediaResolver(app).youtubeDirect(request,()->true,result::set));
        long until=android.os.SystemClock.elapsedRealtime()+45000;
        while(result.get()==null && android.os.SystemClock.elapsedRealtime()<until)Thread.sleep(60);
        assertNotNull(result.get());assertEquals("CANDIDATE",result.get().optString("status"));
        assertEquals(request.videoId(),YouTubeDirectDescriptor.parse(request,result.get()).request().videoId());
        assertEquals(before,app.database.downloads().completed().size());
        android.util.Log.i("Task09E","FINAL_SOURCE_SMOKE liveYouTubeDescriptor=true existingDownloadCountUnchanged=true noMapping=true");
    }
}
