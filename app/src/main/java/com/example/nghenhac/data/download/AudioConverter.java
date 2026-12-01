package com.example.nghenhac.data.download;

import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.os.SystemClock;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.function.BooleanSupplier;

final class AudioConverter {
    interface Progress { void update(long positionUs, long durationUs); }
    private static final int MAX_PACKET = 1024 * 1024;
    private static final long CODEC_WAIT_US = 10_000;
    private static final long CODEC_STALL_MS = 15_000;

    static boolean supportsName(String name) {
        return name != null && name.toLowerCase(java.util.Locale.ROOT).matches(".*[.](wav|wave|m4a|aac|flac|ogg|oga|opus|mp4)$");
    }

    void convert(File input, File output, DownloadTask task, BooleanSupplier cancelled, Progress progress) throws IOException {
        var source = new MediaExtractor();
        try {
            AudioDownloadClient.check(cancelled);
            if (input.length() == 0) throw new AudioDownloadClient.Failure("format");
            try { source.setDataSource(input.getAbsolutePath()); }
            catch (IOException unreadable) { throw new AudioDownloadClient.Failure("format"); }
            int index = firstAudio(source);
            MediaFormat format = source.getTrackFormat(index);
            String mime = format.getString(MediaFormat.KEY_MIME);
            long duration = format.containsKey(MediaFormat.KEY_DURATION) ? format.getLong(MediaFormat.KEY_DURATION) : -1;
            source.selectTrack(index);
            byte[] artwork=tags(input, task);
            try (var file = new FileOutputStream(output); var sink = new PcmSink(file)) {
                writeTags(file, task, artwork);
                if ("audio/raw".equals(mime)) raw(source, format, sink, cancelled, progress, duration);
                else decode(source, format, mime, sink, cancelled, progress, duration);
                AudioDownloadClient.check(cancelled);
                sink.finish();
                file.getFD().sync();
            }
        } catch (IllegalArgumentException | IllegalStateException failure) {
            throw new AudioDownloadClient.Failure("decode");
        } finally { source.release(); }
    }

    private static int firstAudio(MediaExtractor source) throws IOException {
        for (int i = 0; i < source.getTrackCount(); i++) {
            String mime = source.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith("audio/")) return i;
        }
        throw new AudioDownloadClient.Failure("format");
    }

    private void raw(MediaExtractor source, MediaFormat format, PcmSink sink, BooleanSupplier cancel,
                     Progress progress, long duration) throws IOException {
        sink.format(format);
        var block = ByteBuffer.allocateDirect(MAX_PACKET);
        for (;;) {
            AudioDownloadClient.check(cancel);
            block.clear();
            int size = source.readSampleData(block, 0);
            if (size < 0) return;
            if (size > block.capacity()) throw new AudioDownloadClient.Failure("pcm");
            block.position(0).limit(size);
            sink.write(block, cancel);
            progress.update(source.getSampleTime(), duration);
            source.advance();
        }
    }

    private void decode(MediaExtractor source, MediaFormat format, String mime, PcmSink sink, BooleanSupplier cancel,
                        Progress progress, long duration) throws IOException {
        MediaCodec codec;
        try { codec = MediaCodec.createDecoderByType(mime); }
        catch (IOException unavailable) { throw new AudioDownloadClient.Failure("decode"); }
        boolean started = false;
        try {
            codec.configure(format, null, null, 0);
            codec.start();
            started = true;
            boolean inputEnded = false, outputEnded = false;
            var info = new MediaCodec.BufferInfo();
            long lastOutput = SystemClock.elapsedRealtime();
            while (!outputEnded) {
                AudioDownloadClient.check(cancel);
                if (!inputEnded) {
                    int next = codec.dequeueInputBuffer(CODEC_WAIT_US);
                    if (next >= 0) {
                        var input = codec.getInputBuffer(next);
                        if (input == null) throw new AudioDownloadClient.Failure("decode");
                        input.clear();
                        int length = source.readSampleData(input, 0);
                        if (length < 0) {
                            codec.queueInputBuffer(next, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inputEnded = true;
                        } else {
                            if (length > input.capacity()) throw new AudioDownloadClient.Failure("decode");
                            if ((source.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_ENCRYPTED) != 0)
                                throw new AudioDownloadClient.Failure("decode");
                            codec.queueInputBuffer(next, 0, length, source.getSampleTime(), 0);
                            source.advance();
                        }
                    }
                }
                int next = codec.dequeueOutputBuffer(info, CODEC_WAIT_US);
                if (next == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) sink.format(codec.getOutputFormat());
                else if (next >= 0) {
                    try {
                        var pcm = codec.getOutputBuffer(next);
                        if (pcm != null && info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            if (sink.encoder == null) sink.format(codec.getOutputFormat(next));
                            pcm.position(info.offset).limit(info.offset + info.size);
                            sink.write(pcm, cancel);
                            progress.update(info.presentationTimeUs, duration);
                            lastOutput = SystemClock.elapsedRealtime();
                        }
                        outputEnded = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                    } finally { codec.releaseOutputBuffer(next, false); }
                }
                if (SystemClock.elapsedRealtime() - lastOutput > CODEC_STALL_MS) throw new AudioDownloadClient.Failure("decode");
            }
        } finally {
            try { if (started) codec.stop(); }
            catch (IllegalStateException ignored) {}
            finally { codec.release(); }
        }
    }

    private static final class PcmSink implements AutoCloseable {
        private final OutputStream out;
        private Mp3Encoder encoder;
        private int channels, rate, encoding, width;
        private long samples;

        PcmSink(OutputStream out) { this.out = out; }

        void format(MediaFormat format) throws IOException {
            int hz = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
            int count = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            int nextEncoding = format.containsKey(MediaFormat.KEY_PCM_ENCODING)
                    ? format.getInteger(MediaFormat.KEY_PCM_ENCODING) : AudioFormat.ENCODING_PCM_16BIT;
            int nextWidth = switch (nextEncoding) {
                case AudioFormat.ENCODING_PCM_8BIT -> 1;
                case AudioFormat.ENCODING_PCM_16BIT -> 2;
                case AudioFormat.ENCODING_PCM_FLOAT, AudioFormat.ENCODING_PCM_32BIT -> 4;
                case AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3;
                default -> 0;
            };
            if (nextWidth == 0) throw new AudioDownloadClient.Failure("pcm");
            if (encoder != null) {
                if (hz != rate || count != channels || nextEncoding != encoding)
                    throw new AudioDownloadClient.Failure("pcm");
                return;
            }
            rate = hz;
            channels = count;
            encoding = nextEncoding;
            width = nextWidth;
            encoder = new Mp3Encoder(rate, channels);
        }

        void write(ByteBuffer pcm, BooleanSupplier cancelled) throws IOException {
            if (pcm.remaining() % (channels * width) != 0) throw new AudioDownloadClient.Failure("pcm");
            pcm.order(ByteOrder.LITTLE_ENDIAN);
            var block = encoder.samples();
            while (pcm.hasRemaining()) {
                AudioDownloadClient.check(cancelled);
                int size = Math.min(block.length, pcm.remaining() / width);
                for (int i = 0; i < size; i++) {
                    block[i] = switch (encoding) {
                        case AudioFormat.ENCODING_PCM_8BIT -> (short) (((pcm.get() & 255) - 128) << 8);
                        case AudioFormat.ENCODING_PCM_16BIT -> pcm.getShort();
                        case AudioFormat.ENCODING_PCM_FLOAT -> (short) Math.max(-32768, Math.min(32767, Math.round(pcm.getFloat() * 32768f)));
                        case AudioFormat.ENCODING_PCM_32BIT -> (short) (pcm.getInt() >> 16);
                        default -> { pcm.get(); yield pcm.getShort(); }
                    };
                }
                encoder.write(size, out);
                samples += size;
            }
        }

        void finish() throws IOException {
            if (encoder == null || samples == 0) throw new AudioDownloadClient.Failure("format");
            encoder.finish(out);
        }

        @Override public void close() { if (encoder != null) encoder.close(); }
    }

    private static byte[] tags(File input, DownloadTask task) throws IOException {
        byte[] artwork=null;
        var tags = new MediaMetadataRetriever();
        try {
            tags.setDataSource(input.getAbsolutePath());
            String title = tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            if (title != null && !title.trim().isEmpty()) task.title = title.trim();
            String artist = tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            if (artist != null && !artist.trim().isEmpty()) task.artist = artist.trim();
            String album=tags.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);
            if(album!=null && !album.trim().isEmpty())task.album=album.trim();
            byte[] embedded=tags.getEmbeddedPicture();
            if(embedded!=null && embedded.length<=2*1024*1024 && artworkMime(embedded)!=null)artwork=embedded;
        } catch (RuntimeException ignored) {
            // A valid audio stream may have no readable tags.
        } finally {
            try { tags.release(); }
            catch (RuntimeException ignored) {}
        }
        return artwork;
    }

    private static String artworkMime(byte[] bytes){
        if(bytes.length>=3 && (bytes[0]&255)==255 && (bytes[1]&255)==216 && (bytes[2]&255)==255)return "image/jpeg";
        if(bytes.length>=8 && bytes[0]==(byte)137 && bytes[1]=='P' && bytes[2]=='N' && bytes[3]=='G')return "image/png";
        return null;
    }
    private static void writeTags(OutputStream output, DownloadTask task,byte[] artwork) throws IOException {
        var body = new ByteArrayOutputStream();
        var frames = new DataOutputStream(body);
        tag(frames, "TIT2", task.title);
        tag(frames, "TPE1", task.artist);
        tag(frames, "TALB", task.album);
        if(artwork!=null){
            byte[] mime=artworkMime(artwork).getBytes(StandardCharsets.US_ASCII);
            frames.writeBytes("APIC");frames.writeInt(artwork.length+mime.length+4);frames.writeShort(0);
            frames.writeByte(0);frames.write(mime);frames.writeByte(0);frames.writeByte(3);frames.writeByte(0);frames.write(artwork);
        }
        if (body.size() == 0) return;
        output.write(new byte[]{'I','D','3',3,0,0});
        for (int shift = 21; shift >= 0; shift -= 7) output.write((body.size() >> shift) & 127);
        body.writeTo(output);
    }

    private static void tag(DataOutputStream out, String id, String value) throws IOException {
        if (value == null || value.trim().isEmpty()) return;
        String clean = value.replaceAll("\\p{Cntrl}", " ").trim();
        byte[] text = clean.substring(0, Math.min(clean.length(), 180)).getBytes(StandardCharsets.UTF_16);
        out.write(id.getBytes(StandardCharsets.US_ASCII));
        out.writeInt(text.length + 1);
        out.writeShort(0);
        out.writeByte(1);
        out.write(text);
    }
}

