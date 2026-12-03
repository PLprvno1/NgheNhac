package com.example.nghenhac.python;

import android.content.Context;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

/** Only called from the resolver worker. No Application startup hook. */
public final class EmbeddedPythonBridge {
    private EmbeddedPythonBridge() {}
    private static synchronized Python runtime(Context context) {
        if (!Python.isStarted()) Python.start(new AndroidPlatform(context.getApplicationContext()));
        return Python.getInstance();
    }
    public static String status(Context context) {
        return runtime(context).getModule("audio_resolver").callAttr("runtime_status").toString();
    }
    public static String youtubeResolve(Context context,String requestJson){
        return runtime(context).getModule("youtube_resolver").callAttr("resolve",requestJson).toString();
    }
    public static String soundcloudResolve(Context context,String requestJson){
        return runtime(context).getModule("soundcloud_resolver").callAttr("resolve",requestJson).toString();
    }
    /** TASK15: short-lived public AAC HLS locator for native playback (never a download). */
    public static String soundcloudStream(Context context,String requestJson){
        return runtime(context).getModule("soundcloud_stream").callAttr("resolve_stream",requestJson).toString();
    }
    public static String resolve(Context context, String requestJson) {
        return runtime(context).getModule("audio_resolver").callAttr("resolve", requestJson).toString();
    }
}
