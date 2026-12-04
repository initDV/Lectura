// CI-only JNI. Never hold/access JNIEnv from the Rust worker threads.
#include <jni.h>
#include <stddef.h>
#include <stdint.h>

#define METHOD(name) Java_io_github_initdv_lectura_EstelleRust_##name

typedef struct Engine Engine;
typedef struct { float *data; size_t count; } Pcm;
extern Engine *bench_estelle_open(const char *, size_t, char *, size_t);
extern int bench_estelle_speak(Engine *, const char *, uint64_t, Pcm *, char *, size_t);
extern void bench_estelle_release_pcm(float *, size_t);
extern void bench_estelle_close(Engine *);

static void problem(JNIEnv *env, const char *detail) {
    if ((*env)->ExceptionCheck(env)) return;
    jclass io = (*env)->FindClass(env, "java/io/IOException");
    if (io) (*env)->ThrowNew(env, io, detail && *detail ? detail : "Pocket TTS Rust: native failure");
}

JNIEXPORT jlong JNICALL METHOD(open)(JNIEnv *env, jclass type, jbyteArray directory, jint threads) {
    (void)type;
    char error[1024] = {0};
    jbyte *path = (*env)->GetByteArrayElements(env, directory, NULL);
    if (!path) return 0;
    Engine *engine = bench_estelle_open((const char *)path, (size_t)threads, error, sizeof(error));
    (*env)->ReleaseByteArrayElements(env, directory, path, JNI_ABORT);
    if (!engine) problem(env, error);
    return (jlong)(intptr_t)engine;
}

JNIEXPORT jfloatArray JNICALL METHOD(speak)(JNIEnv *env, jclass type, jlong handle, jbyteArray phrase, jlong seed) {
    (void)type;
    char error[1024] = {0};
    Pcm out = {0};
    jbyte *text = (*env)->GetByteArrayElements(env, phrase, NULL);
    if (!text) return NULL;
    int ok = bench_estelle_speak((Engine *)(intptr_t)handle, (const char *)text, (uint64_t)seed, &out, error, sizeof(error));
    (*env)->ReleaseByteArrayElements(env, phrase, text, JNI_ABORT);
    jfloatArray result = NULL;
    if (!ok || out.count == 0 || out.count > 24000u * 90u) problem(env, error);
    else {
        result = (*env)->NewFloatArray(env, (jsize)out.count);
        if (result) (*env)->SetFloatArrayRegion(env, result, 0, (jsize)out.count, out.data);
    }
    bench_estelle_release_pcm(out.data, out.count);
    return result;
}

JNIEXPORT void JNICALL METHOD(dispose)(JNIEnv *env, jclass type, jlong handle) {
    (void)env; (void)type;
    bench_estelle_close((Engine *)(intptr_t)handle);
}
