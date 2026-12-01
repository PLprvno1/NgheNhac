package com.example.nghenhac.data.download;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.app.MusicApplication;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task09AMappingTest {
    @Test public void bothExistingVerifiedMappingsStillResolveToPublishedNativeMp3() throws Exception {
        var app=MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
        for(String key:new String[]{"YOUTUBE:vxZL0Fizx-E","SOUNDCLOUD:https://soundcloud.com/open-goldberg/kimiko-ishizaka-goldberg-12"}){
            var source=app.downloads.resolver.resolve(key);assertNotNull(source);
            assertEquals("CC0 1.0",source.rights());assertEquals(40,source.sha1().length());
            assertEquals(source,app.downloads.resolver.independentFile(source.url()));
            var latch=new CountDownLatch(1);var result=new AtomicReference<DownloadTask>();
            app.downloads.resolve(key,x->{result.set(x);latch.countDown();});
            assertTrue(latch.await(3,TimeUnit.SECONDS));
            var row=result.get();assertNotNull(row);assertEquals(DownloadTask.COMPLETED,row.state);
            assertNotNull(app.downloads.asLocal(row));assertEquals("",row.url);
            var extractor=new android.media.MediaExtractor();
            try{
                extractor.setDataSource(app,android.net.Uri.parse(row.localUri),null);
                assertEquals("audio/mpeg",extractor.getTrackFormat(0).getString(android.media.MediaFormat.KEY_MIME));
            }finally{extractor.release();}
            android.util.Log.i("Task09A","VERIFIED_MAPPING provider="+key.substring(0,key.indexOf(':'))+" completed=true bytes="+row.bytes+" nativeMp3=true");
        }
        assertNull(app.downloads.resolver.resolve("YOUTUBE:unmapped123"));
        assertNull(app.downloads.resolver.resolve("SOUNDCLOUD:https://soundcloud.com/example/not-authorized"));
    }
}
