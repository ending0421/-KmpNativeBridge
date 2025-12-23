import { NativeBridge } from '../utils/NativeBridge';

// 定义一个基础错误接口
interface BaseError {
  message: string;
}

@Entry
@Component
struct Index {
  @State message: string = 'Click to Test Native Bridge';
  private bridge: NativeBridge = new NativeBridge();

  build() {
    Row() {
      Column() {
        Text(this.message)
          .fontSize(30)
          .fontWeight(FontWeight.Bold)
          .onClick(() => {
            try {
              const time: string = this.bridge.getSystemTime();
              this.message = 'Native Time:\n' + time;
              console.info('Native time: ' + time);
            } catch (err) {
              // 在 ArkTS 中显式处理错误类型
              const error = err as BaseError;
              const errMsg: string = error.message ? error.message : 'Unknown Error';
              this.message = 'Error: ' + errMsg;
              console.error('Bridge Error: ' + errMsg);
            }
          })
      }
      .width('100%')
    }
    .height('100%')
  }
}