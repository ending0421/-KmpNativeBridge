/**
 * Type declarations for native library
 * This file provides TypeScript type definitions for the native module
 */

declare module 'libnativelib.so' {
  /**
   * Native library interface
   */
  interface NativeLib {
    /**
     * Get current system time from native code
     * @returns Formatted date-time string (YYYY-MM-DD HH:MM:SS)
     */
    getNativeTime(): string;
  }

  const nativelib: NativeLib;
  export default nativelib;
}
