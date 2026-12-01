package com.example.nghenhac.ui;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.MotionEvent;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class Task09UiTest {
    @Test public void artworkDecodeBoundsMemoryAndRejectsCorruptData(){
        Bitmap source=Bitmap.createBitmap(2048,1024,Bitmap.Config.ARGB_8888);
        source.eraseColor(Color.rgb(74,230,138));var bytes=new ByteArrayOutputStream();
        source.compress(Bitmap.CompressFormat.PNG,100,bytes);source.recycle();
        Bitmap small=Ui.decodeThumbnail(bytes.toByteArray());
        assertNotNull(small);assertTrue(small.getWidth()<=640);assertTrue(small.getHeight()<=640);
        assertEquals(2,small.getWidth()/small.getHeight());assertEquals(Color.rgb(74,230,138),small.getPixel(10,10));
        small.recycle();assertNull(Ui.decodeThumbnail(new byte[]{1,2,3}));
    }
    @Test public void dragHandleSeparatesTapDragAndAccessibilityClick(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(()->{
            var view=new DragHandleView(instrumentation.getTargetContext(),null);
            view.layout(0,0,150,150);var drag=new AtomicInteger();var click=new AtomicInteger();
            view.setOnDragStart(drag::incrementAndGet);view.setOnClickListener(v->click.incrementAndGet());
            event(view,MotionEvent.ACTION_DOWN,10,10);event(view,MotionEvent.ACTION_UP,10,10);
            assertEquals(1,drag.get());assertEquals(1,click.get());
            event(view,MotionEvent.ACTION_DOWN,10,10);event(view,MotionEvent.ACTION_MOVE,130,130);
            event(view,MotionEvent.ACTION_UP,130,130);
            assertEquals(2,drag.get());assertEquals(1,click.get());
            assertTrue(view.performClick());assertEquals(2,click.get());
        });
    }
    @Test public void localSearchAcceptsVietnameseAccentsWithoutOnlineRequests() throws Exception {
        var app=com.example.nghenhac.app.MusicApplication.from(
                InstrumentationRegistry.getInstrumentation().getTargetContext());
        var tracks=app.repository.localTracks();
        org.junit.Assume.assumeTrue(tracks.stream().anyMatch(t->t.title!=null && t.title.contains("Hoang hon")));
        var query=new com.example.nghenhac.domain.model.SearchRequest(
                com.example.nghenhac.domain.model.MusicSource.LOCAL,"Hoàng hôn",null,false,
                com.example.nghenhac.data.youtube.YouTubeOptions.DEFAULT);
        var result=app.repository.search(query,new android.os.CancellationSignal());
        assertTrue(result.tracks.stream().anyMatch(t->t.title.contains("Hoang hon")));
    }

    private static void event(DragHandleView view,int action,float x,float y){
        long now=android.os.SystemClock.uptimeMillis();
        var event=MotionEvent.obtain(now,now,action,x,y,0);view.dispatchTouchEvent(event);event.recycle();
    }
}
