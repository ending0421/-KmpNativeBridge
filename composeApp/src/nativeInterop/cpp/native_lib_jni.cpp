#include <jni.h>
#include <string>
#include <android/log.h>
#include "native_lib.h"

#define LOG_TAG "NativeBridge"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_ending0421_kmpnativebridge_NativeBridge_getNativeTime(JNIEnv* env, jobject /* this */) {
    LOGD("[Android JNI] getNativeTime() called");

    const char* datetime = get_native_date_time();
    jstring result = env->NewStringUTF(datetime);

    LOGD("[Android JNI] Returning time: %s", datetime);

    delete[] datetime;  // 释放C++分配的内存
    return result;
}

}
