#include "napi/native_api.h"
#include "native_lib.h"  // 引用共享的C++头文件（Android/iOS/HarmonyOS共享）
#include <cstdio>

// NAPI 绑定：获取系统时间
static napi_value GetNativeTime(napi_env env, napi_callback_info info) {
    printf("[HarmonyOS NAPI] GetNativeTime() called\n");

    napi_value result;
    const char* datetime = get_native_date_time();
    napi_create_string_utf8(env, datetime, NAPI_AUTO_LENGTH, &result);

    printf("[HarmonyOS NAPI] Returning time: %s\n", datetime);

    delete[] datetime;
    return result;
}

// 模块初始化
EXTERN_C_START
static napi_value Init(napi_env env, napi_value exports) {
napi_property_descriptor desc[] = {
        { "getNativeTime", nullptr, GetNativeTime, nullptr, nullptr, nullptr, napi_default, nullptr }
};

napi_define_properties(env, exports, sizeof(desc) / sizeof(desc[0]), desc);
return exports;
}
EXTERN_C_END

// 模块定义
static napi_module demoModule = {
        .nm_version = 1,
        .nm_flags = 0,
        .nm_filename = nullptr,
        .nm_register_func = Init,
        .nm_modname = "nativelib",
        .nm_priv = ((void*)0),
        .reserved = { 0 },
};

// 自动注册模块
extern "C" __attribute__((constructor)) void RegisterNativeLibModule(void) {
    napi_module_register(&demoModule);
}
