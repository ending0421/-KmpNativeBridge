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

#### For Android & iOS (KMP):

1. Add function declaration to `composeApp/src/nativeInterop/cpp/native_lib.h`
2. Implement in `composeApp/src/nativeInterop/cpp/native_lib.cpp`
3. Add to common expect class in `commonMain/kotlin/.../NativeDateTime.kt`
4. **iOS**: Implement actual class in `iosMain` using cinterop (no changes needed to C++ binding)
5. **Android**:
   - Add JNI binding in `native_lib_jni.cpp` with signature `Java_com_ending0421_kmpnativebridge_NativeBridge_<methodName>`
   - Add external declaration in `androidMain` actual class

#### For HarmonyOS (NAPI):

1. Add NAPI callback function in `harmonyos/napi/src/native_lib_napi.cpp`
2. Register in the `Init()` function's `napi_property_descriptor` array
3. Update `harmonyos/arkts/NativeBridge.ets` to expose the new function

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
