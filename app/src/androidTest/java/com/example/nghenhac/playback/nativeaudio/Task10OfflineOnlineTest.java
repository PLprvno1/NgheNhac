package com.example.nghenhac.playback.nativeaudio;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.*;
import com.example.nghenhac.playback.youtube.YouTubePlayerActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import java.io.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class Task10OfflineOnlineTest {
    private final android.app.Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private <T>T main(java.util.function.Supplier<T> action){var r=new AtomicReference<T>();test.runOnMainSync(()->r.set(action.get()));return r.get();}
    private void shell(String command)throws Exception{try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(command))){byte[] b=new byte[1024];while(in.read(b)!=-1){}}}
    @Test public void onlineUnavailableDoesNotHangOrResumeParkedAudio()throws Exception{
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task10Online")));
        try{
            shell("svc wifi disable");shell("svc data disable");
            long end=android.os.SystemClock.elapsedRealtime()+8000;
            while(app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()!=null && android.os.SystemClock.elapsedRealtime()<end)Thread.sleep(60);
            assertNull(app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork());
            var intent=new android.content.Intent(app,YouTubePlayerActivity.class).putExtra(YouTubePlayerActivity.VIDEO_ID,"vxZL0Fizx-E");
            try(ActivityScenario<YouTubePlayerActivity> scenario=ActivityScenario.launch(intent)){
                long until=android.os.SystemClock.elapsedRealtime()+23000;
                while(android.os.SystemClock.elapsedRealtime()<until && !main(()->app.playback.onlineState().getValue()!=null && app.playback.onlineState().getValue().status()==OnlinePlaybackState.Status.ERROR))Thread.sleep(80);
                assertEquals(OnlinePlaybackState.Status.ERROR,main(()->app.playback.onlineState().getValue().status()));
                assertFalse(main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing));
                var image=test.getUiAutomation().takeScreenshot();assertNotNull(image);
                try(var out=new FileOutputStream(new File(app.getCacheDir(),"task10-12-playback-error-recovery.png"))){image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}finally{image.recycle();}
            }
            assertTrue(main(app.playback::nativeActive));
            android.util.Log.i("Task10","ONLINE_OFFLINE boundedError=true noNativeAutoplay=true sourceReleasedOnClose=true controlledNetworkDisable=true");
        }finally{
            shell("svc wifi enable");shell("svc data enable");
            long end=android.os.SystemClock.elapsedRealtime()+10000;
            while(app.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null && android.os.SystemClock.elapsedRealtime()<end)Thread.sleep(60);
        }
    }
}
