cmake_minimum_required(VERSION 3.4.1)
project(NativeLib)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# 包含 NAPI 头文件
if(DEFINED OHOS_SDK_NATIVE)
    include_directories(${OHOS_SDK_NATIVE}/sysroot/usr/include)
endif()

# 解析真实的模块路径（即使通过符号链接引用也能正确定位）
get_filename_component(HARMONYOS_NAPI_LIST_REALPATH "${CMAKE_CURRENT_LIST_FILE}" REALPATH)
get_filename_component(HARMONYOS_NAPI_DIR "${HARMONYOS_NAPI_LIST_REALPATH}" DIRECTORY)
get_filename_component(REPO_ROOT "${HARMONYOS_NAPI_DIR}/../.." REALPATH)

set(SHARED_CPP_DIR "${REPO_ROOT}/composeApp/src/nativeInterop/cpp")
set(SHARED_CPP_SOURCE "${SHARED_CPP_DIR}/native_lib.cpp")
if(NOT EXISTS "${SHARED_CPP_SOURCE}")
    message(FATAL_ERROR "Shared native implementation not found at ${SHARED_CPP_SOURCE}")
endif()

set(HARMONYOS_NAPI_SRC_DIR "${HARMONYOS_NAPI_DIR}/src")
set(NAPI_BINDING_SOURCE "")
foreach(candidate
        "${PROJECT_SOURCE_DIR}/native_lib_napi.cpp"
        "${PROJECT_SOURCE_DIR}/src/native_lib_napi.cpp"
        "${HARMONYOS_NAPI_SRC_DIR}/native_lib_napi.cpp")
    if(NOT NAPI_BINDING_SOURCE AND EXISTS "${candidate}")
        set(NAPI_BINDING_SOURCE "${candidate}")
    endif()
endforeach()
if(NOT NAPI_BINDING_SOURCE)
    message(FATAL_ERROR "native_lib_napi.cpp not found. Checked PROJECT_SOURCE_DIR and ${HARMONYOS_NAPI_SRC_DIR}")
endif()

# 包含共享C++头文件目录
include_directories(${SHARED_CPP_DIR})

# 添加源文件：NAPI绑定层 + 共享C++实现
add_library(nativelib SHARED
    "${NAPI_BINDING_SOURCE}"         # NAPI绑定代码
    "${SHARED_CPP_SOURCE}"           # Android/iOS共享的C++核心实现
)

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
