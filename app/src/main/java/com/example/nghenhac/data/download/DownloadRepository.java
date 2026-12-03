package com.example.nghenhac.data.download;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;

import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.domain.model.MusicTrack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class DownloadRepository {
    private final Context context;
    private final DownloadDao dao;
    private final DownloadFileStore files;
    private final java.util.concurrent.ExecutorService control = Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ExecutorService io = Executors.newFixedThreadPool(2);
    private final java.util.concurrent.Semaphore encodeSlot = new java.util.concurrent.Semaphore(1, true);
    private final AudioConverter converter = new AudioConverter();
    private final Object publication=new Object();
    interface TransferCall {
        void run(DownloadSourceResolver.Source source,File stage,java.util.function.BooleanSupplier cancelled,
                 AudioDownloadClient.Progress progress,java.util.Map<String,String> headers)throws IOException;
    }
    private final TransferCall transferCall;
    private final ConcurrentHashMap<String, Cancellation> active = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> directAddresses = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Refresh> refreshing = new ConcurrentHashMap<>();
    private static final class Refresh {
        final String nonce=UUID.randomUUID().toString();
        final AtomicBoolean valid=new AtomicBoolean(true);
    }
    private final LiveData<List<DownloadTask>> observedTasks;
    private final File cache;
    public final DownloadSourceResolver resolver;

    private static final class Cancellation {
        final AtomicBoolean cancelled = new AtomicBoolean();
        boolean committed;
        boolean isCancelled() { return cancelled.get(); }
        synchronized void stop() { if (!committed) cancelled.set(true); }
    }

    public DownloadRepository(Context context, DownloadDao dao) {
        this(context, dao, new File(context.getCacheDir(), "downloads"));
    }

    DownloadRepository(Context context, DownloadDao dao, File cache) {
        this(context,dao,cache,AudioDownloadClient::download);
    }
    DownloadRepository(Context context,DownloadDao dao,File cache,TransferCall transferCall) {
        this.transferCall=transferCall;
        this.context = context;
        this.dao = dao;
        this.observedTasks=dao.observe();
        files = new DownloadFileStore(context);
        this.cache = cache;
        resolver = new DownloadSourceResolver(context);
        control.execute(this::recover);
    }

    public LiveData<List<DownloadTask>> tasks() { return observedTasks; }

    public void resolve(String key, Consumer<DownloadTask> callback) {
        control.execute(() -> {
            DownloadTask task = dao.bySource(key);
            if (task != null && DownloadTask.COMPLETED.equals(task.state) && !files.published(task)) {
                missing(task);
                task = null;
            } else if (task != null && DownloadTask.COMPLETED.equals(task.state)) {
                repairIdentity(task);
            }
            DownloadTask result = task;
            ContextCompat.getMainExecutor(context).execute(() -> callback.accept(result));
        });
    }

    public void start(Context host, DownloadSourceResolver.Source source) {
        startResolved(host,source,null);
    }
    private void startResolved(Context host,DownloadSourceResolver.Source source,String nonce){
        var intent=new Intent(host,TransferService.class).putExtra("key",source.key())
            .putExtra("title",source.title()).putExtra("url",source.url());
        if(nonce!=null)intent.putExtra("refreshNonce",nonce);
        ContextCompat.startForegroundService(host,intent);
    }

    public void retry(Context host, DownloadTask selected) {
        control.execute(()->{
            DownloadTask task=dao.byId(selected.id);
            if(task==null || !canRetryWithAddress(task) || active.containsKey(task.id) || refreshing.containsKey(task.id))return;
            if(com.example.nghenhac.data.download.resolver.DownloadSourceRefresh.supported(task.sourceKey)){
                var ticket=new Refresh();refreshing.put(task.id,ticket);
                task.failure=null;task.bytes=0;task.total=-1;state(task,DownloadTask.RESOLVING);
                ContextCompat.getMainExecutor(context).execute(()->{
                    if(!ticket.valid.get())return;
                    var network=context.getSystemService(android.net.ConnectivityManager.class);
                    if(network.getActiveNetwork()==null){refreshFailed(task,ticket,"offline");return;}
                    com.example.nghenhac.data.download.resolver.DownloadSourceRefresh.resolve(context,task.sourceKey,
                        System.nanoTime(),resolver,()->ticket.valid.get() && refreshing.get(task.id)==ticket,(source,error)->{
                            if(source==null){refreshFailed(task,ticket,error);return;}
                            if(host instanceof androidx.lifecycle.LifecycleOwner owner &&
                                    !owner.getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)){
                                refreshFailed(task,ticket,"interrupted");return;
                            }
                            try{startResolved(host,source,ticket.nonce);}
                            catch(RuntimeException failure){refreshFailed(task,ticket,"interrupted");}
                        });
                });
            }else{
                DownloadSourceResolver.Source known=resolver.resolve(task.sourceKey);
                if(known==null && task.sourceKey.startsWith("FILE:") && task.url.startsWith("content:"))
                    known=new DownloadSourceResolver.Source(task.sourceKey,task.title,task.url,"",task.artist==null?"":task.artist,"","","");
                if(known==null && task.sourceKey.startsWith("DIRECT:"))known=restoreStableSource(task);
                if(known==null){task.failure="source";state(task,DownloadTask.FAILED);return;}
                var source=known;
                ContextCompat.getMainExecutor(context).execute(()->{
                    try{start(host,source);}catch(RuntimeException failure){/* No job was queued. */}
                });
            }
        });
    }
    private void refreshFailed(DownloadTask task,Refresh ticket,String error){
        control.execute(()->{
            if(!refreshing.remove(task.id,ticket))return;
            ticket.valid.set(false);
            DownloadTask current=dao.byId(task.id);
            if(current!=null && DownloadTask.RESOLVING.equals(current.state)){
                current.attempts++;current.failure=error==null?"source":error;state(current,DownloadTask.FAILED);
            }
        });
    }
    public boolean canRetry(DownloadTask task) {
        return canRetryWithAddress(task) && (com.example.nghenhac.data.download.resolver.DownloadSourceRefresh.supported(task.sourceKey)
                || resolver.resolve(task.sourceKey)!=null || directAddresses.containsKey(task.sourceKey)
                || (task.sourceKey.startsWith("DIRECT:") && new File(context.getFilesDir(),"download-attribution/"+task.id+".json").isFile())
                || (task.sourceKey.startsWith("FILE:") && task.url.startsWith("content:")));
    }

    public boolean canRetryWithAddress(DownloadTask task) {
        return !task.pending() && !DownloadTask.COMPLETED.equals(task.state);
    }

    public void reconcileFiles() {
        control.execute(this::reconcile);
    }

    public void dismissFailure(String id, Consumer<Boolean> callback) {
        control.execute(() -> {
            DownloadTask row = dao.byId(id);
            boolean allowed = row != null && (DownloadTask.FAILED.equals(row.state)
                    || DownloadTask.CANCELLED.equals(row.state)) && !active.containsKey(id) && !refreshing.containsKey(id);
            if (allowed) {
                dao.delete(id);
                directAddresses.remove(row.sourceKey);
                if (id.matches("[0-9a-fA-F-]{36}")) new File(context.getFilesDir(), "download-attribution/" + id + ".json").delete();
            }
            ContextCompat.getMainExecutor(context).execute(() -> callback.accept(allowed));
        });
    }

    private void reconcile() {
        synchronized (publication) {
            for (DownloadTask task : dao.reconcilable()) {
                if (!files.published(task)) {
                    if (DownloadTask.COMPLETED.equals(task.state)) missing(task);
                } else if (!DownloadTask.COMPLETED.equals(task.state)) {
                    task.failure = null;
                    task.trackKey = "LOCAL:" + task.localUri;
                    state(task, DownloadTask.COMPLETED);
                } else {
                    repairIdentity(task);
                }
            }
        }
    }

    private void repairIdentity(DownloadTask task) {
        String key = "LOCAL:" + task.localUri;
        if (!key.equals(task.trackKey)) {
            task.trackKey = key;
            dao.update(task);
        }
    }

    private void missing(DownloadTask task) {
        // Retain identity for a permission restore/file repair; never remove library relations.
        task.attempts = 0;
        task.failure = "missing";
        state(task, DownloadTask.FAILED);
    }

    public void cancel(String id) {
        Cancellation token = active.get(id);
        if (token != null) token.stop();
        else control.execute(()->{Cancellation queued=active.get(id);if(queued!=null)queued.stop();});
        Refresh refresh=refreshing.remove(id);
        if(refresh!=null){
            refresh.valid.set(false);
            control.execute(()->{
                DownloadTask task=dao.byId(id);
                if(task!=null && DownloadTask.RESOLVING.equals(task.state)){
                    task.failure="cancelled";state(task,DownloadTask.CANCELLED);
                }
            });
        }
    }

    void submit(DownloadSourceResolver.Source source, Consumer<String> registered, Runnable done) {
        submit(source,registered,done,null);
    }
    void submit(DownloadSourceResolver.Source source, Consumer<String> registered, Runnable done,String nonce) {
        control.execute(() -> {
            try {
                if((source.key().startsWith("CCC:") || source.key().startsWith("YTDLP_YOUTUBE:") || source.key().startsWith("YTDLP_SOUNDCLOUD:")) && resolver.resolve(source.key())==null){done.run();return;}
                DownloadTask task = dao.bySource(source.key());
                boolean refreshed=false;
                if(nonce!=null){
                    Refresh ticket=task==null?null:refreshing.get(task.id);
                    if(ticket==null || !ticket.valid.get() || !nonce.equals(ticket.nonce)
                            || !DownloadTask.RESOLVING.equals(task.state)){done.run();return;}
                    refreshing.remove(task.id,ticket);ticket.valid.set(false);refreshed=true;
                }else if(task!=null && DownloadTask.RESOLVING.equals(task.state)){done.run();return;}
                if (task != null && (active.containsKey(task.id) || (DownloadTask.COMPLETED.equals(task.state)
                        && files.published(task)) || (!refreshed && !canRetryWithAddress(task) && !DownloadTask.COMPLETED.equals(task.state)))) {
                    done.run();
                    return;
                }
                if (task == null) {
                    task = new DownloadTask();
                    task.id = UUID.randomUUID().toString();
                    task.title = source.title();
                    task.sourceKey = source.key();
                    task.createdAt = System.currentTimeMillis();
                    queue(task, source);
                    dao.insert(task);
                } else {
                    if (!DownloadTask.COMPLETED.equals(task.state) && !files.delete(task.localUri)) {
                        done.run();
                        return;
                    }
                    if (DownloadTask.COMPLETED.equals(task.state)) task.attempts = 0;
                    queue(task, source);
                    dao.update(task);
                }
                DownloadTask queued = task;
                var token = new Cancellation();
                if (source.key().startsWith("DIRECT:")) directAddresses.put(source.key(), source.url());
                active.put(queued.id, token);
                registered.accept(queued.id);
                io.execute(() -> {
                    try { transfer(queued, source, token); }
                    finally {
                        if (DownloadTask.COMPLETED.equals(queued.state)) directAddresses.remove(queued.sourceKey);
                        active.remove(queued.id, token);
                        done.run();
                    }
                });
            } catch (RuntimeException failure) { done.run(); }
        });
    }

    private void queue(DownloadTask task, DownloadSourceResolver.Source source) {
        task.state = DownloadTask.QUEUED;
        task.bytes = 0;
        task.total = -1;
        task.completedAt = 0;
        task.durationMs = 0;
        task.attempts++;
        task.failure = null;
        task.localUri = null;
        task.trackKey = null;
        task.url = source.local() ? source.url() : "";
        task.title=source.title();
        if(!source.artist().isEmpty())task.artist=source.artist();
        String album=resolver.album(source.key());
        if(album!=null)task.album=album;
    }

    private void transfer(DownloadTask task, DownloadSourceResolver.Source source, Cancellation token) {
        File stage = new File(cache, task.id + ".part");
        File encoded = new File(cache, task.id + ".encoded.part");
        File output = stage;
        String failure = null;
        try {
            if (!cache.isDirectory() && !cache.mkdirs() && !cache.isDirectory())
                throw new AudioDownloadClient.Failure("storage");
            AudioDownloadClient.check(token::isCancelled);
            if(source.key().startsWith("DIRECT:"))saveStableSource(task,source);
            if(source.key().startsWith("YTDLP_YOUTUBE:") || source.key().startsWith("YTDLP_SOUNDCLOUD:"))saveDirectAttribution(task,source);
            if(source.key().startsWith("CCC:") || ((source.key().startsWith("YOUTUBE:") || source.key().startsWith("SOUNDCLOUD:"))
                    && resolver.resolve(source.key())!=null))
                saveAttribution(task,source);
            if (source.local()) {
                state(task, DownloadTask.VALIDATING_INPUT);
                copyLocal(source, stage, token);
            } else {
                if(context.getSystemService(android.net.ConnectivityManager.class).getActiveNetwork()==null)
                    throw new AudioDownloadClient.Failure("offline");
                state(task, DownloadTask.CONNECTING);
                transferCall.run(source, stage, token::isCancelled, (bytes, total) -> {
                    task.bytes = bytes;
                    task.total = total;
                    state(task, DownloadTask.DOWNLOADING);
                },resolver.headers(source.key()));
            }
            state(task, DownloadTask.VALIDATING_INPUT);
            if (!source.sha1().isEmpty()) verifyRecording(stage, source.sha1(), token);
            String artist = task.artist;
            try {
                files.validate(stage, task);
                if (task.artist == null) task.artist = artist;
            } catch (AudioDownloadClient.Failure failedInput) {
                if (!"format".equals(failedInput.code)) throw failedInput;
                task.artist = artist;
                encode(task, stage, encoded, token);
                output = encoded;
            }
            task.bytes=output.length();task.total=task.bytes;
            state(task, DownloadTask.VALIDATING_OUTPUT);
            if (output == encoded) files.validate(output, task);
            task.bytes = output.length();
            task.total = task.bytes;
            AudioDownloadClient.check(token::isCancelled);
            // TASK15A: the original MP3 stays byte-identical; keep its verified cover beside it before COMPLETED is
            // published, so a completed row always has its metadata (best effort: a missing cover never fails audio).
            String artwork=resolver.artwork(source.key());
            if(artwork!=null)DownloadArtwork.fetch(context,task.id,artwork,token::isCancelled);
            synchronized(publication){
                AudioDownloadClient.check(token::isCancelled);
                DownloadTask same=findIdentical(output,task.id,token);
                if(same!=null){
                    synchronized(token){
                        AudioDownloadClient.check(token::isCancelled);
                        task.localUri=same.localUri;task.trackKey=same.trackKey;
                        task.title=same.title;task.artist=same.artist;task.album=same.album;
                        token.committed=true;
                    }
                    complete(task);
                    if(com.example.nghenhac.BuildConfig.DEBUG)android.util.Log.i("Task09E","CONTENT_DEDUP reusedExistingFile=true newMediaStoreFile=false");
                }else{
                    task.localUri = files.reserve(task).toString();
                    task.trackKey = "LOCAL:" + task.localUri;
                    state(task, DownloadTask.SAVING);
                    Uri uri = Uri.parse(task.localUri);
                    files.write(output, uri, task, token::isCancelled);
                    synchronized (token) {
                        AudioDownloadClient.check(token::isCancelled);
                        files.publish(uri);
                        token.committed = true;
                    }
                    complete(task);
                }
            }
        } catch (IOException error) {
            failure = AudioDownloadClient.error(error);
            if(source.key().startsWith("CCC:") && com.example.nghenhac.BuildConfig.DEBUG)
                android.util.Log.i("Task09A","DOWNLOAD_ERROR code="+failure);
        } catch (RuntimeException error) {
            failure = "storage";
        } finally {
            if (stage.isFile()) stage.delete();
            if (encoded.isFile()) encoded.delete();
            if (failure != null && !token.committed) {
                DownloadArtwork.delete(context, task.id);
                if (DownloadTask.CONVERTING.equals(task.state)) { task.bytes = 0; task.total = -1; }
                if (files.delete(task.localUri)) task.localUri = null;
                task.trackKey = null;
                task.failure = token.isCancelled() ? "cancelled" : failure;
                state(task, "cancelled".equals(task.failure) ? DownloadTask.CANCELLED : DownloadTask.FAILED);
            }
        }
    }

    private DownloadTask findIdentical(File output,String id,Cancellation token)throws IOException{
        byte[] expected;
        try(var input=new java.io.FileInputStream(output)){expected=digest(input,token);}
        for(DownloadTask row:dao.completed()){
            if(row.id.equals(id) || row.bytes!=output.length() || !files.published(row))continue;
            try(var input=context.getContentResolver().openInputStream(Uri.parse(row.localUri))){
                if(input!=null && java.util.Arrays.equals(expected,digest(input,token)))return row;
            }catch(AudioDownloadClient.Failure cancelled){throw cancelled;}
            catch(IOException | RuntimeException unreadable){/* Unreadable files are not dedup candidates. */}
        }
        return null;
    }
    private static byte[] digest(java.io.InputStream input,Cancellation token)throws IOException{
        java.security.MessageDigest hash;
        try{hash=java.security.MessageDigest.getInstance("SHA-256");}
        catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
        byte[] block=new byte[65536];int n;
        while((n=input.read(block))!=-1){AudioDownloadClient.check(token::isCancelled);hash.update(block,0,n);}
        return hash.digest();
    }

    private void saveStableSource(DownloadTask task,DownloadSourceResolver.Source source)throws IOException{
        // Ordinary file validation rejects query strings, account credentials and platform URLs.
        DownloadSourceResolver.validate(source.url());
        var directory=new File(context.getFilesDir(),"download-attribution");
        if(!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory())throw new AudioDownloadClient.Failure("storage");
        try{
            var json=new org.json.JSONObject().put("canonicalFile",source.url()).put("sourceKey",source.key());
            try(var out=new java.io.FileOutputStream(new File(directory,task.id+".json"))){
                out.write(json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));out.getFD().sync();
            }
        }catch(org.json.JSONException invalid){throw new AudioDownloadClient.Failure("source");}
    }
    private DownloadSourceResolver.Source restoreStableSource(DownloadTask task){
        String memory=directAddresses.get(task.sourceKey);
        if(memory!=null){
            try{var cached=DownloadSourceResolver.userFile(memory);if(task.sourceKey.equals(cached.key()))return cached;}
            catch(IllegalArgumentException invalid){/* Revalidate the persisted stable input instead. */}
        }
        try(var input=new java.io.FileInputStream(new File(context.getFilesDir(),"download-attribution/"+task.id+".json"))){
            if(input.available()>16384)return null;
            var buffer=new java.io.ByteArrayOutputStream();byte[] block=new byte[1024];int n;
            while((n=input.read(block))!=-1){buffer.write(block,0,n);if(buffer.size()>16384)return null;}
            var json=new org.json.JSONObject(buffer.toString("UTF-8"));
            var source=DownloadSourceResolver.userFile(json.getString("canonicalFile"));
            return task.sourceKey.equals(source.key())?source:null;
        }catch(Exception missing){return null;}
    }

    private void saveDirectAttribution(DownloadTask task, DownloadSourceResolver.Source source)throws IOException{
        var directory=new File(context.getFilesDir(),"download-attribution");
        if(!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory())throw new IOException("storage");
        try{
            var json=new org.json.JSONObject().put("sourceKey",source.key()).put("canonicalPage",source.attribution())
                .put("title",source.title()).put("creator",source.artist()).put("license",source.rights())
                .put("method","yt-dlp first-party direct").put("mapping",false);
            try(var output=new java.io.FileOutputStream(new File(directory,task.id+".json"))){
                output.write(json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));output.getFD().sync();
            }
        }catch(org.json.JSONException invalid){throw new IOException("attribution");}
    }
    private void saveAttribution(DownloadTask task, DownloadSourceResolver.Source source) throws IOException {
        var directory=new File(context.getFilesDir(),"download-attribution");
        if(!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory())
            throw new AudioDownloadClient.Failure("storage");
        try {
            boolean youtube=source.key().startsWith("YOUTUBE:");
            boolean soundcloud=source.key().startsWith("SOUNDCLOUD:");
            var json=new org.json.JSONObject().put("sourceKey",source.key()).put("title",source.title())
                .put("creator",source.artist()).put("license",source.rights()).put("attribution",source.attribution())
                .put("licenseUrl",source.rights().startsWith("CC0")?"https://creativecommons.org/publicdomain/zero/1.0/":"https://creativecommons.org/licenses/by/4.0/");
            if(soundcloud){
                // Identity is the SoundCloud permalink; the audio is the independently licensed file, never SoundCloud CDN.
                json.put("canonicalPage",source.key().substring("SOUNDCLOUD:".length()))
                    .put("recordingSource",resolver.licenseSource(source.key())).put("recordingSha1",source.sha1())
                    .put("provider",resolver.provider(source.key()).isEmpty()?"LICENSED_ARCHIVE":resolver.provider(source.key()))
                    .put("method","verified mapping, independent HTTPS file");
            }
            if(youtube){
                var identity=com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest.fromSourceKey(source.key(),0);
                json.put("canonicalPage",identity.canonicalPage()).put("recordingSource",resolver.licenseSource(source.key()))
                    .put("recordingSha1",source.sha1());
            }
            try(var output=new java.io.FileOutputStream(new File(directory,task.id+".json"))){
                output.write(json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));output.getFD().sync();
            }
        }catch(org.json.JSONException failure){throw new IOException("attribution");}
    }

    private void encode(DownloadTask task, File source, File encoded, Cancellation token) throws IOException {
        try {
            while (!encodeSlot.tryAcquire(100, java.util.concurrent.TimeUnit.MILLISECONDS))
                AudioDownloadClient.check(token::isCancelled);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AudioDownloadClient.Failure("interrupted");
        }
        try {
            AudioDownloadClient.check(token::isCancelled);
            task.bytes = 0;
            task.total = -1;
            state(task, DownloadTask.CONVERTING);
            long[] last = {0};
            converter.convert(source, encoded, task, token::isCancelled, (position, duration) -> {
                long now = android.os.SystemClock.elapsedRealtime();
                if (now - last[0] >= 250) {
                    task.total = duration > 0 ? duration : -1;
                    task.bytes = Math.max(0, position);
                    if (encoded.length() > AudioDownloadClient.MAX_BYTES) throw new OutputTooLarge();
                    state(task, DownloadTask.CONVERTING);
                    last[0] = now;
                }
            });
            if (encoded.length() > AudioDownloadClient.MAX_BYTES) throw new AudioDownloadClient.Failure("size");
        } catch (OutputTooLarge tooLarge) {
            throw new AudioDownloadClient.Failure("size");
        } finally { encodeSlot.release(); }
    }

    private static final class OutputTooLarge extends RuntimeException {}

    private void copyLocal(DownloadSourceResolver.Source source, File stage, Cancellation token) throws IOException {
        Uri address = Uri.parse(source.url());
        if (!"content".equals(address.getScheme())) throw new AudioDownloadClient.Failure("source");
        try (var input = context.getContentResolver().openInputStream(address); var out = new java.io.FileOutputStream(stage)) {
            if (input == null) throw new AudioDownloadClient.Failure("source");
            byte[] block = new byte[65536];
            long total = 0;
            for (int count; (count = input.read(block)) >= 0;) {
                AudioDownloadClient.check(token::isCancelled);
                total += count;
                if (total > AudioDownloadClient.MAX_BYTES) throw new AudioDownloadClient.Failure("size");
                out.write(block, 0, count);
            }
        } catch (SecurityException | java.io.FileNotFoundException missing) {
            throw new AudioDownloadClient.Failure("source");
        }
    }

    private static void verifyRecording(File file, String sha1, Cancellation token) throws IOException {
        java.security.MessageDigest digest;
        try { digest = java.security.MessageDigest.getInstance("SHA-1"); }
        catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
        try (var input = new java.io.FileInputStream(file)) {
            byte[] buffer = new byte[65536];
            for (int count; (count = input.read(buffer)) >= 0;) {
                AudioDownloadClient.check(token::isCancelled);
                digest.update(buffer, 0, count);
            }
        }
        var hex = new StringBuilder(40);
        for (byte value : digest.digest()) {
            hex.append(Character.forDigit((value & 255) >>> 4, 16)).append(Character.forDigit(value & 15, 16));
        }
        if (!sha1.contentEquals(hex)) throw new AudioDownloadClient.Failure("recording");
    }

    private void complete(DownloadTask task) {
        task.completedAt = System.currentTimeMillis();
        state(task, DownloadTask.COMPLETED);
    }

    private void state(DownloadTask task, String state) {
        task.state = state;
        dao.update(task);
    }

    private void recover() {
        for (DownloadTask task : dao.interrupted()) {
            if (DownloadTask.SAVING.equals(task.state) && files.published(task)) complete(task);
            else {
                if (files.delete(task.localUri)) task.localUri = null;
                task.trackKey = null;
                task.failure = "interrupted";
                state(task, DownloadTask.FAILED);
            }
        }
        File[] parts = cache.listFiles((dir, name) -> name.matches(
                "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}(?:\\.encoded)?\\.part"));
        if (parts != null) for (File part : parts) part.delete();
        reconcile();
    }

    public MusicTrack asLocal(DownloadTask task) {
        if (!DownloadTask.COMPLETED.equals(task.state) || !files.published(task)) return null;
        MusicTrack track = LocalMusicProvider.track(Uri.parse(task.localUri), task.title, task.artist, task.album, task.durationMs);
        String artwork = DownloadArtwork.uri(context, task.id);
        var origin = com.example.nghenhac.playback.soundcloud.SoundCloudIdentity.fromDownloadSource(task.sourceKey);
        return artwork == null && origin == null ? track : new MusicTrack(track.key, track.title,
                track.artistOrChannel, track.album, artwork, track.durationMs, track.sourceUri,
                track.availability, origin);
    }

    /** Read-only lookup for building a mixed playback queue off the main thread. */
    public MusicTrack downloadedSoundCloud(com.example.nghenhac.domain.model.TrackKey key) {
        for (String source : com.example.nghenhac.playback.soundcloud.SoundCloudIdentity.downloadKeys(key)) {
            DownloadTask task = dao.bySource(source);
            MusicTrack track = task == null ? null : asLocal(task);
            if (track != null) return track;
        }
        return null;
    }

    public List<MusicTrack> localTracks() {
        var tracks = new ArrayList<MusicTrack>();
        var seen=new java.util.HashSet<String>();
        for (DownloadTask row : dao.completed()) {
            MusicTrack item = asLocal(row);
            if (item != null && seen.add(item.sourceUri)) tracks.add(item);
        }
        return tracks;
    }

    public void delete(DownloadTask task, Consumer<Boolean> callback) {
        control.execute(() -> {
            boolean done = false;
            try {
                synchronized(publication){
                DownloadTask current = dao.byId(task.id);
                if (current != null && DownloadTask.COMPLETED.equals(current.state)
                        && files.delete(current.localUri)) {
                    for(DownloadTask alias:dao.completed()){
                        if(java.util.Objects.equals(current.localUri,alias.localUri)){
                            dao.delete(alias.id);directAddresses.remove(alias.sourceKey);DownloadArtwork.delete(context,alias.id);
                        }
                    }
                    done = true;
                }
                }
            } finally {
                boolean result = done;
                ContextCompat.getMainExecutor(context).execute(() -> callback.accept(result));
            }
        });
    }
}

