package com.example.nghenhac.data.download;

import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.OsConstants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.function.BooleanSupplier;

import javax.net.ssl.HttpsURLConnection;

final class AudioDownloadClient {
    static final long MAX_BYTES = 200L * 1024 * 1024;

    static class Failure extends IOException {
        final String code;
        Failure(String code) { this.code = code; }
    }

    interface Progress { void update(long bytes, long total); }

    private AudioDownloadClient() {}

    // Ports the byte-progress and cancellation checkpoints in app.py's progress hook.
    static void download(String address, File stage, BooleanSupplier cancelled, Progress progress) throws IOException {
        download(address, stage, cancelled, progress, false, false, false, java.util.Collections.emptyMap());
    }

    static void download(DownloadSourceResolver.Source source, File stage, BooleanSupplier cancelled, Progress progress) throws IOException {
        download(source,stage,cancelled,progress,java.util.Collections.emptyMap());
    }
    static void download(DownloadSourceResolver.Source source,File stage,BooleanSupplier cancelled,Progress progress,
                         java.util.Map<String,String> headers)throws IOException{
        download(source.url(), stage, cancelled, progress, source.key().startsWith("CCC:"),source.key().startsWith("YTDLP_YOUTUBE:"),source.key().startsWith("YTDLP_SOUNDCLOUD:"),headers);
    }

    @android.annotation.SuppressLint("UsableSpace") // Existing passive cache-volume check; never evict other files.
    private static void download(String address, File stage, BooleanSupplier cancelled, Progress progress, boolean ccc, boolean youtube, boolean soundcloud, java.util.Map<String,String> headers) throws IOException {
        URI next;
        try { next = soundcloud?com.example.nghenhac.data.download.resolver.SoundCloudDirectDescriptor.validateMedia(address):youtube?com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor.validateMedia(address):DownloadSourceResolver.validate(address); }
        catch (IllegalArgumentException error) { throw new Failure("source"); }
        for (int redirects = 0; redirects <= 4; redirects++) {
            check(cancelled);
            if (ccc) {
                try { com.example.nghenhac.data.download.resolver.ResolvedAudioSource.validateRedirect(next.toString(), URI.create(address).getRawPath()); }
                catch (IllegalArgumentException rejected) { throw new Failure("source"); }
            }
            if(youtube){
                try{com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor.redirect(next.toString(),address);}
                catch(IllegalArgumentException invalid){throw new Failure("source");}
            }
            if(soundcloud){
                try{com.example.nghenhac.data.download.resolver.SoundCloudDirectDescriptor.redirect(next.toString(),address);}
                catch(IllegalArgumentException invalid){throw new Failure("source");}
            }
            DownloadNetworkPolicy.publicEndpoint(next);
            var connection = (HttpsURLConnection) next.toURL().openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(15_000);
            connection.setRequestProperty("Accept-Encoding", "identity");
            connection.setRequestProperty("User-Agent", "NgheNhac/1.0 (Android education project)");
            if(youtube || soundcloud){
                for(var header:headers.entrySet()){
                    if(!"User-Agent".equals(header.getKey()) || header.getValue().matches("(?s).*\\p{Cntrl}.*"))
                        throw new Failure("source");
                    connection.setRequestProperty(header.getKey(),header.getValue());
                }
            }
            try {
                int status = connection.getResponseCode();
                if(soundcloud && com.example.nghenhac.BuildConfig.DEBUG)
                    android.util.Log.i("Task09D","MEDIA_HTTP status="+status+" firstParty=true");
                if(youtube && com.example.nghenhac.BuildConfig.DEBUG)
                    android.util.Log.i("Task09C","MEDIA_HTTP status="+status+" firstParty=true");
                if(ccc && com.example.nghenhac.BuildConfig.DEBUG)
                    android.util.Log.i("Task09A","HTTP endpointHost="+next.getHost()+" status="+status);
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    String location = connection.getHeaderField("Location");
                    if (location == null) throw new Failure("source");
                    try { next = soundcloud?com.example.nghenhac.data.download.resolver.SoundCloudDirectDescriptor.redirect(next.resolve(location).toString(),address):youtube?com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor.redirect(next.resolve(location).toString(),address):DownloadSourceResolver.validate(next.resolve(location).toString()); }
                    catch (IllegalArgumentException error) { throw new Failure("source"); }
                    continue;
                }
                if (status != 200) throw new Failure(status == 401 || status == 403 ? "source" : "http");
                String mime = connection.getContentType();
                if (mime != null) {
                    mime = mime.toLowerCase(Locale.ROOT);
                    if (mime.startsWith("text/") || mime.contains("html") || mime.contains("json"))
                        throw new Failure("format");
                }
                long total;
                try { total = Long.parseLong(connection.getHeaderField("Content-Length")); }
                catch (NumberFormatException unknown) { total = -1; }
                if (total == 0 || total > MAX_BYTES) throw new Failure(total == 0 ? "format" : "size");
                if (total > 0 && stage.getParentFile().getUsableSpace() < total) throw new Failure("storage");
                progress.update(0, total);
                long done = 0, last = 0;
                try (var input = connection.getInputStream(); var output = new FileOutputStream(stage)) {
                    byte[] buffer = new byte[64 * 1024];
                    for (int read; (read = input.read(buffer)) != -1;) {
                        check(cancelled);
                        done += read;
                        if (done > MAX_BYTES) throw new Failure("size");
                        output.write(buffer, 0, read);
                        long now = SystemClock.elapsedRealtime();
                        if (now - last >= 200) { progress.update(done, total); last = now; }
                    }
                    output.getFD().sync();
                }
                if (done == 0 || (total > 0 && done != total)) throw new Failure("incomplete");
                check(cancelled);
                progress.update(done, total);
                return;
            } finally { connection.disconnect(); }
        }
        throw new Failure("source");
    }

    static void check(BooleanSupplier cancelled) throws Failure {
        if (cancelled.getAsBoolean()) throw new Failure("cancelled");
    }

    static String error(IOException failure) {
        if (failure instanceof Failure known) return known.code;
        int depth=0;
        for(Throwable cause=failure;cause!=null && depth++<12;cause=cause.getCause()){
            if(cause instanceof ErrnoException errno && errno.errno==OsConstants.ENOSPC)return "storage";
            if(cause instanceof java.net.SocketTimeoutException)return "timeout";
            if(cause==cause.getCause())break;
        }
        return "network";
    }
}

