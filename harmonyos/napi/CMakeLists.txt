cmake_minimum_required(VERSION 3.4.1)
project(NativeLib)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# 包含 NAPI 头文件
if(DEFINED OHOS_SDK_NATIVE)
    include_directories(${OHOS_SDK_NATIVE}/sysroot/usr/include)
endif()

# 添加当前目录下的源文件
add_library(nativelib SHARED native_lib_napi.cpp)

# 链接系统的 NAPI 库
target_link_libraries(nativelib PUBLIC libace_napi.z.so)

# 统一不同架构的输出目录名称（DevEco 通过 src/main/libs/<abi> 查找 so）
string(TOLOWER "${CMAKE_SYSTEM_PROCESSOR}" NORMALIZED_ARCH)
if(NORMALIZED_ARCH STREQUAL "aarch64" OR NORMALIZED_ARCH STREQUAL "arm64")
    set(OHOS_OUTPUT_ARCH "arm64-v8a")
elseif(NORMALIZED_ARCH MATCHES "arm")
    set(OHOS_OUTPUT_ARCH "armeabi-v7a")
elseif(NORMALIZED_ARCH STREQUAL "x86_64")
    set(OHOS_OUTPUT_ARCH "x86_64")
else()
    set(OHOS_OUTPUT_ARCH "${NORMALIZED_ARCH}")
endif()

set(NATIVE_LIB_OUTPUT_DIR "${PROJECT_SOURCE_DIR}/../libs/${OHOS_OUTPUT_ARCH}")

add_custom_command(TARGET nativelib POST_BUILD
        COMMAND ${CMAKE_COMMAND} -E make_directory "${NATIVE_LIB_OUTPUT_DIR}"
        COMMAND ${CMAKE_COMMAND} -E copy "$<TARGET_FILE:nativelib>" "${NATIVE_LIB_OUTPUT_DIR}/$<TARGET_FILE_NAME:nativelib>"
        COMMENT "Copy libnativelib.so to ${NATIVE_LIB_OUTPUT_DIR}"
)
