# core-webview

WebView 容器与 Cordova-lite JsBridge。

- Maven：`io.coderf.arklab.core:webview:1.1.0`
- namespace / 包名：`io.coderf.arklab.webview`
- 依赖：`core-base`；**不**强制依赖 `core-scan`

启动请用 `WebViewHelper` + `WebViewConfig`。宿主信息：`WebViewHostInfo.install(...)`。架构说明见 [WEBVIEW.md](./WEBVIEW.md)。

# 更新说明

## 1.1.0
- 适配`UiState`驱动