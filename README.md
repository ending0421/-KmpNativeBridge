# KMP Native Bridge

一个展示 Kotlin Multiplatform (KMP) 在 Android、iOS、HarmonyOS 上复用**同一份 C++ 代码**并通过不同桥接技术调用的示例项目。核心功能是“获取系统时间”，但价值在于演示如何在三端以相同业务逻辑、不同桥接层完成原生互操作。

---

## 1. 项目概述

- **三端共用一份 C++**：`composeApp/src/nativeInterop/cpp/native_lib.cpp` 与 `native_lib.h` 是唯一的原生实现文件，Android / iOS / HarmonyOS 通过各自的绑定层引用它，没有任何重复代码。
- **三种桥接方式**：Android（JNI）、iOS（cinterop）、HarmonyOS（NAPI）分别示范主流平台的原生互操作模式。
- **双重集成形态**：Android、iOS 通过 KMP `expect/actual` 集成；HarmonyOS 以独立壳工程（`HarmonyosShell/`）+ ArkTS 调用的方式集成，便于 DevEco Studio 正常打包。

---

## 2. 全局架构一览

```
+-------------------------------------------------------------+
|                   UI / 应用层                               |
|  Android: Compose UI / iOS: SwiftUI / HarmonyOS: ArkTS      |
+---------------------------+---------------------------------+
                            |
                            v
+-------------------------------------------------------------+
|                  平台桥接层                                 |
|  Android JNI  |  iOS cinterop  |  HarmonyOS NAPI             |
|  (native_lib_jni.cpp)  (cinterop stubs)  (native_lib_napi.cpp)|
+---------------------------+---------------------------------+
                            |
                            v
+-------------------------------------------------------------+
|                 共享原生核心层                               |
|     composeApp/src/nativeInterop/cpp/native_lib.cpp          |
|     composeApp/src/nativeInterop/cpp/native_lib.h            |
|  -- 标准 C++ / POSIX API，三端共享，无重复实现 --            |
+-------------------------------------------------------------+
```

> **层层递进**：UI 调用平台桥接层，桥接层再调用共享的 C++ 模块。不同平台的差异只体现在桥接层，其余均共用。

---

## 3. 分层详解

### 3.1 共享原生核心层

- **位置**：`composeApp/src/nativeInterop/cpp/`
- **文件**：`native_lib.h`, `native_lib.cpp`
- **职责**：提供跨平台纯 C++ 函数 `get_native_date_time()`，以 POSIX API 获取并格式化系统时间。
- **复用保证**：所有平台只链接/包含这一份实现；后续扩展业务功能时，只需修改该目录即可在三端同时生效。

### 3.2 平台桥接层（Platform Binding Layer）

| 平台 | 桥接技术 | 说明 | 关键文件 |
|------|---------|------|----------|
| Android | JNI | Kotlin `actual` 类声明 `external` 方法，JNI 层 (`native_lib_jni.cpp`) 调用共享 C++ 函数。 | `composeApp/src/androidMain/kotlin/NativeDateTime.android.kt`, `composeApp/src/nativeInterop/cpp/native_lib_jni.cpp` |
| iOS | cinterop | 通过 `.def` 文件暴露 C API 给 Kotlin/Native，`actual` 实现直接调用 `get_native_date_time()`. | `composeApp/src/iosMain/kotlin/NativeDateTime.ios.kt`, `composeApp/src/nativeInterop/cinterop/native_lib.def` |
| HarmonyOS | NAPI | ArkTS 调用 NAPI 模块。`HarmonyosShell/entry/src/main/cpp` 通过符号链接直接引用 `harmonyos/napi` 中的绑定及共享 C++。 | `harmonyos/napi/src/native_lib_napi.cpp`, `HarmonyosShell/entry/src/main/ets/utils/NativeBridge.ets` |

#### Android 调用路径

```
Compose UI
   ↓
NativeBridge.android.kt (expect/actual)
   ↓ JNI
native_lib_jni.cpp
   ↓
native_lib.cpp (共享)
```

#### iOS 调用路径

```
SwiftUI / Compose
   ↓
NativeBridge.ios.kt (expect/actual)
   ↓ cinterop
native_lib.h (C headers)
   ↓
native_lib.cpp (共享)
```

#### HarmonyOS 调用路径

```
ArkTS UI (NativeBridge.ets)
   ↓ NAPI
native_lib_napi.cpp (来自 harmonyos/napi，通过壳工程符号链接复用)
   ↓
native_lib.cpp (共享)
```

> HarmonyOS 壳工程中的 `entry/src/main/cpp`、`entry/src/main/ets/utils` 直接通过 **软链接** 指向 `harmonyos/napi` 与 `harmonyos/arkts` 的源文件，确保 DevEco Studio 能识别源文件的同时保持单一实现。

---

## 4. 仓库结构

```
KmpNativeBridge/
├── composeApp/                          # KMP 主模块
│   └── src/
│       ├── commonMain/kotlin/NativeDateTime.kt          # expect 声明
│       ├── androidMain/kotlin/NativeDateTime.android.kt # JNI actual
│       ├── iosMain/kotlin/NativeDateTime.ios.kt         # cinterop actual
│       └── nativeInterop/
│           ├── cpp/                                     # 唯一的共享 C++
│           │   ├── native_lib.cpp / native_lib.h
│           │   └── native_lib_jni.cpp
│           └── cinterop/native_lib.def
├── harmonyos/
│   ├── napi/                                           # NAPI 绑定 + CMake
│   └── arkts/NativeBridge.ets → (symlink to HarmonyosShell)
├── HarmonyosShell/                                     # DevEco 壳工程
│   ├── entry/src/main/cpp/ (symlink to harmonyos/napi)
│   └── entry/src/main/ets/utils/NativeBridge.ets       # 实际 ArkTS 源
└── iosApp/                                             # iOS App 启动器
```

---

## 5. 快速构建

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

1. 使用 DevEco Studio 打开 `HarmonyosShell/`。
2. `entry/src/main/cpp` 与 `harmonyos/napi` 已通过软链接共享，直接同步依赖即可。
3. 构建或运行 `entry` 模块（例如 `hvigor assembleHap`）。
4. ArkTS 端 `NativeBridge.ets` 会自动回退 JS 时间以支持 Previewer，同时在真机/模拟器上加载 `libnativelib.so`。

## 6. 技术细节

### Android - JNI 桥接

1. **Kotlin `actual`**：在 `androidMain` 中声明 `external fun getNativeTime()`.
2. **JNI 层**：`native_lib_jni.cpp` 实现 `Java_...getNativeTime()` 并调用共享 `get_native_date_time()`.
3. **CMake**：`composeApp/src/nativeInterop/cpp/CMakeLists.txt` 构建 `libnativelib.so`（Android）。

### iOS - cinterop 桥接

1. **Kotlin `actual`**：`iosMain` 中直接调用 cinterop 暴露的 `get_native_date_time()`.
2. **cinterop**：`native_lib.def` 声明头文件和编译选项，Kotlin/Native 自动生成桥接。
3. **共享 C++**：链接 `native_lib.cpp`，不需要额外绑定层。

### HarmonyOS - NAPI 桥接

1. **ArkTS 层**：`NativeBridge.ets` 调用 `'libnativelib.so'` 模块，并在 Previewer 里自动回退到 JS 实现。
2. **NAPI 层**：`native_lib_napi.cpp` 注册 `getNativeTime` 方法，同样调用共享 `get_native_date_time()`.
3. **壳工程复用**：`entry/src/main/cpp` 的 `CMakeLists.txt` 和 `native_lib_napi.cpp` 均为符号链接，直接引用 `harmonyos/napi` 中的实现，从而保证 HarmonyOS 与其他平台完全复用同一份 C++。

## 7. expect/actual 机制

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

---

## 8. 构建要求

- **Kotlin**: 2.2.21
- **Android**: Min SDK 24 / Target SDK 36
- **iOS**: iOS 13+
- **HarmonyOS**: API 9+（使用 DevEco Studio + hvigor）

---

## 9. 推荐阅读

- [Kotlin Multiplatform 官方文档](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)
- [Android NDK / JNI 指南](https://developer.android.com/training/articles/perf-jni)
- [Kotlin/Native cinterop](https://kotlinlang.org/docs/native-c-interop.html)
- [HarmonyOS NAPI 开发指南](https://developer.harmonyos.com/cn/docs/documentation/doc-guides/napi-guidelines-0000001281201658)
