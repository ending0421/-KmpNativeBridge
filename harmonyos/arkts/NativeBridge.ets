/**
 * HarmonyOS ArkTS 调用原生模块示例
 */

// 导入原生模块
import nativelib from 'libnativelib.so';

interface NativeLib {
  getNativeTime(): string;
}

/**
 * NativeBridge 类封装了对原生C++函数的调用
 */
export class NativeBridge {

  /**
   * 获取系统时间
   * @returns 格式化的日期时间字符串
   */
  getSystemTime(): string {
    console.log('[HarmonyOS ArkTS] Calling native getNativeTime()');

    // 检测是否在 Previewer 中运行（native 库不可用）
    if (!nativelib) {
      console.warn('[HarmonyOS ArkTS] Running in Previewer, using JavaScript fallback');

      // Previewer 回退方案：使用 JavaScript Date
      const now = new Date();
      const year = now.getFullYear();
      const month = String(now.getMonth() + 1).padStart(2, '0');
      const day = String(now.getDate()).padStart(2, '0');
      const hours = String(now.getHours()).padStart(2, '0');
      const minutes = String(now.getMinutes()).padStart(2, '0');
      const seconds = String(now.getSeconds()).padStart(2, '0');

      const result = `${year}-${month}-${day} ${hours}:${minutes}:${seconds}\n(Previewer Mode - JS fallback)`;
      console.log('[HarmonyOS ArkTS] Fallback time: ' + result);
      return result;
    }

    // 使用 as 转换为接口类型
    const native: NativeLib = nativelib as NativeLib;

    if (typeof native.getNativeTime !== 'function') {
       throw new Error('Method getNativeTime not found in native library. Available keys: ' + JSON.stringify(Object.keys(native)));
    }

    const result: string = native.getNativeTime();
    console.log('[HarmonyOS ArkTS] Received native time: ' + result);
    return result;
  }
}
