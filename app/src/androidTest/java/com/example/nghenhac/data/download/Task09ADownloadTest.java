package com.example.nghenhac.data.download;

import android.net.Uri;
import android.os.SystemClock;
import androidx.annotation.OptIn;
import androidx.media3.common.util.UnstableApi;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.MainActivity;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.download.resolver.ResolverRequest;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
@OptIn(markerClass=UnstableApi.class)
public final class Task09ADownloadTest {
    private final MusicApplication app=MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
    private static <T>T main(Supplier<T> supplier){
        var result=new AtomicReference<T>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->result.set(supplier.get()));return result.get();
    }
    private void enabled(){assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("task09aDownload")));}
    @Test public void missingPublishedFileReconcilesOnlyTheIsolatedJournal() throws Exception {
        var room=androidx.room.Room.inMemoryDatabaseBuilder(app,com.example.nghenhac.data.database.MusicDatabase.class).build();
        var cache=new File(app.getCacheDir(),"resolver-missing-"+java.util.UUID.randomUUID());
        assertTrue(cache.mkdir());
        try{
            var row=new DownloadTask();row.id="missing-only-fixture";row.sourceKey="LICENSED:missing-only-fixture";
            row.state=DownloadTask.COMPLETED;row.localUri="content://media/external/audio/media/9223372036854775806";
            row.bytes=10;room.downloads().insert(row);
            var repository=new DownloadRepository(app,room.downloads(),cache);
            var latch=new java.util.concurrent.CountDownLatch(1);var result=new AtomicReference<DownloadTask>();
            repository.resolve(row.sourceKey,x->{result.set(x);latch.countDown();});
            assertTrue(latch.await(3,java.util.concurrent.TimeUnit.SECONDS));assertNull(result.get());
            assertEquals("missing",room.downloads().byId(row.id).failure);
        }finally{room.close();cache.delete();}
    }
    @Test public void actualCccMp3IsPublishedWithAttributionAndNoMediaLocatorInRoom() throws Exception {
        enabled();var row=app.database.downloads().bySource(ResolverRequest.KEY);
        assertNotNull(row);assertEquals(DownloadTask.COMPLETED,row.state);
        assertEquals("",row.url);assertEquals("audio/mpeg",row.mime);assertEquals(42_175_542,row.bytes);
        assertTrue(row.durationMs>=2_633_000 && row.durationMs<=2_638_000);
        assertTrue(new DownloadFileStore(app).published(row));assertNotNull(app.downloads.asLocal(row));
        var extractor=new android.media.MediaExtractor();
        try{
            extractor.setDataSource(app,Uri.parse(row.localUri),null);
            assertEquals("audio/mpeg",extractor.getTrackFormat(0).getString(android.media.MediaFormat.KEY_MIME));
            assertEquals(1,extractor.getTrackCount());
        }finally{extractor.release();}
        String evidence;
        try(var input=new java.io.FileInputStream(new File(app.getFilesDir(),"download-attribution/"+row.id+".json"))){
            var bytes=new java.io.ByteArrayOutputStream();byte[] block=new byte[4096];int n;
            while((n=input.read(block))!=-1)bytes.write(block,0,n);
            evidence=bytes.toString(StandardCharsets.UTF_8.name());
        }
        var json=new org.json.JSONObject(evidence);
        assertEquals("CC BY 4.0",json.getString("license"));assertTrue(json.getString("attribution").contains(ResolverRequest.PAGE));
        assertFalse(evidence.contains("cdn.media.ccc.de"));
        android.util.Log.i("Task09A","OUTPUT completed bytes="+row.bytes+" mime="+row.mime+" durationMs="+row.durationMs+" mediaLocatorInRoom=false attribution=true");
    }
    @Test public void downloadedRecordingPositionAdvancesWhileOfflineAtLauncher() throws Exception {
        enabled();
        var network=app.getSystemService(android.net.ConnectivityManager.class);
        assertNull("Run this test with WiFi/mobile disabled",network.getActiveNetwork());
        var row=app.database.downloads().bySource(ResolverRequest.KEY);
        var track=app.downloads.asLocal(row);assertNotNull(track);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            main(()->{app.playback.connect();app.playback.play(List.of(track),track);return null;});
            try{
                long limit=SystemClock.elapsedRealtime()+10000;
                while(SystemClock.elapsedRealtime()<limit && !main(()->app.playback.state().getValue()!=null && app.playback.state().getValue().playing))
                    SystemClock.sleep(50);
                assertTrue(main(()->app.playback.state().getValue().playing));
                String id=main(()->app.playback.state().getValue().item.mediaId);
                try(var pipe=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand("input keyevent KEYCODE_HOME")){
                    SystemClock.sleep(350);
                }
                long a=main(()->app.playback.positionInItem(id));SystemClock.sleep(1100);
                long b=main(()->app.playback.positionInItem(id));
                assertTrue("Position advances at launcher",b-a>650);
                assertTrue(app.getSystemService(android.app.NotificationManager.class).getActiveNotifications().length>0);
                android.util.Log.i("Task09A","OFFLINE_BACKGROUND positionA="+a+" positionB="+b+" notification=true");
            }finally{main(()->{app.playback.pauseNativePlayback();app.playback.disconnect();return null;});}
        }
    }
}
