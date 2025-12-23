# HarmonyOS NAPI 原生桥接模块

本目录包含HarmonyOS平台的原生C++ NAPI实现，展示如何在HarmonyOS中通过NAPI桥接原生代码。

## 目录结构

```
harmonyos/
├── napi/                    # NAPI原生模块
│   ├── src/
│   │   └── native_lib_napi.cpp   # NAPI绑定实现
│   └── CMakeLists.txt       # 构建配置
├── arkts/                   # ArkTS调用示例
│   └── NativeBridge.ets     # TypeScript/ArkTS封装
└── README.md               # 本文件
```

## 架构说明

### 为什么不使用Kotlin/Native？

根据项目要求，HarmonyOS平台**不创建新的Kotlin/Native目标**，而是采用手动桥接方式：

1. **原生层**: 使用C++ + NAPI实现原生功能
2. **应用层**: 使用ArkTS/TypeScript调用NAPI模块
3. **桥接机制**: 通过HarmonyOS的NAPI标准进行通信

这与Android (JNI) 和 iOS (cinterop) 形成对比，展示了三种不同的原生桥接技术。

### C++代码复用架构

**重要**: HarmonyOS **复用了Android/iOS的共享C++核心代码**，而非重复实现。

```
项目根目录/
├── composeApp/src/nativeInterop/cpp/
│   ├── native_lib.h              # 共享C++头文件
│   ├── native_lib.cpp            # 共享C++实现（Android/iOS/HarmonyOS通用）
│   ├── native_lib_jni.cpp        # Android JNI绑定层
│   └── CMakeLists.txt            # Android CMake配置
│
└── harmonyos/napi/
    ├── src/native_lib_napi.cpp   # HarmonyOS NAPI绑定层（仅绑定代码）
    └── CMakeLists.txt            # 引用共享C++代码
```

**架构分层**:

1. **共享核心层** (`composeApp/src/nativeInterop/cpp/native_lib.cpp`)
   - 实现跨平台的C++核心逻辑（如获取系统时间）
   - 使用POSIX标准API，所有平台通用
   - **Android、iOS、HarmonyOS三平台共享同一份代码**

2. **平台绑定层**
   - **Android**: `native_lib_jni.cpp` - JNI绑定
   - **iOS**: 通过cinterop直接调用（无需单独绑定文件）
   - **HarmonyOS**: `native_lib_napi.cpp` - NAPI绑定

3. **应用层**
   - **Android**: Kotlin + JNI
   - **iOS**: Kotlin + cinterop
   - **HarmonyOS**: ArkTS + NAPI

**代码复用示例**:

```cpp
// composeApp/src/nativeInterop/cpp/native_lib.cpp（共享）
const char* get_native_date_time() {
    std::time_t now = std::time(nullptr);
    char* buf = new char[64];
    std::strftime(buf, 64, "%Y-%m-%d %H:%M:%S", std::localtime(&now));
    return buf;
}

// harmonyos/napi/src/native_lib_napi.cpp（仅NAPI绑定）
#include "native_lib.h"  // 引用共享头文件

static napi_value GetNativeTime(napi_env env, napi_callback_info info) {
    const char* datetime = get_native_date_time();  // 调用共享C++函数
    napi_value result;
    napi_create_string_utf8(env, datetime, NAPI_AUTO_LENGTH, &result);
    delete[] datetime;
    return result;
}
```

**CMake配置**（`harmonyos/napi/CMakeLists.txt`）:

```cmake
# 定义共享C++代码的路径
set(SHARED_CPP_DIR "${PROJECT_SOURCE_DIR}/../../composeApp/src/nativeInterop/cpp")

# 包含共享头文件
include_directories(${SHARED_CPP_DIR})

# 编译：NAPI绑定 + 共享C++核心
add_library(nativelib SHARED
    src/native_lib_napi.cpp          # NAPI绑定层
    ${SHARED_CPP_DIR}/native_lib.cpp # Android/iOS/HarmonyOS共享的C++实现
)
```

**优势**:
- ✅ **零代码重复**: 核心C++逻辑只实现一次
- ✅ **一致性**: 三个平台使用完全相同的算法
- ✅ **易维护**: 修改一处，三平台同步更新
- ✅ **清晰分层**: 核心逻辑与平台绑定分离

## 实现功能

### 获取系统时间 (`getNativeTime`)

C++通过标准库获取系统时间，格式化为字符串后通过NAPI返回给ArkTS。

## 集成到HarmonyOS项目

### 步骤1: 复制NAPI模块

将 `napi/` 目录复制到你的HarmonyOS项目中（通常是 `entry/src/main/cpp/`）。

### 步骤2: 配置CMakeLists.txt

在你的HarmonyOS项目的CMakeLists.txt中添加：

```cmake
add_subdirectory(napi)
```

### 步骤3: 配置build-profile.json5

在模块的 `build-profile.json5` 中配置原生构建：

```json
{
  "buildOption": {
    "externalNativeOptions": {
      "path": "src/main/cpp/CMakeLists.txt",
      "arguments": "",
      "cppFlags": ""
    }
  }
}
```

### 步骤4: 在ArkTS中使用

```typescript
import { NativeBridge, testNativeBridge } from './NativeBridge';

// 创建实例
const bridge = new NativeBridge();

// 获取时间
const time = bridge.getSystemTime();
console.log(`Current time: ${time}`);
```

## 构建要求

- **HarmonyOS SDK**: API 9 或更高
- **DevEco Studio**: 3.1 或更高
- **CMake**: 3.4.1 或更高
- **NDK**: HarmonyOS Native SDK

## NAPI vs JNI vs cinterop

| 平台 | 桥接技术 | 描述 |
|------|----------|------|
| **Android** | JNI | Java Native Interface，Java/Kotlin调用C/C++ |
| **iOS** | cinterop | Kotlin/Native的C互操作，直接调用C函数 |
| **HarmonyOS** | NAPI | Node-API标准，ArkTS/JS调用C/C++ |

## 注意事项

1. **内存管理**: NAPI函数中分配的内存需要手动释放
2. **线程安全**: NAPI调用默认在JS线程，耗时操作应使用异步方式
3. **错误处理**: 生产环境应添加完整的错误处理和参数验证

## 相关文档

- [HarmonyOS NAPI开发指南](https://developer.harmonyos.com/cn/docs/documentation/doc-guides/napi-guidelines-0000001281201658)
- [Node-API官方文档](https://nodejs.org/api/n-api.html)
