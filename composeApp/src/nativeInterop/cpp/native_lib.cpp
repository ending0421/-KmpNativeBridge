#include "native_lib.h"
#include <ctime>
#include <cstdio>

// 获取日期时间实现
const char* get_native_date_time() {
    std::time_t now = std::time(nullptr);
    char* buf = new char[64];
    std::strftime(buf, 64, "%Y-%m-%d %H:%M:%S", std::localtime(&now));

    // 添加日志用于验证 Native 代码被调用
    printf("[Native C++] get_native_date_time() called, result: %s\n", buf);

    return buf;
}