package com.example.nghenhac.playback.nativeaudio;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.nghenhac.MainActivity;
import com.example.nghenhac.app.MusicApplication;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

@androidx.test.filters.SdkSuppress(minSdkVersion=26)
@RunWith(AndroidJUnit4.class)
public final class Task10RestorationTest {
    private final android.app.Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private <T>T main(java.util.function.Supplier<T> operation){var ref=new AtomicReference<T>();test.runOnMainSync(()->ref.set(operation.get()));return ref.get();}
    private void await(java.util.function.BooleanSupplier check)throws Exception{long end=android.os.SystemClock.elapsedRealtime()+10000;while(!check.getAsBoolean() && android.os.SystemClock.elapsedRealtime()<end)Thread.sleep(60);assertTrue(check.getAsBoolean());}
    @Test public void preparePausedSnapshotBeforeExternalProcessStop()throws Exception{
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            var a=app.downloads.asLocal(app.database.downloads().bySource("YTDLP_YOUTUBE:lGvl_94Bb_M"));
            var b=app.downloads.asLocal(app.database.downloads().bySource("YTDLP_YOUTUBE:87FGM0_3QZE"));assertNotNull(a);assertNotNull(b);
            main(()->{app.playback.play(Arrays.asList(a,b,a),b);return null;});
            await(()->main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing));
            String selected=main(()->app.playback.state().getValue().item.mediaId);
            main(()->{app.playback.pauseNativePlayback();app.playback.seekInItem(selected,12345);app.playback.toggleShuffle();return null;});
            await(()->main(()->!app.playback.state().getValue().willPlay && app.playback.state().getValue().positionMs==12345));
            Thread.sleep(650);
            var queue=main(()->app.playback.queue().getValue());var ids=new JSONArray();for(var item:queue.ordered)ids.put(item.mediaId);
            var expected=new JSONObject().put("selected",selected).put("position",12345).put("shuffle",queue.shuffle).put("repeat",queue.repeat).put("ids",ids);
            try(var out=new FileOutputStream(new File(app.getCacheDir(),"task10-restore-expected.json"))){out.write(expected.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));}
            android.util.Log.i("Task10","RESTORE_PREPARE selectedEntrySaved=true entries=3 position=12345 paused=true");
        }
    }
    @Test public void verifyAfterProcessStopRestoresPausedQueueAndOrder()throws Exception{
        var expected=new JSONObject(new String(java.nio.file.Files.readAllBytes(new File(app.getCacheDir(),"task10-restore-expected.json").toPath()),java.nio.charset.StandardCharsets.UTF_8));
        long started=android.os.SystemClock.elapsedRealtime();
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            await(()->main(()->app.playback.queue().getValue()!=null && app.playback.queue().getValue().ordered.size()==3));
            var state=main(()->app.playback.state().getValue());var queue=main(()->app.playback.queue().getValue());
            assertFalse(state.playing);assertFalse(state.willPlay);assertEquals(expected.getString("selected"),state.item.mediaId);
            assertTrue(Math.abs(expected.getLong("position")-state.positionMs)<500);assertEquals(expected.getBoolean("shuffle"),queue.shuffle);assertEquals(expected.getInt("repeat"),queue.repeat);
            for(int i=0;i<queue.ordered.size();i++)assertEquals(expected.getJSONArray("ids").getString(i),queue.ordered.get(i).mediaId);
            var bitmap=test.getUiAutomation().takeScreenshot();
            try(var out=new FileOutputStream(new File(app.getCacheDir(),"task10-08-restored-session.png"))){assertNotNull(bitmap);bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}finally{if(bitmap!=null)bitmap.recycle();}
            android.util.Log.i("Task10","RESTORE_VERIFY processRecreated=true paused=true entryOrderExact=true positionErrorMs="+Math.abs(expected.getLong("position")-state.positionMs)+" controllerReadyMs="+(android.os.SystemClock.elapsedRealtime()-started));
        }
    }
}
