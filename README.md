# KMP Native Bridge

一个展示Kotlin Multiplatform (KMP) 项目中不同平台原生代码桥接的示例项目。

## 项目概述

本项目演示了如何在Android、iOS和HarmonyOS三个平台上通过不同的原生桥接技术调用C/C++代码，实现**获取系统日期时间**功能 - 通过原生C++代码获取格式化的系统时间。

## 三平台桥接架构

| 平台            | 桥接技术     | 实现方式               | 文件位置                         |
|---------------|----------|--------------------|------------------------------|
| **Android**   | JNI      | Kotlin调用JNI → C++  | `composeApp/src/androidMain` |
| **iOS**       | cinterop | Kotlin/Native直接调用C | `composeApp/src/iosMain`     |
| **HarmonyOS** | NAPI     | ArkTS调用NAPI → C++  | `harmonyos/`                 |

### 关键设计决策

- **Android和iOS**: 集成在KMP项目中，使用`expect/actual`机制实现跨平台抽象
- **HarmonyOS**: 独立的NAPI模块，不创建Kotlin/Native目标，展示手动桥接方式

## 项目结构

```
KmpNativeBridge/
├── composeApp/                    # KMP主应用模块
│   └── src/
│       ├── commonMain/            # 共享代码
│       │   └── kotlin/
│       │       └── NativeDateTime.kt    # expect声明
│       ├── androidMain/           # Android实现
│       │   └── kotlin/
│       │       └── NativeDateTime.android.kt  # JNI桥接
│       ├── iosMain/              # iOS实现
│       │   └── kotlin/
│       │       └── NativeDateTime.ios.kt      # cinterop桥接
│       └── nativeInterop/        # 原生C++代码
│           ├── cpp/
│           │   ├── native_lib.h           # C头文件
│           │   ├── native_lib.cpp         # C++实现
│           │   ├── native_lib_jni.cpp     # Android JNI绑定
│           │   └── CMakeLists.txt         # Android构建配置
│           └── cinterop/
│               └── native_lib.def         # iOS cinterop定义
├── harmonyos/                    # HarmonyOS独立模块
│   ├── napi/                     # NAPI原生实现
│   │   ├── src/
│   │   │   └── native_lib_napi.cpp
│   │   └── CMakeLists.txt
│   ├── arkts/                    # ArkTS调用封装
│   │   └── NativeBridge.ets
│   └── README.md                 # HarmonyOS使用说明
└── iosApp/                       # iOS应用入口
```

## 快速开始

### Android

```bash
# 构建Debug APK
./gradlew :composeApp:assembleDebug

# 运行测试
./gradlew :composeApp:testDebugUnitTest
```

### iOS

1. 打开 `iosApp/iosApp.xcodeproj` 在Xcode中
2. 选择目标设备或模拟器
3. 点击运行

或者在IDE中使用iOS运行配置。

### HarmonyOS

HarmonyOS部分是独立模块，需要集成到HarmonyOS项目中。详细说明请参考 [harmonyos/README.md](./harmonyos/README.md)。

## 技术细节

### Android - JNI桥接

1. **Kotlin层**: 声明`external`函数，加载native库
2. **JNI层**: 实现`Java_com_ending0421_kmpnativebridge_NativeBridge_*`函数
3. **C++层**: 核心业务逻辑实现

### iOS - cinterop桥接

1. **Kotlin层**: 使用`@OptIn(ExperimentalForeignApi::class)`
2. **cinterop**: 通过`.def`文件定义C接口映射
3. **C++层**: 直接调用C函数，无需额外绑定层

### HarmonyOS - NAPI桥接

1. **ArkTS层**: 导入并调用native模块
2. **NAPI层**: 实现`napi_callback`函数，注册到模块
3. **C++层**: 与其他平台共享的核心逻辑

## expect/actual机制

项目使用Kotlin Multiplatform的`expect/actual`机制实现跨平台抽象：

```kotlin
// commonMain - 期望声明
expect class NativeBridge() {
    fun getSystemTime(): String
}

// androidMain - Android实现（JNI）
actual class NativeBridge {
    external fun getNativeTime(): String
    actual fun getSystemTime(): String = getNativeTime()
}

// iosMain - iOS实现（cinterop）
actual class NativeBridge {
    actual fun getSystemTime(): String {
        return get_native_date_time()?.toKString() ?: ""
    }
}
```

## 构建要求

- **Kotlin**: 2.2.21
- **Android**: SDK 24+ (min), SDK 36 (target)
- **iOS**: iOS 13+
- **HarmonyOS**: API 9+ (需单独集成)

## 学习资源

- [Kotlin Multiplatform文档](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)
- [Android JNI开发指南](https://developer.android.com/training/articles/perf-jni)
- [Kotlin/Native cinterop](https://kotlinlang.org/docs/native-c-interop.html)
- [HarmonyOS NAPI开发](https://developer.harmonyos.com/cn/docs/documentation/doc-guides/napi-guidelines-0000001281201658)