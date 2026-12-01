package com.example.nghenhac.data.download;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.data.download.resolver.PythonMediaResolver;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task09ERuntimeTest {
    private int pss(){var info=new android.os.Debug.MemoryInfo();android.os.Debug.getMemoryInfo(info);return info.getTotalPss();}
    @Test public void pythonIsLazyAndDebugProfileWorks()throws Exception{
        var test=InstrumentationRegistry.getInstrumentation();
        boolean expected=!"true".equals(InstrumentationRegistry.getArguments().getString("standardBuild"));
        assertEquals(expected,BuildConfig.PYTHON_RESOLVER_ENABLED);
        int before=pss();
        if(expected){
            var type=Class.forName("com.chaquo.python.Python");
            assertFalse((Boolean)type.getMethod("isStarted").invoke(null));
        }else assertThrows(ClassNotFoundException.class,()->Class.forName("com.chaquo.python.Python"));
        var status=new AtomicReference<String>();var failure=new AtomicReference<String>();
        test.runOnMainSync(()->new PythonMediaResolver(test.getTargetContext()).status(status::set,failure::set));
        long end=android.os.SystemClock.elapsedRealtime()+15000;
        while(status.get()==null && failure.get()==null && android.os.SystemClock.elapsedRealtime()<end)android.os.SystemClock.sleep(50);
        if(expected){
            assertNotNull(status.get());var json=new org.json.JSONObject(status.get());
            assertEquals("3.13.16",json.getString("python"));assertEquals("2026.11.23",json.getString("ytdlp"));
        }else assertEquals("DISABLED",failure.get());
        android.os.SystemClock.sleep(300);
        android.util.Log.i("Task09E","MEMORY_SAMPLE profile="+(expected?"demo":"standard")+" lazyBefore=true pssBeforeKb="+before+" pssAfterKb="+pss());
    }
}
