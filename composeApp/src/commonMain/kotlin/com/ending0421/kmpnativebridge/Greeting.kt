package com.ending0421.kmpnativebridge

class Greeting {
    private val platform = getPlatform()

    fun greet(): String {
        // 创建 NativeBridge 实例并调用 Native 方法
        val bridge = NativeBridge()
        val nativeTime = bridge.getSystemTime()

        // 输出日志用于验证
        println("=== Native Bridge Test ===")
        println("Platform: ${platform.name}")
        println("Native Time: $nativeTime")
        println("==========================")

        return "Hello, ${platform.name}!\nNative Time: $nativeTime"
    }
}