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
