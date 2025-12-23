package com.ending0421.kmpnativebridge

import com.ending0421.kmpnativebridge.native.*
import kotlinx.cinterop.*

actual class NativeBridge {
    @OptIn(ExperimentalForeignApi::class)
    actual fun getSystemTime(): String {
        println("[iOS Native Bridge] Calling C++ get_native_date_time()")
        val result = get_native_date_time()?.toKString() ?: ""
        println("[iOS Native Bridge] Received time: $result")
        return result
    }
}