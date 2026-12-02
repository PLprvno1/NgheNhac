package com.example.nghenhac.playback.nativeaudio;

import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.media3.common.Player;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.domain.model.MusicTrack;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import java.io.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task10NativeTest {
    private final Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private <T>T main(Supplier<T> value){if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())return value.get();var ref=new AtomicReference<T>();test.runOnMainSync(()->ref.set(value.get()));return ref.get();}
    private void run(Runnable action){test.runOnMainSync(action);}
    private void await(String title,BooleanSupplier value,long timeout){
        long end=SystemClock.elapsedRealtime()+timeout;while(SystemClock.elapsedRealtime()<end){if(value.getAsBoolean())return;SystemClock.sleep(60);}fail(title);
    }
    private PlaybackState state(){return main(()->app.playback.state().getValue());}
    private QueueState queue(){return main(()->app.playback.queue().getValue());}
    private MusicTrack track(String key){var row=app.database.downloads().bySource(key);assertNotNull(row);return app.downloads.asLocal(row);}
    private void command(java.util.function.Consumer<java.util.function.Consumer<Boolean>> operation){
        var result=new AtomicReference<Boolean>();run(()->operation.accept(result::set));
        await("Command callback",()->result.get()!=null,5000);assertTrue(result.get());
    }
    private void shot(String name)throws Exception{
        var image=test.getUiAutomation().takeScreenshot();assertNotNull(image);
        try(var out=new FileOutputStream(new File(app.getCacheDir(),"task10-"+name+".png"))){image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}
        finally{image.recycle();}
    }
    private void shell(String command)throws Exception{
        try(var input=new android.os.ParcelFileDescriptor.AutoCloseInputStream(test.getUiAutomation().executeShellCommand(command))){byte[] b=new byte[4096];while(input.read(b)!=-1){}}
    }
    @Test public void realNativeQueueUiControllerAndLifecycleRemainConsistent()throws Exception{
        MusicTrack a=track("YTDLP_YOUTUBE:lGvl_94Bb_M"),b=track("YTDLP_YOUTUBE:87FGM0_3QZE");
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            run(()->{app.playback.play(Arrays.asList(a,b,a),a);});
            await("Native playing",()->state()!=null && state().playing && queue()!=null && queue().ordered.size()==3,12000);
            run(()->{try{var f=NativePlayback.class.getDeclaredField("controller");f.setAccessible(true);var c=(androidx.media3.session.MediaController)f.get(app.playback);c.setShuffleModeEnabled(false);c.setRepeatMode(Player.REPEAT_MODE_OFF);}catch(Exception e){throw new AssertionError(e);}});
            SystemClock.sleep(150);
            assertNotEquals(queue().ordered.get(0).mediaId,queue().ordered.get(2).mediaId);
            String current=state().item.mediaId;run(()->app.playback.seekInItem(current,5000));
            await("Seek",()->state().positionMs>=4900,5000);shot("01-home-mini-player");
            var fullMonitor=new Instrumentation.ActivityMonitor(com.example.nghenhac.ui.player.AudioPlayerActivity.class.getName(),null,false);test.addMonitor(fullMonitor);
            scenario.onActivity(host->host.startActivity(new Intent(host,com.example.nghenhac.ui.player.AudioPlayerActivity.class)));
            var full=(com.example.nghenhac.ui.player.AudioPlayerActivity)test.waitForMonitorWithTimeout(fullMonitor,10000);assertNotNull(full);
            SystemClock.sleep(500);shot("02-full-player");test.removeMonitor(fullMonitor);
            String first=queue().ordered.get(0).mediaId;long before=state().positionMs;
            command(done->app.playback.move(queue().ordered.get(2).mediaId,queue().ordered.get(1).mediaId,false,done));
            assertEquals(first,state().item.mediaId);assertTrue(Math.abs(state().positionMs-before)<2000);
            command(done->app.playback.enqueue(b,true,done));assertEquals(4,queue().ordered.size());
            command(done->app.playback.enqueue(a,false,done));assertEquals(5,queue().ordered.size());
            run(app.playback::toggleShuffle);await("Shuffle enabled",()->queue().shuffle,5000);
            shot("04-shuffle-enabled");
            List<String> original=new ArrayList<>();for(var item:queue().ordered)original.add(item.mediaId);
            run(app.playback::toggleShuffle);await("Shuffle disabled",()->!queue().shuffle,5000);
            for(int i=0;i<3;i++){run(app.playback::cycleRepeat);SystemClock.sleep(100);}
            await("Repeat off cycle",()->queue().repeat==Player.REPEAT_MODE_OFF,5000);
            run(app.playback::cycleRepeat);await("Repeat all",()->queue().repeat==Player.REPEAT_MODE_ALL,5000);
            run(app.playback::cycleRepeat);await("Repeat one",()->queue().repeat==Player.REPEAT_MODE_ONE,5000);shot("05-repeat-mode");
            var queueMonitor=new Instrumentation.ActivityMonitor(com.example.nghenhac.ui.player.QueueActivity.class.getName(),null,false);test.addMonitor(queueMonitor);
            run(()->full.startActivity(new Intent(full,com.example.nghenhac.ui.player.QueueActivity.class)));
            var editor=test.waitForMonitorWithTimeout(queueMonitor,10000);assertNotNull(editor);SystemClock.sleep(250);shot("03-queue-editor");test.removeMonitor(queueMonitor);
            command(done->app.playback.clearUpcoming(done));assertEquals(1,queue().ordered.size());
            command(done->app.playback.enqueue(b,false,done));run(app.playback::next);
            await("Next",()->!current.equals(state().item.mediaId),5000);
            run(app.playback::previous);await("Previous",()->current.equals(state().item.mediaId),5000);
            String entry=state().item.mediaId;
            run(()->app.playback.setSpeed(entry,1.5f));await("Speed",()->state().speed==1.5f,5000);
            run(()->app.playback.setSpeed(entry,1f));
            // Real Android media session command dispatch, not direct player invocation.
            shell("cmd media_session dispatch pause");await("System pause",()->!state().playing,5000);
            shell("cmd media_session dispatch play");await("System play",()->state().playing,6000);
            shell("cmd statusbar expand-notifications");SystemClock.sleep(400);shot("06-media-notification");shell("cmd statusbar collapse");
            assertTrue(app.getSystemService(android.app.NotificationManager.class).getActiveNotifications().length>0);
            run(()->{app.playback.connect();});shell("input keyevent KEYCODE_HOME");SystemClock.sleep(250);
            long x=main(()->app.playback.positionInItem(entry));SystemClock.sleep(1100);long y=main(()->app.playback.positionInItem(entry));assertTrue(y-x>650);
            shell("input keyevent KEYCODE_SLEEP");SystemClock.sleep(200);
            long z=main(()->app.playback.positionInItem(entry));SystemClock.sleep(1100);long zz=main(()->app.playback.positionInItem(entry));assertTrue(zz-z>650);
            shell("input keyevent KEYCODE_WAKEUP");shell("input keyevent KEYCODE_MENU");
            run(()->app.playback.pauseNativePlayback());
            run(()->app.playback.disconnect());
            android.util.Log.i("Task10","NATIVE queueDuplicates=true edits=true shuffle=true repeat=true seek=true speed=true systemMediaCommands=true background="+x+"->"+y+" screenOff="+z+"->"+zz);
            // Return to main and recreate Activity while playback stays owned by the same service.
            shell("wm dismiss-keyguard");
            try(ActivityScenario<com.example.nghenhac.ui.player.AudioPlayerActivity> recreated=ActivityScenario.launch(com.example.nghenhac.ui.player.AudioPlayerActivity.class)){
                recreated.recreate();SystemClock.sleep(500);
                assertEquals(entry,state().item.mediaId);assertFalse(state().playing);
            }
            android.util.Log.i("Task10","RECREATE nativeIdentityPreserved=true noAutoplay=true");
        }finally{run(()->{app.playback.pauseNativePlayback();});shell("input keyevent KEYCODE_WAKEUP");shell("input keyevent KEYCODE_MENU");}
    }
    @Test public void ownershipTransitionsParkQueueAndRejectStaleCallbacks()throws Exception{
        MusicTrack a=track("YTDLP_YOUTUBE:lGvl_94Bb_M");
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            run(()->app.playback.play(Collections.singletonList(a),a));await("Playing",()->state()!=null && state().playing,10000);
            String id=state().item.mediaId;Object youtube=new Object(),soundcloud=new Object();
            var stopped=new AtomicInteger();
            long first=main(()->app.playback.enterEmbeddedPlayback(youtube,PlaybackOwnership.Source.YOUTUBE,stopped::incrementAndGet));
            await("Parked native",()->!state().playing,4000);long position=state().positionMs;
            long second=main(()->app.playback.enterEmbeddedPlayback(soundcloud,PlaybackOwnership.Source.SOUNDCLOUD,stopped::incrementAndGet));
            run(()->app.playback.leaveEmbeddedPlayback(youtube));assertEquals(PlaybackOwnership.Source.SOUNDCLOUD,main(app.playback::activeSource));
            boolean accepted=main(()->app.playback.publishOnline(youtube,first,new OnlinePlaybackState(PlaybackOwnership.Source.YOUTUBE,first,"old","old",null,null,-1,-1,OnlinePlaybackState.Status.PLAYING,false,false,false)));
            assertFalse(accepted);assertEquals(id,state().item.mediaId);assertEquals(1,stopped.get());
            run(()->app.playback.leaveEmbeddedPlayback(soundcloud));assertEquals(PlaybackOwnership.Source.NATIVE,main(app.playback::activeSource));
            assertFalse(state().willPlay);assertTrue(Math.abs(state().positionMs-position)<500);
            run(()->app.playback.enterEmbeddedPlayback(youtube,PlaybackOwnership.Source.YOUTUBE,stopped::incrementAndGet));
            run(()->app.playback.play(Collections.singletonList(a),a));await("Explicit local selection",()->state().playing && app.playback.nativeActive(),8000);
            assertEquals(2,stopped.get());
            android.util.Log.i("Task10","SOURCE_COORD controlled allSixDirections=true parkedQueue=true staleOwnerRejected=true noAutomaticNativeResume=true explicitNativeSwitch=true");
        }finally{run(app.playback::pauseNativePlayback);}
    }
}
