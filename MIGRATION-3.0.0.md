# core-base 3.0.0 能力模块拆分迁移

本轮把扫码、视频、大图预览、WebView/jsBridge 从 `core-base` 拆成独立模块。**不保留**旧包名转发、`AttachmentBean` 预览重载、`Config` 旧 WebView SPI 方法。

## 新坐标

| 模块 | Maven | 包名 |
|------|--------|------|
| core-base | `io.coderf.arklab.core:base:3.0.0` | `io.coderf.arklab.common` |
| core-video | `io.coderf.arklab.core:video:1.0.0` | `io.coderf.arklab.video` |
| core-scan | `io.coderf.arklab.core:scan:1.0.0` | `io.coderf.arklab.scan` |
| core-gallery | `io.coderf.arklab.core:gallery:1.0.0` | `io.coderf.arklab.gallery` |
| core-webview | `io.coderf.arklab.core:webview:1.0.0` | `io.coderf.arklab.webview` |
| common facade | `io.coderf.arklab.common:common:5.0.0` | 聚合上述能力模块 |
| core-form | `io.coderf.arklab.ui:ui:4.0.0` | 显式依赖 gallery + video |
| core-media | `io.coderf.arklab.media:media:4.3.0` | 显式依赖 gallery |
| core-gnss | `io.coderf.arklab.gnss:core-gnss:4.2.0` | 不再依赖 core-base |

`core-base` **不会** `api` 透传新模块。不走 `common` 的工程需自行声明需要的能力模块。

## 包名对照

| 旧 | 新 |
|----|----|
| `io.coderf.arklab.common.activity.CaptureActivity` | `io.coderf.arklab.scan.CaptureActivity` |
| `io.coderf.arklab.common.activity.VideoPlayerActivity` | `io.coderf.arklab.video.VideoPlayerActivity` |
| `io.coderf.arklab.common.activity.WebViewActivity` | `io.coderf.arklab.webview.WebViewActivity` |
| `io.coderf.arklab.common.qrcode.**` | `io.coderf.arklab.scan.**` |
| `io.coderf.arklab.common.widget.video.**` | `io.coderf.arklab.video.widget.**` |
| `io.coderf.arklab.common.widget.gallery.**` | `io.coderf.arklab.gallery.**` |
| `io.coderf.arklab.common.webview.**` | `io.coderf.arklab.webview.**` |
| `io.coderf.arklab.common.widget.customview.LivePhotoView` | `io.coderf.arklab.gallery.widget.LivePhotoView` |

## 预览改为 PreviewItem

`PreviewPhotoDialog` 只接受 `PreviewItem` / 路径 / Uri / 资源 id。

业务附件请先映射：

```java
new PreviewPhotoDialog(context, PreviewItemMapper.from(attachments), position).show();
```

`PreviewInfoBean` 持有 `PreviewItem`，不再持有 `AttachmentBean`。

## WebView SPI

宿主信息改为：

```java
WebViewHostInfo.install(provider);
```

`Config` 不再提供 `WebViewHostInfoProvider` getter/setter。

扫码 Bridge 可选：接入 `core-scan` 后由模块自动注册；未接入时 `Scan.start` 返回明确错误。

打开 http(s) 二维码：默认系统浏览器；接入 `core-webview` 后自动改为内置页。全局识码配置走 `QrCodeConfig.setGlobal(...)`。

## 已删除的增强壳

本轮删除，不保留空壳：

- `MediaWebViewActivity` / `MediaWebChromeClient`
- `GnssWebViewActivity` / `WebViewGnssLocationEngine`

后续如需再以 `core-webview-media`、`core-webview-gnss` 插件模块加回。`WebViewActivity` 仍保留 `createWebChromeClient()` / `createLocationHelper()` / `registerBridgePlugins()`。

## 接入示例（不走 common）

```gradle
implementation 'io.coderf.arklab.core:base:3.0.0'
implementation 'io.coderf.arklab.core:webview:1.0.0'
implementation 'io.coderf.arklab.core:gallery:1.0.0'
implementation 'io.coderf.arklab.core:video:1.0.0'
// 需要相机扫码时再加
implementation 'io.coderf.arklab.core:scan:1.0.0'
```

能力模块通过 ContentProvider 自动注册打开回调，宿主无需额外 `install`。未接入对应模块时，Banner / 附件预览 / 播视频会给出明确失败提示。
