package com.example.nghenhac.data.download.resolver;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.example.nghenhac.BuildConfig;
import org.json.JSONObject;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** One extraction at a time. Cancellation invalidates results; it cannot kill CPython. */
public final class PythonMediaResolver {
    private static final ThreadPoolExecutor WORKER=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(2),new ThreadPoolExecutor.AbortPolicy());
    private static final ScheduledExecutorService DEADLINES=Executors.newSingleThreadScheduledExecutor();
    interface Transport { String call(String method,String payload) throws Exception; }
    private final Transport transport;
    private final long deadlineMillis;
    private final Context context;
    private final Handler main=new Handler(Looper.getMainLooper());
    public PythonMediaResolver(Context context){
        this.context=context.getApplicationContext();this.transport=this::bridge;this.deadlineMillis=40_000;
    }
    PythonMediaResolver(Context context,Transport transport,long deadlineMillis){
        this.context=context.getApplicationContext();this.transport=transport;this.deadlineMillis=deadlineMillis;
    }
    private String bridge(String method, String payload) throws Exception {
        if(!BuildConfig.DEBUG || !BuildConfig.PYTHON_RESOLVER_ENABLED)throw new ResolverException("DISABLED");
        try {
            var type=Class.forName("com.example.nghenhac.python.EmbeddedPythonBridge");
            return (String)(payload==null?type.getMethod(method,Context.class).invoke(null,context)
                    :type.getMethod(method,Context.class,String.class).invoke(null,context,payload));
        }catch(java.lang.reflect.InvocationTargetException error){throw new ResolverException("PYTHON_RUNTIME_FAILED");}
        catch(ReflectiveOperationException | LinkageError error){throw new ResolverException("PYTHON_INITIALIZATION_FAILED");}
    }
    public void status(Consumer<String> success, Consumer<String> failure){
        try{WORKER.execute(()->{try{String result=transport.call("status",null);main.post(()->success.accept(result));}
            catch(Exception error){main.post(()->failure.accept(code(error)));}});}
        catch(RejectedExecutionException busy){main.post(()->failure.accept("BUSY"));}
    }
    public void resolve(ResolverRequest request, Consumer<ResolvedAudioSource> success, Consumer<String> failure) {
        if(!request.approved()){main.post(()->failure.accept("AUTHORIZATION_REQUIRED"));return;}
        var finished=new java.util.concurrent.atomic.AtomicBoolean();
        var timeout=DEADLINES.schedule(()->{
            if(finished.compareAndSet(false,true)){
                boolean wasCancelled=request.cancelled().get();request.cancel();
                main.post(()->failure.accept(wasCancelled?"CANCELLED":"TIMEOUT"));
            }
        },deadlineMillis,TimeUnit.MILLISECONDS);
        try{WORKER.execute(()->{
            try{
                if(request.cancelled().get())throw new ResolverException("CANCELLED");
                var json=new JSONObject().put("request",request.requestId()).put("provider",request.provider())
                        .put("content",request.contentId()).put("page",request.page())
                        .put("authorization",request.authorization()).put("generation",request.generation());
                var result=ResolvedAudioSource.validate(request,transport.call("resolve",json.toString()));
                if(finished.compareAndSet(false,true))main.post(()->{
                    if(!request.cancelled().get())success.accept(result);
                });
            }catch(Exception error){
                if(finished.compareAndSet(false,true))main.post(()->failure.accept(code(error)));
            }finally{timeout.cancel(false);}
        });}catch(RejectedExecutionException busy){
            timeout.cancel(false);finished.set(true);main.post(()->failure.accept("BUSY"));
        }
    }
    public void youtubeDirect(YouTubeDownloadRequest request, java.util.function.BooleanSupplier current,
                              Consumer<JSONObject> done) {
        var finished=new java.util.concurrent.atomic.AtomicBoolean();
        java.util.function.Consumer<JSONObject> deliver=result->{
            if(finished.compareAndSet(false,true))main.post(()->{if(current.getAsBoolean())done.accept(result);});
        };
        var timeout=DEADLINES.schedule(()->deliver.accept(directError("TIMEOUT","DEADLINE")),deadlineMillis,TimeUnit.MILLISECONDS);
        try{WORKER.execute(()->{
            try{
                if(finished.get())return;
                var payload=new JSONObject().put("video_id",request.videoId()).put("page",request.canonicalPage())
                    .put("generation",request.generation());
                deliver.accept(new JSONObject(transport.call("youtubeResolve",payload.toString())));
            }catch(Exception failure){deliver.accept(directError(code(failure),"RUNTIME"));}
            finally{timeout.cancel(false);}
        });}catch(RejectedExecutionException busy){timeout.cancel(false);deliver.accept(directError("BUSY","QUEUE"));}
    }
    public void soundcloudDirect(SoundCloudDownloadRequest request,java.util.function.BooleanSupplier current,
                                 Consumer<JSONObject> done){
        var finished=new java.util.concurrent.atomic.AtomicBoolean();
        Consumer<JSONObject> deliver=result->{
            if(finished.compareAndSet(false,true))main.post(()->{if(current.getAsBoolean())done.accept(result);});
        };
        var timeout=DEADLINES.schedule(()->deliver.accept(directError("TIMEOUT","DEADLINE")),deadlineMillis,TimeUnit.MILLISECONDS);
        try{WORKER.execute(()->{
            try{
                if(finished.get())return;
                var payload=new JSONObject().put("page",request.page()).put("generation",request.generation());
                deliver.accept(new JSONObject(transport.call("soundcloudResolve",payload.toString())));
            }catch(Exception failure){deliver.accept(directError(code(failure),"RUNTIME"));}
            finally{timeout.cancel(false);}
        });}catch(RejectedExecutionException busy){timeout.cancel(false);deliver.accept(directError("BUSY","QUEUE"));}
    }
    private static JSONObject directError(String code,String stage){
        var result=new JSONObject();
        try{result.put("status","BLOCKED").put("code",code).put("stage",stage);}
        catch(org.json.JSONException impossible){throw new IllegalStateException(impossible);}
        return result;
    }
    private static String code(Exception error){return error instanceof ResolverException known?known.code:"DESCRIPTOR_INVALID";}
}
