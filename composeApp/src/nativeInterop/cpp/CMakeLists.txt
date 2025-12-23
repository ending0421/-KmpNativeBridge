cmake_minimum_required(VERSION 3.18.1)

project("native_lib")

# 创建共享库
add_library(
    native_lib
    SHARED
    native_lib.cpp
    native_lib_jni.cpp
)

# 查找并链接Android日志库
find_library(log-lib log)
find_library(android-lib android)

target_link_libraries(
    native_lib
    ${log-lib}
    ${android-lib}
)
