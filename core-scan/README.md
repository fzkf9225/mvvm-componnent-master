# core-scan

扫码与识码能力模块：相机扫码、ZXing 解码、二维码动作处理。

- Maven：`io.coderf.arklab.core:scan:1.0.0`
- namespace / 包名：`io.coderf.arklab.scan`
- 依赖：`core-base`、ZXing

全局识码配置：`QrCodeConfig.setGlobal(...)`。打开 http(s) 链接走 `QrCodeUrlOpenerRegistry`（默认系统浏览器）。接入后会自动注册 WebView 扫码 Bridge 启动器。
