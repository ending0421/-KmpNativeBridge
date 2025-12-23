package com.ending0421.kmpnativebridge

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform