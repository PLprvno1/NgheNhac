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
        if (youtube) { downloadChunked(next, address, stage, cancelled, progress, headers); return; }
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

    /** Same request size yt-dlp uses for YouTube https formats (`http_chunk_size`, 10 MiB). */
    static final long YOUTUBE_CHUNK = 10L << 20;
    static final int CHUNK_RETRIES = 2;

    /**
     * googlevideo throttles one un-ranged GET of an adaptive audio format to ~10–12 KiB/s, while ranged requests are
     * served at line speed (measured in the post-TASK-15 download speed fix). Fetch sequential `Range` chunks into
     * the same stage file, resuming a failed chunk from the last written byte (bounded retries).
     */
    @android.annotation.SuppressLint("UsableSpace") // Same passive cache-volume check as the single-request path.
    private static void downloadChunked(URI first, String address, File stage, BooleanSupplier cancelled,
                                        Progress progress, java.util.Map<String,String> headers) throws IOException {
        long total = -1, done = 0, last = 0;
        int retries = 0;
        try (var output = new FileOutputStream(stage)) {
            while (total < 0 || done < total) {
                check(cancelled);
                long end = done + YOUTUBE_CHUNK - 1;
                if (total > 0) end = Math.min(end, total - 1);
                HttpsURLConnection connection = openYouTube(first, address, headers, "bytes=" + done + "-" + end, cancelled);
                try {
                    int status = connection.getResponseCode();
                    boolean whole = status == 200 && done == 0; // Server ignored Range: plain single response.
                    if (status != 206 && !whole) throw new Failure(status == 401 || status == 403 ? "source" : "http");
                    if (done == 0) rejectNonAudio(connection.getContentType());
                    long expected;
                    if (whole) {
                        total = header(connection, "Content-Length");
                        expected = total;
                    } else {
                        long[] range = contentRange(connection.getHeaderField("Content-Range"));
                        if (range == null || range[0] != done || (total > 0 && range[2] != total)) throw new Failure("incomplete");
                        total = range[2];
                        expected = range[1] - range[0] + 1;
                    }
                    if (done == 0) {
                        if (total == 0 || total > MAX_BYTES) throw new Failure(total == 0 ? "format" : "size");
                        if (total > 0 && stage.getParentFile().getUsableSpace() < total) throw new Failure("storage");
                        progress.update(0, total);
                    }
                    long received = 0;
                    try (var input = connection.getInputStream()) {
                        byte[] buffer = new byte[64 * 1024];
                        for (int read; (read = input.read(buffer)) != -1;) {
                            check(cancelled);
                            done += read;
                            received += read;
                            if (done > MAX_BYTES || (expected > 0 && received > expected)) throw new Failure("size");
                            output.write(buffer, 0, read);
                            long now = SystemClock.elapsedRealtime();
                            if (now - last >= 200) { progress.update(done, total); last = now; }
                        }
                    } catch (Failure known) {
                        throw known;
                    } catch (IOException interrupted) {
                        if (++retries > CHUNK_RETRIES) throw interrupted;
                        continue; // Resume from `done`; bytes already written stay valid.
                    }
                    if (whole) break;
                    if (received != expected) {
                        if (++retries > CHUNK_RETRIES) throw new Failure("incomplete");
                    }
                } finally { connection.disconnect(); }
            }
            output.getFD().sync();
        }
        if (done == 0 || (total > 0 && done != total)) throw new Failure("incomplete");
        check(cancelled);
        progress.update(done, total);
    }

    private static HttpsURLConnection openYouTube(URI first, String address, java.util.Map<String,String> headers,
                                                  String range, BooleanSupplier cancelled) throws IOException {
        URI next = first;
        for (int redirects = 0; redirects <= 4; redirects++) {
            check(cancelled);
            try { com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor.redirect(next.toString(), address); }
            catch (IllegalArgumentException invalid) { throw new Failure("source"); }
            DownloadNetworkPolicy.publicEndpoint(next);
            var connection = (HttpsURLConnection) next.toURL().openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(15_000);
            connection.setRequestProperty("Accept-Encoding", "identity");
            connection.setRequestProperty("User-Agent", "NgheNhac/1.0 (Android education project)");
            for (var header : headers.entrySet()) {
                if (!"User-Agent".equals(header.getKey()) || header.getValue().matches("(?s).*\\p{Cntrl}.*")) {
                    connection.disconnect();
                    throw new Failure("source");
                }
                connection.setRequestProperty(header.getKey(), header.getValue());
            }
            connection.setRequestProperty("Range", range);
            int status = connection.getResponseCode();
            if (com.example.nghenhac.BuildConfig.DEBUG) android.util.Log.i("Task09C", "MEDIA_HTTP status=" + status + " ranged=true");
            if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                String location = connection.getHeaderField("Location");
                connection.disconnect();
                if (location == null) throw new Failure("source");
                try { next = com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor.redirect(next.resolve(location).toString(), address); }
                catch (IllegalArgumentException invalid) { throw new Failure("source"); }
                continue;
            }
            return connection;
        }
        throw new Failure("source");
    }

    private static void rejectNonAudio(String mime) throws Failure {
        if (mime == null) return;
        mime = mime.toLowerCase(Locale.ROOT);
        if (mime.startsWith("text/") || mime.contains("html") || mime.contains("json")) throw new Failure("format");
    }

    private static long header(HttpsURLConnection connection, String name) {
        try { return Long.parseLong(connection.getHeaderField(name)); }
        catch (NumberFormatException unknown) { return -1; }
    }

    /** "bytes START-END/TOTAL" → {start, end, total}; null when malformed or total unknown ("*"). */
    static long[] contentRange(String value) {
        if (value == null) return null;
        var match = java.util.regex.Pattern.compile("bytes (\\d{1,15})-(\\d{1,15})/(\\d{1,15})").matcher(value.trim());
        if (!match.matches()) return null;
        long start = Long.parseLong(match.group(1)), end = Long.parseLong(match.group(2)), total = Long.parseLong(match.group(3));
        return start <= end && end < total ? new long[]{start, end, total} : null;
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

