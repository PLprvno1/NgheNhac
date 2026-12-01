#include <jni.h>
#include <stdint.h>
#include <lame.h>

#define FRAMES 4096
#define OUTPUT_BYTES (FRAMES * 2 + 7200)
#define JNI_METHOD(name) Java_com_example_nghenhac_data_download_Mp3Encoder_##name

JNIEXPORT jlong JNICALL JNI_METHOD(open)(JNIEnv *env, jclass klass, jint rate, jint channels, jint bitrate) {
    (void) env;
    (void) klass;
    if ((channels != 1 && channels != 2) || rate < 8000 || rate > 192000 || bitrate != 192) return 0;
    lame_t encoder = lame_init();
    if (!encoder) return 0;
    int output_rate = rate == 32000 || rate == 44100 || rate == 48000 ? rate : 44100;
    if (lame_set_in_samplerate(encoder, rate) != 0 ||
        lame_set_num_channels(encoder, channels) != 0 ||
        lame_set_out_samplerate(encoder, output_rate) != 0 ||
        lame_set_brate(encoder, bitrate) != 0 ||
        lame_set_VBR(encoder, vbr_off) != 0 ||
        lame_set_quality(encoder, 3) != 0 ||
        lame_set_bWriteVbrTag(encoder, 0) != 0) {
        lame_close(encoder);
        return 0;
    }
    lame_set_write_id3tag_automatic(encoder, 0);
    if (lame_init_params(encoder) < 0) {
        lame_close(encoder);
        return 0;
    }
    return (jlong) (intptr_t) encoder;
}

JNIEXPORT jint JNICALL JNI_METHOD(encode)(JNIEnv *env, jclass klass, jlong id, jshortArray input,
                                         jint frames, jbyteArray output) {
    (void) klass;
    lame_t encoder = (lame_t) (intptr_t) id;
    if (!encoder || !input || !output || frames < 1 || frames > FRAMES) return -1;
    int channels = lame_get_num_channels(encoder);
    if ((*env)->GetArrayLength(env, input) < frames * channels ||
        (*env)->GetArrayLength(env, output) < OUTPUT_BYTES) return -1;
    short pcm[FRAMES * 2];
    unsigned char mp3[OUTPUT_BYTES];
    (*env)->GetShortArrayRegion(env, input, 0, frames * channels, pcm);
    if ((*env)->ExceptionCheck(env)) return -1;
    int bytes = channels == 1 ? lame_encode_buffer(encoder, pcm, pcm, frames, mp3, OUTPUT_BYTES)
                             : lame_encode_buffer_interleaved(encoder, pcm, frames, mp3, OUTPUT_BYTES);
    if (bytes > 0) (*env)->SetByteArrayRegion(env, output, 0, bytes, (jbyte *) mp3);
    return bytes;
}

JNIEXPORT jint JNICALL JNI_METHOD(flush)(JNIEnv *env, jclass klass, jlong id, jbyteArray output) {
    (void) klass;
    lame_t encoder = (lame_t) (intptr_t) id;
    if (!encoder || !output || (*env)->GetArrayLength(env, output) < OUTPUT_BYTES) return -1;
    unsigned char mp3[OUTPUT_BYTES];
    int bytes = lame_encode_flush(encoder, mp3, OUTPUT_BYTES);
    if (bytes > 0) (*env)->SetByteArrayRegion(env, output, 0, bytes, (jbyte *) mp3);
    return bytes;
}

JNIEXPORT void JNICALL JNI_METHOD(release)(JNIEnv *env, jclass klass, jlong id) {
    (void) env;
    (void) klass;
    if (id) lame_close((lame_t) (intptr_t) id);
}

