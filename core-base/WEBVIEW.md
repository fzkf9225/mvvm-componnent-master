# WebView 架构说明（Cordova-lite Bridge）

> **模块：** `io.coderf.arklab.core:base` · 包名 `io.coderf.arklab.common.webview.**`  
> **Demo：** `app` 模块 `WebViewBasicDemoActivity` / `WebViewHybridDemoActivity` + `assets/webview/`

本文描述本轮 WebView **架构调整**：统一 JSBridge、插件化、Activity 瘦身、菜单分享扩展与日志。加载协议（网络 / assets / 沙盒）沿用既有能力，**不含 H5 热更新管道**。

---

## 1. 本轮改了什么

| 方向 | 说明 |
|------|------|
| Bridge 模型 | 取消扁平 `@JavascriptInterface` 堆叠；统一 `execute(service, action, callbackId, argsJson)`（Cordova-lite） |
| 响应信封 | 对齐 `BaseResponse`：`code` / `message` / `data`，并带 `service` / `action` / `callbackId` / **`keepCallback`** |
| 三通道 | 单次 `onResult` · **keepCallback 流** · `onEvent` 广播（分工见 §3.2a） |
| 插件化 | `BridgePlugin` + `BridgePluginHub`；内置 App / Device / Network / User / Env / UI / Scan / Location（含 watch） |
| H5 SDK | assets 示例 [ArkBridge](../app/src/main/assets/webview/sdk/ark-bridge.js)，说明见 [SDK.md](../app/src/main/assets/webview/SDK.md) |
| Activity 瘦身 | `WebViewViewModel` 持状态；`WebViewBridgeCoordinator` / `WebViewMenuCoordinator` 持能力 |
| 可扩展 | `registerBridgePlugins`、`WebViewHostInfoProvider`、`OnWebViewShareAction`、`jsBridgeName` |
| 破坏性 | **无**旧扁平 Bridge API 兼容层；H5 / 业务请按本文迁移 |

**未改 / 未做：**

- `WebViewHelper` + `WebViewConfig` 启动方式不变  
- 增强壳：`MediaWebViewActivity`（`core-media` 选图）/ `GnssWebViewActivity`（`core-gnss` 定位）；无融合壳  

- 沙盒仅支持 **加载** 私有目录文件（`local://` 等），**无**下载解压 / 版本比对 / 回滚

---

## 2. 结构总览

```
common/
├── activity/WebViewActivity.kt          # 容器：接线 + BridgeHost + 生命周期
├── viewmodel/WebViewViewModel.kt        # config / 原 URL / 错误页 / pendingId
├── widget/customview/ConfigurableWebView.java
├── helper/WebViewLocalUrlResolver.java  # URL → 可 load 地址
├── helper/StoragePathHandler.java       # files / external 静态资源
└── webview/
    ├── WebViewConfig.kt / WebViewHelper.kt
    ├── bridge/
    │   ├── WebViewJsBridge.kt           # 唯一注入面：execute / ping
    │   ├── BridgePluginHub.kt           # 注册与分发
    │   ├── BridgePlugin.kt / BridgeHost.kt / BridgeCallbackContext.kt
    │   ├── BridgeResponse.kt / BridgeCodes.kt
    │   ├── WebViewBridgeCoordinator.kt
    │   ├── plugin/*BridgePlugin.kt      # 内置插件
    │   ├── spi/WebViewHostInfoProvider.kt
    │   └── info/WebViewHostInfo.kt
    ├── menu/                            # 底部菜单 / 分享回调
    └── error/WebViewErrorPages.kt
```

### 调用链

```mermaid
sequenceDiagram
    participant H5
    participant JsBridge as WebViewJsBridge
    participant Hub as BridgePluginHub
    participant Plugin as BridgePlugin
    participant Host as BridgeHost

    H5->>JsBridge: execute(service, action, callbackId, args)
    JsBridge->>Hub: dispatch
    Hub->>Plugin: execute(action, args, ctx)
    alt 同步
        Plugin-->>Hub: ctx.success / error
        Hub-->>H5: 返回信封 JSON
    else 异步单次
        Plugin->>Host: 扫码 / 登录 / getOnce…
        Hub-->>H5: pending 信封
        Host->>Hub: completeSuccess keep=false
        Hub-->>H5: onResult 一次
    else keepCallback流
        Plugin->>Host: Location.watch…
        Hub-->>H5: pending 信封
        loop 点位
            Host->>Hub: completeSuccess keep=true
            Hub-->>H5: onResult
        end
        Host->>Hub: complete keep=false
        Hub-->>H5: onResult 结束
    end
```

---

## 3. JSBridge（H5 ↔ Native）

### 3.1 注入与开关

| 项 | 说明 |
|----|------|
| 开关 | `WebViewConfig.setEnableJsBridge(true)`（默认关闭） |
| 全局名 | `setJsBridgeName(...)`，默认 **`ArkWebView`**（`WebViewJsBridge.DEFAULT_BRIDGE_NAME`） |
| 注入方法 | 仅 `execute` / `ping`，勿再往 Bridge 类堆扁平方法 |
| 回调容器 | 页加载完成后注入 `window.__arkBridge.onResult` / `onEvent` |

### 3.2 H5 调用

```javascript
// 同步
var raw = ArkWebView.execute('App', 'getInfo', '', '{}');
var res = JSON.parse(raw); // res.code === '200'

// 异步（扫码 / 登录 / 定位等）
window.__arkBridge = {
  onResult: function (callbackId, response) { /* 最终结果 */ },
  onEvent: function (event, data) { /* 如 authExpired */ }
};
ArkWebView.execute('Scan', 'start', 'cb-1', '{}');
// 同步返回体含 pending；最终结果走 onResult

ArkWebView.ping(); // { code: "200", data: "pong" }
```

全局对象名须与 `jsBridgeName` 一致。推荐业务使用 H5 SDK（见 §3.8），勿手写解析。

### 3.2a 三通道：call / keepCallback / onEvent

| 通道 | Native | H5（ArkBridge） | 适用 |
|------|--------|-----------------|------|
| 单次 | `success` / `completeSuccess`（keep=false） | `call` → Promise | getInfo、Scan、getOnce |
| **流式** | `success(data, true)` / `completeSuccess(..., keep=true)` | `watch` + `cancel` | 持续定位、进度 |
| **广播** | `notifyEvent` | `on` / `off` | authExpired 等无发起方 |

对齐 Cordova：`PluginResult.setKeepCallback(true)` ↔ 信封字段 **`keepCallback: true`**；为 true 时 Hub **不**从 pending 移除，可再次 `onResult`。

插件流式示例：

```kotlin
ctx.setPending()
// 每次进度 / 点位
ctx.success(payload, keepCallback = true)
// 结束
ctx.success(finalPayload, keepCallback = false)
// 或 ctx.error(code, message)
```

### 3.3 响应信封与结果码

成功判断：**`response.code === '200'`**（字符串）。流式中间帧额外带 **`keepCallback: true`**。

| code | 含义 |
|------|------|
| `200` | 成功 |
| `30001` | 未知 service |
| `30002` | 未知 action |
| `30003` | 参数非法 |
| `30004` | 未登录 / 需鉴权 |
| `30005` | 权限不足 |
| `30006` | 用户取消 |
| `30099` | 内部错误 |

异步挂起时，`execute` 的同步返回为 **pending** 信封；后续由 Native 注入 `__arkBridge.onResult`。

### 3.4 内置插件（service → action）

| Service | Actions | 备注 |
|---------|---------|------|
| `App` | `getInfo` | 应用 / 版本 / 语言 / 主题等 |
| `Device` | `getInfo`, `getSafeArea`, `vibrate` | |
| `Network` | `getInfo` | 连通性 / 类型 |
| `Env` | `getInfo` | 依赖 SPI 环境 JSON |
| `User` | `getInfo`, `isLogin`, `getToken`, `getRefreshToken`, `goLogin`, `requestLogin` | `requestLogin` 需 `callbackId`；登录走宿主鉴权 |
| `UI` | `toast`, `setTitle`, **`setToolbar`**, `close`, `copyText`, `openExternal`, `openAppSettings`, `share` | setToolbar → `ToolbarConfig` + Applier（同 Preview Demo）；菜单 more 随标题色；色可用 `theme`/`surface`/hex；**不能**换返回图标 drawable |
| `Scan` | `start` | 异步，须 `callbackId` |
| `Location` | `getOnce`, **`watch`**, **`clearWatch`** | watch 用 keepCallback；`LocationManager`，不依赖 core-gnss |
| `Storage` | `set`, `get`, `remove`, `contains`, `clear` | MMKV；强制 `h5.` 前缀；`secure` 可选；`clear` 只清前缀键；**无 Room** |

注册时机：`WebViewBridgeCoordinator.attach` → `BuiltinBridgePlugins.registerDefaults`，再调业务 `registerBridgePlugins`。

### 3.5 自定义插件

```kotlin
class OrderBridgePlugin : BridgePlugin {
    override fun serviceName(): String = "Order"
    override fun execute(action: String, args: JSONObject, ctx: BridgeCallbackContext): Boolean {
        when (action) {
            "getDetail" -> { ctx.success(/* ... */); return true }
            "submit" -> {
                if (!ctx.hasCallbackId()) {
                    ctx.error(BridgeCodes.INVALID_ARGS, "callbackId required")
                    return true
                }
                ctx.setPending()
                // 异步结束后：ctx.success / ctx.error，或 hub.completeSuccess(...)
                return true
            }
            else -> return false
        }
    }
}

// WebViewActivity 子类
override fun registerBridgePlugins(hub: BridgePluginHub) {
    hub.register(OrderBridgePlugin())
}
```

### 3.6 SPI：用户 / 环境信息

```kotlin
Config.setWebViewHostInfoProvider(object : WebViewHostInfoProvider {
    override fun getUserInfoJson(): JSONObject? = ...
    override fun getEnvInfoJson(): JSONObject? = ...
    override fun getRefreshToken(): String? = ...
})
```

Demo 参考：`app/.../webview/DemoWebViewHostInfoProvider.kt`。

### 3.7 日志（`LogUtil`）

| Tag | 内容 |
|-----|------|
| `WebViewJsBridge` | 入站 `execute`（args 截断约 200 字符） |
| `BridgePluginHub` | 空参 / 未知 service·action、异常、`sync`/`pending`、`onResult keep=`、`onEvent` |

不打印完整业务 `data`，避免刷屏与敏感信息泄露。

### 3.8 H5 示例 SDK（ArkBridge）

| 项 | 说明 |
|----|------|
| 文件 | [app/src/main/assets/webview/sdk/ark-bridge.js](../app/src/main/assets/webview/sdk/ark-bridge.js) |
| 接入说明 | [app/src/main/assets/webview/SDK.md](../app/src/main/assets/webview/SDK.md) |
| Demo | [hybrid_demo.html](../app/src/main/assets/webview/hybrid_demo.html) |
| 能力 | `call` / `watch` / `on` / `register` + 内置门面 |
| npm | **暂不发布**；协议稳定后再抽包 |

---

## 4. Activity 瘦身

| 组件 | 职责 |
|------|------|
| `WebViewViewModel` | `WebViewConfig`、原加载 URL、错误页状态、login/scan/**watch** 的 pending callbackId |
| `WebViewBridgeCoordinator` | Hub 创建与注入、扫码/登录回传、`authExpired` 事件 |
| `WebViewMenuCoordinator` | 刷新 / 浏览器打开 / 复制链接 / 分享 |
| `WebViewActivity` | WebView 装配、实现 `BridgeHost`、Launcher、对话框、生命周期 |

子类仍可覆盖：`registerBridgePlugins`、`createWebChromeClient`、`buildWebViewMenuActions`、鉴权相关钩子等。  
兼容 getter：`jsBridge` / `bridgePluginHub` 转发至 Coordinator。

### 菜单分享跨 Activity

`OnWebViewShareAction` **不能**直接进 `Intent` Bundle。`WebViewConfig.toBundle()` 用 UUID token 暂存进程内 `ConcurrentHashMap`，对端 `fromBundle()` **一次性取出**。同进程内启动可用；进程被杀后 token 失效属预期。同 Activity 内可直接 `config.setMenuShareAction(...)`。

---

## 5. 页面加载类型（既有能力）

`WebViewUrlTypeEnum`：

| 类型 | 行为 |
|------|------|
| `INTERNET` | 直接 http(s) |
| `ASSETS` | APK assets → `https://{domain}/assets/...` |
| `AUTO` | http(s) 走网络，否则按 assets / 本地协议智能解析 |
| `LOCAL` | 应用私有存储等，见下 |

### 本地协议（「沙盒」）

| 协议 | 目录 |
|------|------|
| `local://相对路径` | `context.getFilesDir()` |
| `external://相对路径` | `getExternalFilesDir(null)` |
| `download://相对路径` | 系统下载目录（解析层支持；AssetLoader 是否挂载 `/download/` 以 `ConfigurableWebView` 实现为准） |

本地页经 `WebViewAssetLoader` 映射为 **`https://{domain}/...` 虚拟源**，便于安全上下文与定位等 API。

**说明：** 沙盒 = **能加载** 已写入私有目录的 HTML/文件；框架 **不提供** H5 包下载、解压、版本管理。业务自行落盘后再 `local://` 打开即可。

---

## 6. 启动与扩展

### 启动

```kotlin
val config = WebViewConfig.create("webview/hybrid_demo.html")
    .setUrlType(WebViewUrlTypeEnum.ASSETS)
    .setDomain("io.coderf.arklab.demo")
    .setEnableJsBridge(true)
    .setTitle("Bridge Demo")

WebViewHelper.show(context, config)
// 需 Media 选文件 / 拍照：
// WebViewHelper.show(context, config, MediaWebViewActivity::class.java)
// 需 GNSS（GpsStarter）定位：
// WebViewHelper.show(context, config, GnssWebViewActivity::class.java)
```

### 扩展点速查

| 诉求 | 做法 |
|------|------|
| 业务 Bridge | 子类 `registerBridgePlugins` |
| 选文件 / 拍照 | `MediaWebViewActivity`（core-media） |
| GNSS 定位 | `GnssWebViewActivity`（core-gnss；复用 Location Bridge） |
| 用户 / Env JSON | `WebViewHostInfoProvider` |
| 自定义分享 | `WebViewConfig.setMenuShareAction` |
| 改注入名 | `setJsBridgeName`（H5 同步改全局名） |

---

## 7. 迁移注意（破坏性）

1. **旧扁平 JS API 已移除**，勿再调用历史 `getToken()` 一类直接挂在 Bridge 上的方法；改为 `execute('User','getToken',…)`。  
2. 成功码为字符串 **`"200"`**，与业务 HTTP 码习惯一致，但类型是 String。  
3. 异步 API 必须传非空 `callbackId`，并实现 `__arkBridge.onResult`。  
4. `goLogin` vs `requestLogin`：前者偏「跳转登录」；后者挂起等待结果再 `onResult`（详见插件实现）。  
5. 发版前请同步更新业务工程依赖与 H5 联调页（Demo：`assets/webview/hybrid_demo.html`）。

---

## 8. Demo 入口

| 项 | 位置 |
|----|------|
| 基础能力 | `WebViewBasicDemoActivity` · UseCase `WEB_VIEW_BASIC` |
| 媒体增强 | `WebViewHybridDemoActivity` · `WEB_VIEW_HYBRID`（`MediaWebViewActivity`） |
| GNSS 增强 | `WebViewGnssDemoActivity` · `WEB_VIEW_GNSS`（`GnssWebViewActivity`） |
| Bridge 演示页 | `app/src/main/assets/webview/hybrid_demo.html` |
| 沙盒演示页 | `sandbox_page.html`（启动时拷到 `files/webview/`） |
| SPI Demo | `DemoWebViewHostInfoProvider` |

---

## 9. 发版清单（维护者）

### 2.6.0

- 填写 / 提升 `core-base` 版本号，并更新本页文首版本与下方坐标  
- [core-base/README.md](./README.md) 增加对应版本小节（可摘要本文 §1：含 **keepCallback** / Location.watch / H5 SDK）  
- [UPGRADE.md](../UPGRADE.md) 增加迁移条目（破坏性 Bridge + keepCallback + 链接本文 / SDK.md）  
- 确认 `MediaWebViewActivity` / `GnssWebViewActivity` 随 media / gnss 发版  
- Demo 工程依赖钉到新版本，跑一遍 Basic / Hybrid / GNSS：`call` / `Location.watch` / 选图 / `authExpired` 监听

```gradle
// 发布后取消注释并填入实际版本
// implementation 'io.coderf.arklab.core:base:2.6.0'
```
