cmake_minimum_required(VERSION 3.4.1)
project(NativeLib)

set(NATIVERENDER_ROOT_PATH ${CMAKE_CURRENT_SOURCE_DIR})

# HarmonyOS SDK路径（需要根据实际环境设置）
if(DEFINED OHOS_SDK_NATIVE)
    include_directories(${OHOS_SDK_NATIVE}/sysroot/usr/include)
endif()

# 添加源文件
add_library(nativelib SHARED
    src/native_lib_napi.cpp
)

# 链接NAPI库
target_link_libraries(nativelib PUBLIC libace_napi.z.so)

# 设置输出目录
set_target_properties(nativelib PROPERTIES
    LIBRARY_OUTPUT_DIRECTORY ${CMAKE_CURRENT_SOURCE_DIR}/../../entry/libs/${OHOS_ARCH}
)
