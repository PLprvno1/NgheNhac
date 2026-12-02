package com.example.nghenhac.playback.nativeaudio;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import android.media.*;
import android.os.SystemClock;
import com.example.nghenhac.*;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.ui.settings.Appearance;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import java.io.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

@androidx.test.filters.SdkSuppress(minSdkVersion=26)
@RunWith(AndroidJUnit4.class)
public final class Task10FeaturesTest {
    private final android.app.Instrumentation test=InstrumentationRegistry.getInstrumentation();
    private final MusicApplication app=MusicApplication.from(test.getTargetContext());
    private <T>T main(java.util.function.Supplier<T> action){var r=new AtomicReference<T>();test.runOnMainSync(()->r.set(action.get()));return r.get();}
    private void await(String name,java.util.function.BooleanSupplier check,long ms){long end=SystemClock.elapsedRealtime()+ms;while(!check.getAsBoolean() && SystemClock.elapsedRealtime()<end)SystemClock.sleep(60);assertTrue(name,check.getAsBoolean());}
    private void shot(String name)throws Exception{var b=test.getUiAutomation().takeScreenshot();assertNotNull(b);try(var out=new FileOutputStream(new File(app.getCacheDir(),"task10-"+name+".png"))){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}finally{b.recycle();}}
    private boolean playing(){return main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing);}
    private void start(){var track=app.downloads.asLocal(app.database.downloads().bySource("YTDLP_YOUTUBE:lGvl_94Bb_M"));assertNotNull(track);main(()->{app.playback.play(Collections.singletonList(track),track);return null;});await("Native playing",this::playing,10000);}
    @Test public void focusManualPauseSleepAndSignalUseTheExistingPlayer()throws Exception{
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            start();
            AudioManager audio=app.getSystemService(AudioManager.class);
            var request=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                .setOnAudioFocusChangeListener(change->{}).build();
            assertEquals(AudioManager.AUDIOFOCUS_REQUEST_GRANTED,audio.requestAudioFocus(request));
            try{
                await("Transient interruption",()->!playing(),5000);
                main(()->{app.playback.pauseNativePlayback();return null;});
            }finally{audio.abandonAudioFocusRequest(request);}
            SystemClock.sleep(500);assertFalse(playing());
            main(()->{app.playback.toggle();return null;});await("User resume",this::playing,5000);
            var permanent=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()).setOnAudioFocusChangeListener(change->{}).build();
            assertEquals(AudioManager.AUDIOFOCUS_REQUEST_GRANTED,audio.requestAudioFocus(permanent));
            try{await("Permanent focus loss",()->!playing(),5000);}finally{audio.abandonAudioFocusRequest(permanent);}
            SystemClock.sleep(400);assertFalse(playing());
            main(()->{app.playback.toggle();return null;});await("Restart",this::playing,5000);
            var frames=new AtomicInteger();var capture=new PlaybackTools.SignalObserver(){
                public void status(PlaybackTools.CaptureStatus value){}
                public void frame(byte[] values,int rate,boolean fft){if(values.length>0 && rate>0)frames.incrementAndGet();}
            };
            main(()->{app.playbackTools.startSignal(capture);return null;});
            SystemClock.sleep(1800);
            var equalizer=main(()->app.playbackTools.equalizer().getValue());assertNotNull(equalizer);
            main(()->{app.playbackTools.stopSignal(capture);app.playbackTools.startSleepForDuration(400);return null;});
            await("Sleep timer pauses actual player",()->!playing(),5000);
            assertFalse(main(()->app.playbackTools.sleep().getValue().active()));
            android.util.Log.i("Task10","FOCUS transient=true manualPauseDoesNotAutoresume=true permanentLoss=true sleepTimer=true equalizerStatus="+equalizer.status+" visualizerFrames="+frames.get()+" physicalHeadset=NOT_TESTED");
        }finally{main(()->{app.playbackTools.cancelSleep();app.playback.pauseNativePlayback();return null;});}
    }
    @Test public void featureScreensAndThemesRemainUsable()throws Exception{
        int before=Appearance.mode(app);
        try{
            for(int mode:new int[]{Appearance.LIGHT,Appearance.DARK,Appearance.SYSTEM}){
                main(()->{Appearance.select(app,mode);return null;});
                try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
                    SystemClock.sleep(500);scenario.onActivity(host->assertNotNull(host.findViewById(R.id.mini_player)));
                    shot(mode==Appearance.LIGHT?"13-light-theme":mode==Appearance.DARK?"14-dark-theme":"16-system-theme");
                }
            }
            for(Class<? extends android.app.Activity> screen:Arrays.asList(
                com.example.nghenhac.ui.player.LyricsActivity.class,
                com.example.nghenhac.ui.player.EqualizerActivity.class,
                com.example.nghenhac.ui.player.VisualizerActivity.class,
                com.example.nghenhac.ui.stats.ListeningStatsActivity.class,
                com.example.nghenhac.ui.personal.PersonalizationActivity.class,
                com.example.nghenhac.ui.personal.WrappedActivity.class,
                com.example.nghenhac.ui.download.DownloadManagerActivity.class,
                com.example.nghenhac.ui.download.OfflineMusicActivity.class)){
                try(ActivityScenario<?> scenario=ActivityScenario.launch(screen)){
                    SystemClock.sleep(350);scenario.onActivity(host->assertFalse(host.isFinishing()));
                    if(screen==com.example.nghenhac.ui.download.OfflineMusicActivity.class)shot("15-downloaded-track-regression");
                }
            }
            var lyrics=new com.example.nghenhac.data.lyrics.LyricsRepository(app);String key="TASK10:"+UUID.randomUUID();
            try{
                var doc=lyrics.save(key,"[00:00.00]A\n[00:01.00]B",com.example.nghenhac.data.lyrics.LyricsDocument.Format.LRC,com.example.nghenhac.data.lyrics.LyricsDocument.Source.FILE);
                assertTrue(doc.synced());assertEquals(500,lyrics.adjust(key,500).userOffsetMs);
            }finally{lyrics.delete(key);}
            android.util.Log.i("Task10","FEATURE_SMOKE themeLightDarkSystem=true lyricsOffsetIsolated=true effectsStatisticsRecommendationsWrappedDownloadsScreens=true UIOnlyNoPhysicalClaims=true");
        }finally{main(()->{Appearance.select(app,before);return null;});}
    }
}
