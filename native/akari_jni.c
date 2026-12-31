#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include "akari.h"

/* Returned when the line could not be handled; Kotlin then parses it itself. */
#define AKARI_FAILED ((jlong) -1)

JNIEXPORT jlong JNICALL
Java_net_akiwave_akarifetch_core_stream_BloodLineParser_nativeParse(
        JNIEnv *env, jclass clazz, jbyteArray line, jint length) {
    (void) clazz;
    if (length < 0 || length > (*env)->GetArrayLength(env, line)) return AKARI_FAILED;

    uint8_t stack[1024];
    uint8_t *buffer = length <= (jint) sizeof(stack) ? stack : malloc((size_t) length);
    if (buffer == NULL) return AKARI_FAILED;

    (*env)->GetByteArrayRegion(env, line, 0, length, (jbyte *) buffer);
    uint64_t result = akari_parse_line(buffer, (size_t) length);
    int trapped = blood_last_trap_code();
    if (buffer != stack) free(buffer);
    return trapped ? AKARI_FAILED : (jlong) result;
}
