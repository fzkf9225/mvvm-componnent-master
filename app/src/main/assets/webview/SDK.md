# ArkBridge H5 SDK（示例）

> 路径：`app/src/main/assets/webview/sdk/ark-bridge.js`  
> 无构建、可复制；**暂不发布 npm**。API 稳定后可原样抽成独立包。  
> 对齐 Native：`core-base` Cordova-lite Bridge（含 **keepCallback**）。

## 三通道

| 通道 | H5 API | Native | 适用 |
|------|--------|--------|------|
| 单次 | `ArkBridge.call` | `execute` → 一次 `onResult`（keep=false） | getInfo、扫码、单次定位 |
| 流式 | `ArkBridge.watch` | 多次 `onResult` 且 **`keepCallback: true`** | 持续定位、下载进度 |
| 广播 | `ArkBridge.on` | `notifyEvent` → `onEvent` | authExpired 等无发起方事件 |

**分工**：有 H5 发起方的连续结果用 `watch` / keepCallback；系统广播用 `on`。不要用 `onEvent` 冒充 watch。

成功判断：`response.code === '200'`（或 `ArkBridge.isOk(res)`）。

## 快速接入

```html
<script src="sdk/ark-bridge.js"></script>
<script>
  ArkBridge.config({ bridgeName: 'ArkWebView' }); // 与 WebViewConfig.jsBridgeName 一致

  ArkBridge.ready().then(function () {
    return ArkBridge.app.getInfo();
  }).then(function (res) {
    console.log(res.data);
  });

  // 持续定位
  var w = ArkBridge.location.watch({ minTimeMs: 1000 }, function (res) {
    console.log(res.data, res.keepCallback);
  });
  // 停止
  w.cancel();
  ArkBridge.location.clearWatch(w.callbackId);

  // 广播
  ArkBridge.on('authExpired', function (data) { /* ... */ });
</script>
```

Demo 页：[hybrid_demo.html](./hybrid_demo.html)。

## API 摘要

| API | 说明 |
|-----|------|
| `config({ bridgeName, timeoutMs })` | 桥名默认 `ArkWebView` |
| `isAvailable` / `ready` / `ping` | 探测注入 |
| `parse` / `isOk` | 信封工具 |
| `call(service, action, args?)` | Promise，**仅一次终态** |
| `execSync(...)` | 仅同步调试 |
| `watch(service, action, args, onData, options?)` | 返回 `{ callbackId, cancel }`；`options.clearAction` 用于 cancel |
| `on` / `off` / `once` | 仅 `onEvent` |
| `register(name, apiMap)` | H5 侧业务门面（≠ Native `BridgePlugin`） |

内置门面：`app` / `device` / `network` / `env` / `user` / `ui`（含 **`setToolbar`**）/ `scan` / `location` / **`storage`**。

### UI.setToolbar

写入 Native [ToolbarConfig]，经 `ToolbarConfigApplier` 刷新（与 ToolbarPreview Demo 同路径）；菜单 more 图标随标题色着色。

```javascript
await ArkBridge.ui.setToolbar({
  title: '页面标题',
  showBackButton: true,
  titleTextSizeSp: 18,
  titleBold: true,
  titleGravity: 'center', // center | start | end
  bgColor: 'theme',          // 语义：theme | surface | onPrimary | onSurface
  textColor: 'onPrimary',    // 也可 #RRGGBB
  backIconColor: 'onPrimary', // 仅着色，不能换 drawable
  statusBarColor: 'theme',
  statusBarIconsLight: true,
  elevationDp: 2
});
```

**不支持：** 更换返回图标资源（`backIconRes`）、字体 `@FontRes`。

### Storage（MMKV）

```javascript
// 明文；实际 key = h5.demo.flag
await ArkBridge.storage.set({ key: 'demo.flag', value: '1', type: 'string' });
await ArkBridge.storage.get({ key: 'demo.flag', type: 'string' });
await ArkBridge.storage.contains({ key: 'demo.flag' });
await ArkBridge.storage.remove({ key: 'demo.flag' });

// 加密库（勿存 App token，用 user.getToken）
await ArkBridge.storage.set({ key: 'draft', value: 'x', secure: true });

// 仅清 h5.* 前缀键，不是 MMKV clearAll
await ArkBridge.storage.clear({ secure: false });
```

类型：`string` | `number` | `boolean`。Room 第一版不提供。

## Native 插件对照

- H5 `register`：只是 JS 别名。  
- Native 扩展：子类 `WebViewActivity.registerBridgePlugins`，实现 `BridgePlugin`，流式结果用 `ctx.success(data, true)`。  
- 详见 [core-webview/WEBVIEW.md](../../../../core-webview/WEBVIEW.md)。

## Vue / React 示意

把 `ark-bridge.js` 拷进静态资源或 `public/`，在入口 `import` / `<script>` 一次；业务里只调 `window.ArkBridge`。不要把 `call` 的 Promise 当成 Observable；流式请用 `watch`。

## 后续拆 npm

保持本文件 API 不变即可搬出；版本与 `core-base` Bridge 协议（信封字段 `keepCallback`）一起发版说明。
