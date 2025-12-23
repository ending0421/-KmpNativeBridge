/**
 * HarmonyOS ArkTS 调用原生模块示例
 *
 * 此文件展示如何在HarmonyOS中通过NAPI调用C++原生代码
 */

// 导入原生模块
import nativelib from 'libnativelib.so';

/**
 * NativeBridge 类封装了对原生C++函数的调用
 */
export class NativeBridge {

  /**
   * 获取系统时间
   * @returns 格式化的日期时间字符串 (YYYY-MM-DD HH:MM:SS)
   */
  getSystemTime(): string {
    console.log('[HarmonyOS ArkTS] Calling native getNativeTime()');
    const result = nativelib.getNativeTime();
    console.log(`[HarmonyOS ArkTS] Received time: ${result}`);
    return result;
  }
}

// 使用示例
export function testNativeBridge() {
  console.log('=== HarmonyOS Native Bridge Test ===');
  const bridge = new NativeBridge();

  // 测试获取系统时间
  const dateTime = bridge.getSystemTime();
  console.log(`Native DateTime: ${dateTime}`);
  console.log('====================================');
}
