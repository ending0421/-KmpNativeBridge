# KmpNativeBridge Project Context

## Project Overview

**KmpNativeBridge** is a Kotlin Multiplatform (KMP) project designed to demonstrate how to bridge
Native C++ code across three major mobile platforms: **Android**, **iOS**, and **HarmonyOS**.

The core functionality demonstrated is fetching the system date and time from a shared C++ codebase,
exposed to each platform using its specific native interop mechanism.

## Architecture & Interop Strategies

The project uses a different bridging technique for each platform, highlighting the flexibility of
KMP and native integration:

| Platform      | Technology   | Mechanism                                                                | Implementation Location      |
|:--------------|:-------------|:-------------------------------------------------------------------------|:-----------------------------|
| **Android**   | **JNI**      | Kotlin `external` functions call JNI wrappers which call C++.            | `composeApp/src/androidMain` |
| **iOS**       | **cinterop** | Kotlin/Native directly calls C functions via a generated `.def` binding. | `composeApp/src/iosMain`     |
| **HarmonyOS** | **NAPI**     | ArkTS calls C++ via the Node-API (NAPI) standard. (Manual integration)   | `harmonyos/`                 |

## Key Directories & Files

### Root Structure

- `composeApp/`: The main KMP module containing shared logic and platform-specific implementations
  for Android and iOS.
- `harmonyos/`: Standalone module for HarmonyOS, containing NAPI C++ code and ArkTS wrappers.
- `iosApp/`: The iOS application entry point (SwiftUI) that consumes the KMP framework.
- `gradle/`: Gradle wrapper and configuration.

### `composeApp` Structure

- `src/commonMain/kotlin/.../NativeDateTime.kt`: The `expect class` defining the contract for
  getting system time.
- `src/androidMain/kotlin/.../NativeDateTime.android.kt`: The `actual class` implementation for
  Android using JNI.
- `src/iosMain/kotlin/.../NativeDateTime.ios.kt`: The `actual class` implementation for iOS using
  cinterop.
- `src/nativeInterop/cpp/`: The shared C++ source code (`native_lib.cpp`, `native_lib.h`) and JNI
  wrapper (`native_lib_jni.cpp`).
- `src/nativeInterop/cinterop/native_lib.def`: Configuration for Kotlin/Native cinterop tool.
- `build.gradle.kts`: Configures the KMP targets, Android NDK (CMake), and custom tasks for
  compiling C++ for iOS.

### `harmonyos` Structure

- `napi/src/native_lib_napi.cpp`: The NAPI implementation bridging ArkTS to C++.
- `arkts/NativeBridge.ets`: The ArkTS wrapper for the native module.

## Building & Running

### Prerequisites

- JDK 17+
- Android SDK & NDK
- Xcode (for iOS)
- HarmonyOS SDK / DevEco Studio (for HarmonyOS)

### Android

To build the Android debug APK:

```bash
./gradlew :composeApp:assembleDebug
```

To run unit tests:

```bash
./gradlew :composeApp:testDebugUnitTest
```

### iOS

The iOS build process involves compiling the C++ static library and then linking it.

1. **Compile C++ for iOS:**
   The `composeApp/build.gradle.kts` contains custom tasks to compile the C++ code using `clang++`.
   ```bash
   # Compiles for both Device (arm64) and Simulator (arm64)
   ./gradlew compileNativeLibForIos
   ```
2. **Run the App:**
   Open `iosApp/iosApp.xcodeproj` in Xcode and run the scheme.

### HarmonyOS

The HarmonyOS module is standalone. Refer to `harmonyos/README.md` for integration steps into a
DevEco Studio project.

## Development Conventions

- **Shared C++ Code:** The core business logic resides in
  `composeApp/src/nativeInterop/cpp/native_lib.cpp`. Any changes here affect all platforms.
- **Platform Specifics:**
    - **Android:** Uses standard `CMakeLists.txt` in `composeApp/src/nativeInterop/cpp/` which is
      referenced by the Android Gradle plugin.
    - **iOS:** Uses custom Gradle tasks (`CompileNativeTask`) to manually invoke `clang++` and `ar`
      to create static libraries (`.a`) which are then linked via cinterop.
- **Expect/Actual:** The project strictly follows the `expect`/`actual` pattern for platform
  divergence in Kotlin.
