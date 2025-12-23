package com.ending0421.kmpnativebridge

import android.util.Log

actual class NativeBridge {
    init {
        Log.d(TAG, "Loading native library: native_lib")
        System.loadLibrary("native_lib")
        Log.d(TAG, "Native library loaded successfully")
    }

    external fun getNativeTime(): String

    actual fun getSystemTime(): String {
        Log.d(TAG, "[Android Bridge] Calling JNI getNativeTime()")
        val result = getNativeTime()
        Log.d(TAG, "[Android Bridge] Received time: $result")
        return result
    }

    companion object {
        private const val TAG = "NativeBridge"
    }
}