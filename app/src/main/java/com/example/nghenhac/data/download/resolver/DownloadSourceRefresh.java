package com.example.nghenhac.data.download.resolver;

import android.content.Context;
import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.data.download.DownloadSourceResolver;
import java.util.function.*;

/** Refreshes an expiring source using its stable identity, never its cached media URL. */
public final class DownloadSourceRefresh {
    private DownloadSourceRefresh(){}
    public static boolean supported(String key){
        return BuildConfig.DEBUG && (key.startsWith(YouTubeDirectDescriptor.PREFIX) && BuildConfig.YOUTUBE_DIRECT_RESOLVER_ENABLED
            || key.startsWith(SoundCloudDownloadRequest.DIRECT_PREFIX) && BuildConfig.SOUNDCLOUD_DIRECT_RESOLVER_ENABLED);
    }
    public static void resolve(Context context,String key,long generation,DownloadSourceResolver registry,
            BooleanSupplier current,BiConsumer<DownloadSourceResolver.Source,String> done){
        var python=new PythonMediaResolver(context);
        java.util.function.Consumer<org.json.JSONObject> result=json->{
            if(!current.getAsBoolean())return;
            try{
                if(!"CANDIDATE".equals(json.optString("status"))){
                    String code=json.optString("code");
                    String safe=code.equals("TIMEOUT") || code.equals("NETWORK_TIMEOUT")?"timeout":
                        code.equals("ORIGINAL_REQUIRES_AUTH")?"auth":
                        code.equals("UPLOADER_DOWNLOAD_DISABLED")?"disabled":
                        code.equals("ACCESS_DENIED") || code.equals("NO_UNPROTECTED_DIRECT_AUDIO")?"source":"resolver";
                    done.accept(null,safe);return;
                }
                DownloadSourceResolver.Source source;
                if(key.startsWith(YouTubeDirectDescriptor.PREFIX)){
                    var request=new YouTubeDownloadRequest(key.substring(YouTubeDirectDescriptor.PREFIX.length()),
                        "https://www.youtube.com/watch?v="+key.substring(YouTubeDirectDescriptor.PREFIX.length()),generation);
                    source=registry.registerYouTubeDirect(YouTubeDirectDescriptor.parse(request,json));
                }else{
                    var request=new SoundCloudDownloadRequest(key.substring(SoundCloudDownloadRequest.DIRECT_PREFIX.length()),generation);
                    source=registry.registerSoundCloudDirect(SoundCloudDirectDescriptor.parse(request,json));
                }
                if(BuildConfig.DEBUG)android.util.Log.i("Task09E","SOURCE_REFRESH ready=true cachedLocatorUsed=false provider="+(key.startsWith(YouTubeDirectDescriptor.PREFIX)?"YouTube":"SoundCloud"));
                done.accept(source,null);
            }catch(Exception invalid){done.accept(null,"source");}
        };
        if(key.startsWith(YouTubeDirectDescriptor.PREFIX)){
            String id=key.substring(YouTubeDirectDescriptor.PREFIX.length());
            python.youtubeDirect(new YouTubeDownloadRequest(id,"https://www.youtube.com/watch?v="+id,generation),current,result);
        }else if(key.startsWith(SoundCloudDownloadRequest.DIRECT_PREFIX)){
            python.soundcloudDirect(new SoundCloudDownloadRequest(key.substring(SoundCloudDownloadRequest.DIRECT_PREFIX.length()),generation),current,result);
        }else done.accept(null,"source");
    }
}
