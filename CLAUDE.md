# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Important: Documentation Policy

**DO NOT create step-by-step documentation files** for tasks unless explicitly requested by the user. This includes:
- No "PROJECT_ADJUSTMENTS.md" or similar summary files
- No "GITHUB_SUBMISSION.md" or submission guides
- No verbose task completion reports
- Focus on code changes and brief confirmations only

Keep responses concise and code-focused. Only create documentation when the user specifically asks for it.

## Project Overview

KmpNativeBridge is a Kotlin Multiplatform (KMP) project demonstrating native C/C++ interoperability across Android, iOS, and HarmonyOS. The project implements **date/time retrieval** through native code, showcasing three different native bridging technologies:

- **Android**: JNI (Java Native Interface)
- **iOS**: Kotlin/Native cinterop
- **HarmonyOS**: NAPI (Node-API) - standalone module, not integrated in KMP build

## Build Commands

### Android
```bash
# Build debug APK
./gradlew :composeApp:assembleDebug

# Build release APK
./gradlew :composeApp:assembleRelease

# Run tests
./gradlew :composeApp:testDebugUnitTest
```

### iOS
```bash
# Build iOS framework (automatically compiles C++ first)
./gradlew :composeApp:linkDebugFrameworkIosArm64

# Build iOS simulator framework
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64

# Or open in Xcode
open iosApp/iosApp.xcodeproj
```

**Note**: iOS requires compiling C++ sources to static library first. This is handled automatically through task dependencies when building the framework.

### General
```bash
# Clean build
./gradlew clean

# Build all targets
./gradlew build

# Run common tests
./gradlew :composeApp:cleanTestDebugUnitTest :composeApp:testDebugUnitTest
```

## Architecture

### Native Bridge Pattern

The project uses an `expect/actual` pattern for Android and iOS platform-specific native interop:

1. **Common Interface** (`commonMain`): `NativeBridge` expect class defines the cross-platform API
2. **iOS Implementation** (`iosMain`): Uses Kotlin/Native cinterop with `.def` files to call C++ code directly
3. **Android Implementation** (`androidMain`): Uses JNI to load native library compiled via CMake
4. **HarmonyOS Implementation** (`harmonyos/`): Standalone NAPI module, not part of KMP build system

### Native C++ Integration

**Shared C++ Code**: `composeApp/src/nativeInterop/cpp/`

- `native_lib.h`: C header declaring exported functions
- `native_lib.cpp`: C++ implementation for datetime formatting

**iOS Setup** (`iosMain`):
- `native_lib.def`: cinterop definition file mapping C headers to Kotlin
- Functions accessed directly via `kotlinx.cinterop` with `@OptIn(ExperimentalForeignApi::class)`
- Package: `com.ending0421.kmpnativebridge.native`
- No additional binding layer needed

**Android Setup** (`androidMain`):
- `native_lib_jni.cpp`: JNI binding layer
- Native code compiled via CMake (see `composeApp/src/nativeInterop/cpp/CMakeLists.txt`)
- JNI bridge with `System.loadLibrary("native_lib")`
- External function: `getNativeTime()`

**HarmonyOS Setup** (`harmonyos/`):
- **NOT a Kotlin/Native target** - this is intentional
- Standalone NAPI module in `harmonyos/napi/src/native_lib_napi.cpp`
- ArkTS/TypeScript wrapper in `harmonyos/arkts/NativeBridge.ets`
- Demonstrates manual bridging without KMP integration
- See `harmonyos/README.md` for integration instructions

### Source Set Structure

- `commonMain`: Shared Kotlin code and Compose UI
- `androidMain`: Android-specific implementations (JNI bridge, MainActivity)
- `iosMain`: iOS-specific implementations (cinterop bridge, MainViewController)
- `commonTest`: Shared test code
- `nativeInterop`: C/C++ native code for Android/iOS

### Key Target Configurations

**iOS Targets** (`composeApp/build.gradle.kts:17-30`):
- `iosArm64()`: Physical iOS devices
- `iosSimulatorArm64()`: iOS simulator on Apple Silicon
- Framework name: `ComposeApp`
- Framework type: Static

## Development Notes

### Adding New Native Functions

**重要**: Android、iOS和HarmonyOS **共享同一份C++核心代码** (`composeApp/src/nativeInterop/cpp/native_lib.cpp`)，只需在各平台的绑定层调用即可。

#### 步骤1: 在共享C++代码中实现核心逻辑

1. **声明函数**: 在 `composeApp/src/nativeInterop/cpp/native_lib.h` 添加函数声明
   ```cpp
   #ifdef __cplusplus
   extern "C" {
   #endif

   const char* your_new_function();  // 新函数

   #ifdef __cplusplus
   }
   #endif
   ```

2. **实现函数**: 在 `composeApp/src/nativeInterop/cpp/native_lib.cpp` 实现
   ```cpp
   const char* your_new_function() {
       // 使用跨平台的C++标准库实现
       // 这段代码会被Android、iOS、HarmonyOS共享
       return "result";
   }
   ```

#### 步骤2: 添加平台绑定层

3. **KMP expect类**: 在 `commonMain/kotlin/.../NativeDateTime.kt` 添加接口
   ```kotlin
   expect class NativeBridge() {
       fun yourNewFunction(): String
   }
   ```

4. **iOS actual实现** (`iosMain`):
   - cinterop会自动生成Kotlin绑定，直接调用C函数
   ```kotlin
   actual fun yourNewFunction(): String {
       return your_new_function()?.toKString() ?: ""
   }
   ```

5. **Android actual实现** (`androidMain`):
   - 在 `native_lib_jni.cpp` 添加JNI绑定:
   ```cpp
   JNIEXPORT jstring JNICALL
   Java_com_ending0421_kmpnativebridge_NativeBridge_yourNewFunction(JNIEnv* env, jobject) {
       const char* result = your_new_function();  // 调用共享C++函数
       jstring jresult = env->NewStringUTF(result);
       delete[] result;
       return jresult;
   }
   ```
   - 在 `NativeDateTime.android.kt` 添加:
   ```kotlin
   external fun yourNewFunction(): String
   ```

6. **HarmonyOS NAPI绑定** (`harmonyos/napi/src/native_lib_napi.cpp`):
   - 添加NAPI回调函数:
   ```cpp
   #include "native_lib.h"  // 引用共享头文件

   static napi_value YourNewFunction(napi_env env, napi_callback_info info) {
       const char* result = your_new_function();  // 调用共享C++函数
       napi_value napi_result;
       napi_create_string_utf8(env, result, NAPI_AUTO_LENGTH, &napi_result);
       delete[] result;
       return napi_result;
   }
   ```
   - 在 `Init()` 函数中注册:
   ```cpp
   napi_property_descriptor desc[] = {
       { "yourNewFunction", nullptr, YourNewFunction, nullptr, nullptr, nullptr, napi_default, nullptr }
   };
   ```
   - 更新 `harmonyos/arkts/NativeBridge.ets` 添加ArkTS封装

**关键点**:
- ✅ **C++核心代码只写一次**：在 `composeApp/src/nativeInterop/cpp/native_lib.cpp`
- ✅ **三平台自动共享**：HarmonyOS的CMakeLists.txt已配置引用共享代码
- ✅ **各平台只需编写桥接代码**：JNI、cinterop、NAPI绑定层

### C Interop Notes

- **iOS**: Use `@OptIn(ExperimentalForeignApi::class)` for cinterop
- C strings converted via `.toKString()`
- The `.def` file includes the header and sets the package namespace
- **Android**: JNI function names must follow exact naming convention
- **HarmonyOS**: NAPI callbacks receive `napi_env` and `napi_callback_info`

### Important Architectural Notes

- **DO NOT create a `linuxArm64("ohos")` target** - HarmonyOS uses standalone NAPI module
- Android JNI requires explicit memory management (delete allocated strings)
- iOS cinterop can call C functions directly without binding layer

### Gradle Configuration

- Version catalog: `gradle/libs.versions.toml`
- Kotlin: 2.2.21
- Compose Multiplatform: 1.9.3
- Target SDK: 36, Min SDK: 24
- JVM target: 11
