// Lab-only bridge to Gradium v0.7.1. JNI is used only from the synchronous C callback.
#define _POSIX_C_SOURCE 200809L
#include <jni.h>
#include <pthread.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include "ptts.h"

#define LIMIT (24000 * 90)
#define JNI_METHOD(name) Java_io_github_initdv_lectura_BenchPhonon_##name

static void fail(JNIEnv *env, const char *message) {
    if ((*env)->ExceptionCheck(env)) return;
    jclass io = (*env)->FindClass(env, "java/io/IOException");
    if (io) (*env)->ThrowNew(env, io, message ? message : "Erreur du moteur Phonon");
}

static pthread_once_t workers = PTHREAD_ONCE_INIT;
static int pool_error;
static void configure_workers(void) { pool_error = setenv("RAYON_NUM_THREADS", "2", 1); }

JNIEXPORT jlong JNICALL JNI_METHOD(open)(JNIEnv *env, jclass type, jbyteArray path, jint threads) {
    (void)type;
    if (threads != 2 || pthread_once(&workers, configure_workers) != 0 || pool_error != 0) {
        fail(env, "Impossible de régler les fils Phonon."); return 0;
    }
    jbyte *dir = (*env)->GetByteArrayElements(env, path, NULL);
    if (!dir) return 0;
    // The shared Java plan expands the hours and numbers; do not normalize them twice.
    PttsHandle *h = ptts_new((const char *)dir, PTTS_UNIT_CPU, "none");
    (*env)->ReleaseByteArrayElements(env, path, dir, JNI_ABORT);
    if (!h) { fail(env, ptts_last_error(NULL)); return 0; }
    const char *lang = ptts_languages(h);
    bool french = false;
    for (; lang && *lang; lang += strlen(lang) + 1) if (strcmp(lang, "fr") == 0) french = true;
    if (!french || !ptts_set_voice(h, "default")) {
        ptts_free(h); fail(env, "Phonon : français ou voix par défaut introuvable."); return 0;
    }
    return (jlong)(intptr_t)h;
}

typedef struct {
    JNIEnv *env;
    jobject owner;
    jmethodID interrupted;
    size_t n, capacity;
    float *samples;
    bool failure;
} Output;

static bool collect(const float *pcm, size_t n, void *user) {
    Output *o = user;
    JNIEnv *env = o->env;
    if ((*env)->CallBooleanMethod(env, o->owner, o->interrupted) || (*env)->ExceptionCheck(env)) return false;
    if (n > LIMIT - o->n) { o->failure = true; return false; }
    if (o->n + n > o->capacity) {
        size_t capacity = 2 * (o->n + n);
        if (capacity > LIMIT) capacity = LIMIT;
        float *samples = realloc(o->samples, capacity * sizeof(float));
        if (!samples) { o->failure = true; return false; }
        o->samples = samples; o->capacity = capacity;
    }
    if (n) memcpy(o->samples + o->n, pcm, n * sizeof(float));
    o->n += n;
    return true;
}

JNIEXPORT jfloatArray JNICALL JNI_METHOD(speak)(JNIEnv *env, jclass type, jlong handle, jbyteArray input, jlong seed, jobject owner) {
    (void)type;
    PttsHandle *h = (PttsHandle *)(intptr_t)handle;
    if (!h) { fail(env, "Phonon : session fermée."); return NULL; }
    jclass thread = (*env)->GetObjectClass(env, owner);
    if (!thread) return NULL;
    Output o = {.env = env, .owner = owner, .interrupted = (*env)->GetMethodID(env, thread, "isInterrupted", "()Z")};
    if (!o.interrupted) return NULL;
    jbyte *text = (*env)->GetByteArrayElements(env, input, NULL);
    if (!text) return NULL;
    ptts_set_seed(h, (uint64_t)seed);
    PttsResult r = {0};
    bool ok = ptts_speak(h, (const char *)text, collect, &o, &r);
    (*env)->ReleaseByteArrayElements(env, input, text, JNI_ABORT);
    jfloatArray result = NULL;
    if (!ok || o.failure) fail(env, o.failure ? "PCM Phonon trop volumineux." : ptts_last_error(h));
    else if (!(*env)->ExceptionCheck(env)) {
        result = (*env)->NewFloatArray(env, (jsize)o.n);
        if (result && o.n) (*env)->SetFloatArrayRegion(env, result, 0, (jsize)o.n, o.samples);
    }
    free(o.samples);
    return result;
}

JNIEXPORT void JNICALL JNI_METHOD(free)(JNIEnv *env, jclass type, jlong handle) {
    (void)env; (void)type;
    ptts_free((PttsHandle *)(intptr_t)handle);
}
