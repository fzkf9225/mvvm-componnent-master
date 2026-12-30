# 升级与迁移说明

> **当前主干（以各模块 `build.gradle` 发布号为准）：**  
> **common `5.0.0`** · **core-base `4.0.0`** · **core-video `1.0.0`** · **core-scan `1.0.0`** · **core-gallery `1.0.0`** · **core-webview `1.0.0`** · **core-network `2.5.0`** · **core-db `2.1.2`** · **core-ui `1.4.0`** · **core-utils `1.3.0`** · **core-log `1.3.0`** · **core-autosize `1.1.0`** · **room-processor `1.2.0`** · **core-mqtt `2.0.0`** · **core-ws `2.0.0`** · **core-form `5.0.0`** · **core-media `5.0.0`** · **core-speak `1.1.5`** · **core-gnss `4.2.0`** · **annotation `3.3.2`**
>
> **本轮重点：** `core-mqtt` / `core-ws` 升 `2.0.0`（真协程 + Flow，删除 Listener）。详见 [§0.0h](#00h-core-mqtt-200-preview-真协程迁移)、[§0.0i](#00i-core-ws-200-真协程迁移)、[core-mqtt README](./core-mqtt/README.md) 与 [core-ws README](./core-ws/README.md)。  
> **上一轮重点：** core-form / core-media 5.0.0 破坏性迁移。详见 [§0.0g](#00g-core-form--core-media-500-uistate-迁移)、[core-form README](./core-form/README.md#500-迁移说明) 与 [core-media README](./core-media/README.md#500-迁移说明)。上一轮单一 `uiState` 驱动见 [§0.0f](#00f-本轮-base-400--ui-140-单一-uistate) 与 [MIGRATION-4.0.0.md](./MIGRATION-4.0.0.md)。
> **上一轮：** 扫码 / 视频 / 大图预览 / WebView 从 `core-base` 拆成独立模块。详见 [§0.0e](#00e-本轮-base-300-能力模块拆分) 与 [MIGRATION-3.0.0.md](./MIGRATION-3.0.0.md)。
> **上一轮：** WebView JsBridge 插件化（base 2.6.0）；`RequestHeaderProvider` + `TokenRefresher` 收口（network 2.2.0）。详见 [§0.0d](#00d-本轮-base-260--network-220--db-211--form-3102--media-422--gnss-414--utils-126--speak-114)。  
> **更早一轮：** MMKV Secure；Host 错误 UI 改 `Channel<AppError>`；网络写操作 `allowTransientRetry`。见 [§0.0c](#00c-本轮-base-250--network--db-210--form-3101--media--gnss--mqtt--ws)。  
> **更早一轮：** `awaitSuccess` / Form `chooseType` / 半屏 `SHEET` / ApiRetrofit 去内置验签，见 [§0.0b](#00b-上一轮-base-240--network-208--db-205--form-310--media-42--speak-113)。  
> **core-autosize `1.1.0`：** 见 [§0.0a](#00a-core-autosize-110)。  
> **core-base `2.2.0` ViewBinding 双轨：** 见 [§0.0](#00-core-base-220viewbinding-双轨兼容增补)。  
> **2.0.0 请求契约：** 见 [**MIGRATION-2.0.0.md**](./MIGRATION-2.0.0.md)。  
> 用法速查：[QuickStart.md](./QuickStart.md)；模块职责：[MODULES.md](./MODULES.md)。

---

## 0.0h core-mqtt `2.0.0` 真协程迁移

破坏性主版本。无回调过渡 API。`1.6.4` 仍可解析，仅作回滚兜底。

| 旧 | 新 |
|----|----|
| `connect(config, listener)` | `suspend connect(config): MqttConnectResult` + collect `connectionState` |
| `MqttListener.onMessage` | collect `messages` / `textMessages` |
| `PresenceClient.connect(info, listener)` | `suspend PresenceClient.connect(info)` |

```gradle
implementation 'io.coderf.arklab.mqtt:mqtt:2.0.0'
```

---

## 0.0i core-ws `2.0.0` 真协程迁移

破坏性主版本。无回调过渡 API。`1.0.3` 仍可解析，仅作回滚兜底。

| 旧 | 新 |
|----|----|
| `connect(config, listener)` | `suspend connect(config): WsConnectResult` + collect `connectionState` |
| `WsListener.onMessage` | collect `messages` / `textMessages` |
| `send(..., callback)` | `suspend send(...): WsSendResult` |
| `PresenceClient.connect(info, listener)` | `suspend PresenceClient.connect(info)` |
| `widget.WsReconnectDialog` | `ui.WsReconnectDialog`，collect `Reconnecting` |

```gradle
implementation 'io.coderf.arklab.ws:ws:2.0.0'
```

---

## 0.0g core-form / core-media `5.0.0` UiState 迁移

这两个模块进行破坏性主版本升级；其他模块版本不变。

| 模块 | 版本 | 变更 |
|---|---:|---|
| core-media | **5.0.0** | 媒体会话内置 `MediaViewModel`；结果统一经 `MediaUiState` 发布和消费，移除旧结果 LiveData/Flow 协议 |
| core-form | **5.0.0** | 自动上传状态迁入 `FormMediaUploadViewModel.uiState`；移除上传状态 LiveData 与 `RequestUi` 绑定 |

```gradle
implementation 'io.coderf.arklab.media:media:5.0.0'
implementation 'io.coderf.arklab.ui:ui:5.0.0'
```

按模块分别迁移：[core-media README](./core-media/README.md#500-迁移说明)、[core-form README](./core-form/README.md#500-迁移说明)。

---

## 0.0f 本轮 base `4.0.0` / ui `1.4.0` 单一 uiState

破坏性：页面主路径不再 `observe` 业务 LiveData，不再 bind `NetworkRequestUiHost`。ViewModel 不持有 Application / Context，不执行 `startActivity`。Loading / Toast / 错误 / 登录跳转写入 `ScreenChrome`，由宿主 collect `uiState` 后渲染。`RequestOptions` 与 `launchRequest` / `awaitSuccess` 语义不变。分页 `PagingData` 仍走 `dataFlow`。

| 模块 | 版本 | 要点 |
|------|------|------|
| core-ui | **1.4.0** | `ScreenChrome` / `ScreenUiState` / `ContentState` / `EmptyUiState` |
| core-base | **4.0.0** | `BaseViewModel<S>` + 宿主 collect / chrome 渲染；删除 Host 双通道 |

```gradle
implementation 'io.coderf.arklab.core:ui:1.4.0'
implementation 'io.coderf.arklab.core:base:4.0.0'
```

旧写法对照：

| 旧 | 新 |
|----|----|
| `observe(LiveData)` | `render(state)` |
| `networkRequestUiHost` | `uiState.chrome` |
| VM `startActivity` | `chrome.route`，宿主执行 |
| `UiState<T>` 四态 | 页面状态里的 `ContentState` 字段 |
| `RxView.setOnClickListener` | `ClickView.setOnClickListener` |
| `RxMenuView.setOnMenuItemClickListener` | `MenuClickView.setOnMenuItemClickListener` |
| Rx `Consumer` | `androidx.core.util.Consumer` |
| Rx `Disposable`（防抖返回值） | `ClickDisposable` |

完整对照见 [MIGRATION-4.0.0.md](./MIGRATION-4.0.0.md)。Rx 轨源码与示例见 [mvvm-rx-demo](https://github.com/fzkf9225/mvvm-rx-demo)。

## 0.0e 本轮 base `3.0.0` 能力模块拆分

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **3.0.0** | 扫码 / 视频 / 预览 / WebView 源码与 GSY、ZXing、webkit 依赖迁出；只保留打开回调 SPI。**破坏性** |
| core-video | **1.0.0** | 播放器与 GSY；`VideoPlayerActivity` |
| core-scan | **1.0.0** | 扫码与 ZXing；`CaptureActivity` |
| core-gallery | **1.0.0** | 大图预览；入参改为 `PreviewItem` |
| core-webview | **1.0.0** | 容器与 JsBridge；`WebViewActivity` |
| common | **5.0.0** | facade 聚合四个新模块，供 Demo / 旧入口 |
| core-form | **4.0.0** | 显式依赖 gallery + video |
| core-media | **4.3.0** | 删除 WebView 选图增强壳；显式依赖 gallery |
| core-gnss | **4.2.0** | 删除 WebView GNSS 增强壳；不再依赖 core-base |

```gradle
implementation 'io.coderf.arklab.core:base:3.0.0'
implementation 'io.coderf.arklab.core:video:1.0.0'
implementation 'io.coderf.arklab.core:scan:1.0.0'     // 需要相机扫码时
implementation 'io.coderf.arklab.core:gallery:1.0.0'
implementation 'io.coderf.arklab.core:webview:1.0.0'
// 或继续走 facade：
implementation 'io.coderf.arklab.common:common:5.0.0'
```

迁移对照（包名、预览 `PreviewItem`、`WebViewHostInfo.install`、已删除增强壳）见 [MIGRATION-3.0.0.md](./MIGRATION-3.0.0.md)。架构说明见 [core-webview/WEBVIEW.md](./core-webview/WEBVIEW.md)。

`core-base` **不会** `api` 透传新模块。不走 `common` 的工程需自行声明所需能力模块。能力模块通过 ContentProvider 自动注册打开回调。

---

## 0.0d 本轮 base `2.6.0` / network `2.2.0` / db `2.1.1` / form `3.10.2` / media `4.2.2` / gnss `4.1.4` / utils `1.2.6` / speak `1.1.5`

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **2.6.0** | **WebView JsBridge 插件化**（破坏性，见下）；MMKV Secure 增补（类型化读取 + key 查询）；清理历史过度兼容 API；`ToolbarConfig` 支持运行时 `ColorInt` 色值 |
| core-network | **2.2.0** | 新增 **`RequestHeaderProvider`**（运行时业务请求头）；**删除** `FlowRetryService` 及 `TokenRefresher` 旧兼容方法（破坏性） |
| core-db | **2.1.1** | 移除已废弃的 `RoomRequestOptions.noToast()`；小修 |
| core-form | **3.10.2** | WebView 增强壳迁往 `core-media`（删 `UiWebViewActivity`）；修复 `FormImageAndVideo` 视频 MIME 与选择回调 |
| core-media | **4.2.2** | 承接 `MediaWebViewActivity` / `MediaWebChromeClient`（JsBridge 增强）；视频压缩错误提示可读化；清理过时代码 |
| core-gnss | **4.1.4** | 承接 / 开放 `GnssWebViewActivity`（JsBridge 定位增强）；`api` 透传 `core-base` |
| core-utils | **1.2.6** | 清理已弃用的兼容方法 / 常量（`MD5Util` / `RSAUtils` / `DateUtil` 等） |
| core-speak | **1.1.5** | 基础优化；`api` 透传 `core-utils` |

```gradle
implementation 'io.coderf.arklab.core:base:2.6.0'
implementation 'io.coderf.arklab.core:network:2.2.0'
implementation 'io.coderf.arklab.core:db:2.1.1'
implementation 'io.coderf.arklab.core:utils:1.2.6'
implementation 'io.coderf.arklab.ui:ui:3.10.2'
implementation 'io.coderf.arklab.media:media:4.2.2'
implementation 'io.coderf.arklab.gnss:core-gnss:4.1.4'
implementation 'io.coderf.arklab.speak:speak:1.1.5' // 可选
```

### 1）WebView JsBridge 插件化（core-base `2.6.0`，破坏性）

WebView 取消扁平 `@JavascriptInterface` 堆叠，统一为 Cordova-lite 协议：`execute(service, action, callbackId, argsJson)` + `ping`，返回对齐 `BaseResponse` 的信封（`code` 为字符串 `"200"` 成功；含 `service` / `action` / `callbackId` / **`keepCallback`**）。完整架构、内置插件（App / Device / Network / Env / User / UI / Scan / Location / Storage）、SPI、Activity 瘦身与 H5 SDK 见 [core-webview/WEBVIEW.md](./core-webview/WEBVIEW.md)、[assets/webview/SDK.md](./app/src/main/assets/webview/SDK.md)。自 3.0.0 起 WebView 已迁到 `core-webview`；宿主信息改为 `WebViewHostInfo.install`；`MediaWebViewActivity` / `GnssWebViewActivity` 已删除。

| 项 | 说明 |
|----|------|
| 开关 | `WebViewConfig.setEnableJsBridge(true)`（默认关）；全局名 `setJsBridgeName(...)`，默认 `ArkWebView` |
| 三通道 | 单次 `onResult`；流式 `keepCallback: true`（如 `Location.watch` / `clearWatch`）；广播 `onEvent` |
| 自定义插件 | 子类覆盖 `registerBridgePlugins(hub)` 注册 `BridgePlugin` |
| 宿主信息 | `Config.setWebViewHostInfoProvider(...)` 提供 User / Env / refreshToken |
| 增强壳 | 选图 / 拍照 → `MediaWebViewActivity`（core-media）；GNSS → `GnssWebViewActivity`（core-gnss）；`WebViewHelper.show(context, config, XxxWebViewActivity::class.java)` |
| 保持不变 | `WebViewHelper` + `WebViewConfig` 启动入口；`WebViewActivity` 子类覆盖点 |

**迁移：**

1. **旧扁平 JS API 已移除**：H5 改为 `ArkWebView.execute('User','getToken',…)` 等；成功码判断用字符串 `"200"`。
2. 异步 API 必须传非空 `callbackId`，H5 需实现 `window.__arkBridge.onResult`；推荐直接用 `assets/webview/sdk/ark-bridge.js` 的 `call` / `watch` / `on`。
3. 业务增强 WebView（选图 / 定位）从 `core-form` 的 `UiWebViewActivity` 迁到 core-media `MediaWebViewActivity` / core-gnss `GnssWebViewActivity`。
4. 联调样例见 WEBVIEW.md §3 / §7 与 Demo（`WebViewBasicDemoActivity` / `WebViewHybridDemoActivity` / `WebViewGnssDemoActivity`）。

### 2）`RequestHeaderProvider` 与 `TokenRefresher` 收口（core-network `2.2.0`）

**新增 `RequestHeaderProvider`**：为每次请求动态提供与鉴权无关的业务头（渠道、灰度、地区等）。经 `ApiRetrofit.Builder.setHeaderProvider(...)` 挂载，每次请求回调 `provideHeaders(system)`。

```java
new ApiRetrofit.Builder(context)
    .setBaseUrl(url)
    .setHeader(Collections.singletonMap("X-Static", "v")) // 构建期静态头（不可变，勿放会变的值）
    .setHeaderProvider(system -> buildBizHeaders(system)) // 半静态 / 运行时可更新
    .setErrorService(errorService)                        // 鉴权 / 登录态动态头仍走 defaultRequestHeader
    .builder()
    .getApiService(ApiService.class);
```

- 合并优先级（低 → 高，同名 key 后者覆盖）：`setHeader` / `addHeader` → `RequestHeaderProvider` → `ErrorService.defaultRequestHeader`；请求上已有的 `@Header` / `@Headers` 不被覆盖。
- `setHeader` / `addHeader` 仅放**静态不变**的头；会变化或刷新的头（token 等）请用 `RequestHeaderProvider` / `ErrorService`，**勿混用**。

**破坏性清理：**

| 已删除 | 请改用 |
|--------|--------|
| `io.coderf.arklab.common.inter.FlowRetryService` | `TokenRefresher`（`shouldRefresh` / `refresh` / `isAuthFailure`） |
| `ApiRetrofit.Builder.setFlowRetryService` / `getFlowRetryService` | `setTokenRefresher` / `getTokenRefresher` |
| `TokenRefresher.shouldRetry` / `refreshToken` / `setMaxRetryCount` / `getMaxRetryCount` / `asFlowRetryService` | 仅实现 `shouldRefresh` / `refresh`（`isAuthFailure` 按需覆盖） |

### 3）历史过度兼容 API 清理（base `2.6.0` / db `2.1.1` / utils `1.2.6` / media `4.2.2`）

仅移除已 `@Deprecated` 的旧入口，升级后按编译报错替换即可：

| 模块 | 已删除 | 请改用 |
|------|--------|--------|
| core-base | `ToolbarConfig.setLightMode` / `isLightMode` | `setStatusBarIconsLight(Boolean)` + `applyStatusBar()` |
| core-base | `BadgeHelper.attach(View, int)` / `update(BadgeDrawable, int)` | `BadgeHelper.attach(View, int, BadgeConfig)` → `BadgeHandle.update(int)` |
| core-base | `ErrorService.getMainActivity()` | 宿主自行路由到主页 |
| core-base | `BannerView.DotPosition` | `BannerView.IndicatorPosition` |
| core-base | `VerificationCodeInputView.setInputFilters(InputFilter)` | `setCustomInputFilter(InputFilter)` |
| core-base | `ShapeBuilder.Soild(int)` / 旧 `Radius(4 参数)`（参数顺序有误） | `Solid(int)` / `RoundRadius(...)` |
| core-db | `RoomRequestOptions.noToast()`（2.1.0 已废弃） | `defaults()` / `silent()` |
| core-media | `ExifUtil.writeExifByFile` / `writeExifByUri` | `tryWriteCaptureMetadata(Context, Uri, CaptureMetadata)` |
| core-utils | `MD5Util.md5Encode` / `string2MD5` / `convertMD5` / `md5Decode` | `MD5Util.md5(String)` / `md5(byte[])` |
| core-utils | `RSAUtils.enCode` / `deCode` | `RSAUtils.encrypt` / `decrypt` |
| core-utils | `RSAUtilsHelper.generateRSAKeyPair()`（默认 1024） | `generateRSAKeyPair(int)`（建议 `RECOMMENDED_KEY_LENGTH` = 2048） |
| core-utils | `DateUtil.defaultDateTimeFormat` / `defaultDateFormat` / `defaultTimeFormat` / `defaultHourTimeFormat`（`ThreadLocal<SimpleDateFormat>`） | `DEFAULT_DATE_TIME_FORMATTER` / `DEFAULT_DATE_FORMATTER` / `DEFAULT_TIME_FORMATTER` / `DEFAULT_HOUR_TIME_FORMATTER` |
| core-utils | `IterableUtil.countMap(Iterable)` | `countMap(Iterator)` / `CollUtil.countMap` |
| core-utils | `ScreenUtil.getStatusHeight(Context)` | `getStatusBarHeight(Context)` |

**行为增补：**

- `core-base`：`ToolbarConfig` 新增运行时 `ColorInt` 色值 API：`setBgColorInt` / `setTextColorInt` / `setBackIconColorInt` / `setStatusBarColorInt` 及 `resolveBgColor` / `resolveTextColor` / `resolveBackIconColor` / `resolveStatusBarColor`（传 `null` 清除并回退资源色）；用于 H5 `UI.setToolbar` 等动态色场景。
- `core-base`：`MMKVHelper` Secure 增补 `containsKey` / `allKeys`、`containsSecureKey` / `allSecureKeys`、`getSecureBoolean` / `getSecureDouble` / `getSecureLong`；加密库与一次性迁移见 [§0.0c](#00c-本轮-base-250--network--db-210--form-3101--media--gnss--mqtt--ws)。
- `core-form`：`FormImageAndVideo` 默认 MIME 补齐 `video/*`，并改用 `setImageAndVideoSelectedListener`，修复混合选图 / 录像回调与计数异常。
- `core-media`：视频压缩失败 Toast 改用可读文案（超时 / 格式不支持等），技术细节仅写日志。
- `core-gnss`：`GnssWebViewActivity` 改为 `open`（可继承扩展），并 `api` 透传 `core-base`。

---

## 0.0c 本轮 base `2.5.0` / network · db `2.1.0` / form `3.10.1` / media · gnss · mqtt · ws

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **2.5.0** | **MMKV Secure**；Host 错误改为 **`Channel<AppError>`**（见下） |
| core-network | **2.1.0** | **`allowTransientRetry`**（写操作请传 `false`） |
| core-db | **2.1.0** | `RoomRequestOptions` 去掉无效的 toast / deliver 字段；协程错误 UI 仍走 ViewModel `RequestOptions` |
| core-form | **3.10.1** | 小修（跟随 base / media） |
| core-media | **4.2.1** | 小修 |
| core-gnss | **4.1.3** | 小修（权限 / 清单等） |
| core-mqtt | **1.6.4** | 小修 |
| core-ws | **1.0.3** | 小修 |

```gradle
implementation 'io.coderf.arklab.core:base:2.5.0'
implementation 'io.coderf.arklab.core:network:2.1.0'
implementation 'io.coderf.arklab.core:db:2.1.0'
implementation 'io.coderf.arklab.ui:ui:3.10.1'
implementation 'io.coderf.arklab.media:media:4.2.1'
implementation 'io.coderf.arklab.gnss:core-gnss:4.1.3'
implementation 'io.coderf.arklab.mqtt:mqtt:1.6.4'
implementation 'io.coderf.arklab.ws:ws:1.0.3'
```

### 1）MMKV Secure（core-base `2.5.0`）

`Config.init` 会调用 `MMKVHelper.initSecureStorage()`（Keystore 包装 cryptKey，mmapId=`ark_secure`）。

| API | 用途 |
|-----|------|
| `putSecure` / `getSecureString` / `getSecureParcelable` | 写读敏感数据（token、密码、UserInfo 等） |
| `removeSecureValueForKey` / `removeSecureValuesForKeys` | 清敏感 key |
| `migrateSensitiveStringsOnce` / `migrateSensitiveParcelableOnce` | 明文 → 加密库一次性迁移 |
| `markSecureMigrated` / `isSecureMigrated` | 迁移标记（明文库 flag） |

**业务侧必做：**

1. `Config.init` 之后调用一次业务自己的 `migrateSecureStorageOnce()`（Demo / serm：`UserAccountHelper.migrateSecureStorageOnce()`）。
2. Token / refresh / 账号密码 / UserInfo 等改为 `putSecure` / `getSecure*`；迁移完成后读路径**不要**再回落明文 `getString`。
3. **`isLogin` 不要强制要求 refreshToken**：服务端可不下发 refresh；Secure 缺省为 `null`（旧明文 `getString(key)` 缺省曾是 `""`），若仍把 refresh 当登录必要条件，会把已登录用户误判为未登录。

```kotlin
// Config.init(...) 之后
UserAccountHelper.migrateSecureStorageOnce()

// 敏感读写
MMKVHelper.getInstance().putSecure("TOKEN_DATA", token)
MMKVHelper.getInstance().getSecureString("TOKEN_DATA", null)
```

### 2）错误 UI：Host `Channel<AppError>`（core-base `2.5.0`）

`NetworkRequestUiHost` 错误不再用 SharedFlow 热播，改为有界 **`Channel<AppError>`** → `errorEvents`；页面经 `NetworkRequestUiBinder` 在 `STARTED` 时 collect，逐条 `RequestUi.showError`。

| 行为 | 说明 |
|------|------|
| 一次性事件 | 后台页不会「错过再补播」旧错误；回到前台只收后续新错误 |
| 单消费者 | 同一 Host 仅一名 Binder 认领错误（避免 Activity + Fragment 双 collect） |
| `AppError.Cancelled` | Host 直接丢弃，不进队列 |
| ViewModel `RequestOptions` | `deliverErrorToUi` / `showErrorToast` **仍有效**（错误展示策略在 VM 侧） |

一般业务页无需改代码；若曾自己 collect Host 错误流，请改绑 `NetworkRequestUiBinder` / `errorEvents`。

### 3）`allowTransientRetry`（core-network `2.1.0`）

`BaseNetworkRepository.request` / `NetworkPagingRepository.requestPage` 增加参数：

```kotlin
fun <T> request(
    enableAuthRetry: Boolean = true,
    retryPolicy: RetryPolicy? = null,
    timeoutMs: Long? = null,
    allowTransientRetry: Boolean = true, // 新增；默认 true 保持读接口可退避
    block: suspend () -> T
): Flow<RequestResult<T>>
```

- `retryPolicy != null` 时以显式策略为准；否则 `allowTransientRetry=true` → `RetryPolicy.Default`，`false` → `RetryPolicy.None`。
- **写操作（POST / PUT / PATCH / DELETE、提交、上传、设备指令等）请传 `allowTransientRetry = false`**，避免瞬时失败重试导致重复提交。
- 登录 / 验证码等已写 `retryPolicy = RetryPolicy.None` 的可不动。

```kotlin
// 读：默认即可
fun detail(id: String) = request { api.detail(id) }

// 写：关闭瞬时重试
fun save(body: Body) = request(allowTransientRetry = false) { api.save(body) }
```

### 4）Room 选项收口（core-db `2.1.0`）

`RoomRequestOptions` **删除**无效的 `deliverErrorToUi` / `showErrorToast` 及对应 Builder 方法；工厂 **`noToast()` 已删除**，请改用 `defaults()` / `silent()`。  
协程 Room 错误 UI 请继续用 ViewModel `launchRequest(RequestOptions…)`；Rx 栈错误仍由订阅方处理。

---

## 0.0b 上一轮 base `2.4.0` / network `2.0.8` / db `2.0.5` / form `3.10.0` / media `4.2.0` / speak `1.1.3`

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **2.4.0** | `RequestSession.awaitSuccess` / `awaitRequest`；`PhotoStackView` XML 可配；`PreviewPhotoDialog.setShowPageIndicator`；`BaseDaoBean` 忽略 `mCallbacks` |
| core-network | **2.0.8** | **删除**内置 `useDefaultSign` / `appId` / `appSecret`；验签改 `addInterceptor`；删 `DefaultNetworkRepository` |
| core-db | **2.0.5** | 约定对齐 await；无 API 破坏 |
| core-form | **3.10.0** | `app:chooseType`；自动上传 → `FormMediaUploadViewModel`；`FileApiService` 改 suspend；去掉 Form 侧 Rx |
| core-media | **4.2.0** | `MediaPickerTypeEnum.SHEET` + `AlbumSheet*`；PICK 剩余槽位；压缩带 `sendOriginal` |
| core-speak | **1.1.3** | `VoiceMessage` `ignoredColumns = mCallbacks` |

```gradle
implementation 'io.coderf.arklab.core:base:2.4.0'
implementation 'io.coderf.arklab.core:network:2.0.8'
implementation 'io.coderf.arklab.core:db:2.0.5'
implementation 'io.coderf.arklab.ui:ui:3.10.0'
implementation 'io.coderf.arklab.media:media:4.2.0'
implementation 'io.coderf.arklab.speak:speak:1.1.3' // 可选
```

**迁移注意：**

1. 曾用 `setUseDefaultSign(true)` → 业务自实现 `Interceptor` 挂到 `ApiRetrofit.Builder.addInterceptor`（Demo：`MockRequestSignInterceptor`）。
2. Form 上传：去掉 `setRequestUi` / `setFileApiService`；确保 `MediaUploadConfig` 已注入 `FileApiService`，调用 `bindLifecycle`。
3. 多步请求依赖结果：改用 `awaitSuccess`（`collectSuccess` 失败不短路）。
4. 半屏相册：`setChooseType(SHEET)` 或 Form `app:chooseType="sheet"`。

---

## 0.0a core-autosize `1.1.0`

| 项 | 说明 |
|----|------|
| 兼容 | 公开 API FQCN / 方法名保持；Java 调用方（`Config` / `DialogHostAdaptHelper` / Form）一般零改动 |
| 行为 | Manifest 设计尺寸同步生效；`AutoSizeCompat` 与 `AutoSize` 横屏规则一致；InitProvider 默认不打 log |
| 可选 | `AutoSizeConfig.getInstance().setUsePerActivityConfiguration(true)` — 默认关 |
| Kotlin | `AutoSizeConfig.configure { setExcludeFontScale(true) }` |
| 下游 | 将 `coreAutoSizeVersion` / catalog 升到 `1.1.0` 后回归横屏 / CustomAdapt / Dialog 即可 |

---

## 0.0 core-base `2.2.0`：ViewBinding 双轨（兼容增补）

**兼容性：** 不破坏既有 DataBinding 契约。`BaseActivity` / `BaseFragment` / `BaseStateful*` / `BaseRecyclerViewAdapter` / `BasePagingAdapter` 行为与签名保持；真 DataBinding 页（`<variable>` / `@{}`）**不要迁**。

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **2.2.0** | Host 抽层；`BaseVb*` ViewBinding 轨；SmartPaging 壳去 `<layout>`；双开 `dataBinding` + `viewBinding` |
| network / db | 无需为本特性抬版本 | 请求契约仍以 2.0 线为准 |

### 架构

```text
BaseHostActivity / Fragment / Adapter / SmartPaging
        ├── DataBinding 轨：BaseActivity / BaseFragment / Base*Adapter（布局保留 <layout>）
        └── ViewBinding 轨：BaseVbActivity / BaseVbFragment / BaseVb*Adapter（普通 XML + inflateBinding）
Toolbar：ActivityToolbarShell（双轨共用）
```

### 业务侧怎么用

1. **钉依赖** `io.coderf.arklab.core:base:2.2.0`（Maven 宿主建议显式声明）。
2. 模块 `buildFeatures { viewBinding = true }`（与 `dataBinding = true` 可并存）。
3. **空壳页**（无变量绑定）：改继承 `BaseVbActivity<VM, XxxBinding>` / `BaseVbFragment<…>`（泛型钉死 Binding；`ViewBindingUtil` 自动 inflate，一般不用再写方法）；布局去掉外层 `<layout>` / `<data>`，根节点保留 `xmlns`。
4. **真 DB 页**：继续 `BaseActivity` 等，零改动。
5. Adapter：空壳 item → `BaseVbRecyclerViewAdapter` / `BaseVbPagingAdapter`；带 `@{}` 的 item → 原 `BaseRecyclerViewAdapter` / `BasePagingAdapter`。
6. SmartPaging：`BaseSmartPagingFragment<VM, T>` 已无 Binding 泛型；`getRecyclerAdapter()` 返回 `BaseHostPagingAdapter`（DB/VB Adapter 均可）。

示例与包名见 [core-base/README.md §2.2.0](./core-base/README.md#220)。本仓库 Demo（`app` / `user`）已做空壳迁移对照。

### 注意

- 剥离 `<layout>` 时勿丢掉根节点 `xmlns:android` / `app` / `tools`。
- 自定义 View 若出现在 VB 布局中，其父类须在编译 classpath 上（本库已将 `gsyvideoplayer-java` 以 `api` 暴露，供 `ArkVideoPlayerView`）。
- **禁止**对已去掉 `<data variable>` 的 Binding 再调用 `binding.setXxx(...)`（那是 DB 生成方法）。

```gradle
implementation 'io.coderf.arklab.core:base:2.2.0'
```

---

## 0.1 core-utils `1.2.3`：`CoreExecutors` 统一 Runnable 线程池

**含破坏点（删除旧类）。** 新增 `io.coderf.arklab.core.utils.CoreExecutors`（静态门面，对齐 `CoreLogger`）：

| API | 用途 |
|-----|------|
| `io()` | 短时可并发 IO |
| `bounded()` | 可排队后台任务 |
| `serial()` | 有序写日志 / 写文件 |
| `cpu()` | 压缩等 CPU 投递 |
| `main()` | 回主线程 |

- **破坏点（utils）：** 删除 `ThreadExecutor` / `ThreadExecutorBounded`（含 `getInstance()`）。请改为 `CoreExecutors`。
- 已收敛：OSS / 图片压缩 / 视频压缩外层投递 / GNSS 写盘 / Form 富文本 / 画廊下载 → `CoreExecutors`；删除模块内嵌套池与 `ThreadExecutorVideo` / `GpsLoggerThreadExecutor`。
- `core-media` / `core-gnss` 现依赖 `core-utils`。
- **不变：** 网络 / Room 继续协程 `Dispatchers.IO`；Camera / WS / MQTT / MediaHelper `HandlerThread` / 视频压缩超时隔离线程不并入。

```java
// 旧
// ThreadExecutor.getInstance().execute(r);
// 新
CoreExecutors.io().execute(r);
// ThreadExecutorBounded.getInstance() → CoreExecutors.bounded()
```

---

## 0. MVVM 请求路径 2.0.0（破坏性 · 须同升）

**详细迁移请看 [MIGRATION-2.0.0.md](./MIGRATION-2.0.0.md)。** 本节为索引摘要。

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **2.0.0** | 无泛型 VM；`launchRequest` Flow 重载 + Session；`trackUiRequest` protected；Loading 仅返回取消 |
| core-network | **2.0.0** | 仓库无 UI；分页 `onAppError` 非空 → Host；Rx 保留 |
| core-db | **2.0.0** | 协程 Room 无 RequestUi；Rx Room 保留 |

```gradle
implementation 'io.coderf.arklab.core:base:2.0.0'
implementation 'io.coderf.arklab.core:network:2.0.0'
implementation 'io.coderf.arklab.core:db:2.0.0'
```

**必删：** `createRepository` / `ensureRepository` / `launchUiRequest` / `BaseViewModel<IR>`。  
**推荐：** `launchRequest(flow = { repo.xxx() }) { data -> … }`；多步用 Session + `awaitSuccess`（或 `collectSuccess`）。  
**禁止：** Session 内对 `RequestResult` 裸 collect；分页每页 `launchRequest`。

## 当前推荐 Maven 钉版本

业务工程建议**显式**声明下表（勿只升 `common` 指望传递依赖一定最新）：

```gradle
implementation 'io.coderf.arklab.common:common:4.8.1'
implementation 'io.coderf.arklab.core:base:2.6.0'
implementation 'io.coderf.arklab.core:network:2.2.0'
implementation 'io.coderf.arklab.core:db:2.1.1'
implementation 'io.coderf.arklab.core:ui:1.3.3'
implementation 'io.coderf.arklab.core:utils:1.2.6'
implementation 'io.coderf.arklab.core:log:1.3.0'
ksp 'io.coderf.arklab.room:room-processor:1.2.0'   // 使用 @RoomObservedEntity 时
// 按需：
implementation 'io.coderf.arklab.ui:ui:3.10.2'
implementation 'io.coderf.arklab.media:media:4.2.2'
implementation 'io.coderf.arklab.mqtt:mqtt:1.6.4'
implementation 'io.coderf.arklab.ws:ws:1.0.3'
implementation 'io.coderf.arklab.gnss:core-gnss:4.1.4'
implementation 'io.coderf.arklab.speak:speak:1.1.5'
```

工程依赖 `implementation project(':common')` 时随源码即可。

### core-form（原 commonui）

Gradle 模块由 `:commonui` 重命名为 `:core-form`；**包名与 Maven 坐标不变**（`io.coderf.arklab.ui:ui:3.10.2`）。勿与 `:core-ui`（`io.coderf.arklab.core:ui`）混淆。

```gradle
// 旧
implementation project(':commonui')
// 新
implementation project(':core-form')
// Maven 仍为：
implementation 'io.coderf.arklab.ui:ui:3.10.2'
```

### core-media（原 commonmedia）

Gradle 模块由 `:commonmedia` 重命名为 `:core-media`；**包名与 Maven 坐标不变**（`io.coderf.arklab.media:media:4.2.2`）。

```gradle
// 旧
implementation project(':commonmedia')
// 新
implementation project(':core-media')
// Maven 仍为：
implementation 'io.coderf.arklab.media:media:4.2.2'
```

### core-gnss `4.0.0` 包名与模块重命名（原 googlegps）

无旧坐标 / 包名兼容，请按下述同名替换：

```gradle
// 旧
implementation project(':googlegps')
implementation 'io.coderf.arklab.googlegps:googlegps:3.4.0'
// 新
implementation project(':core-gnss')
implementation 'io.coderf.arklab.gnss:core-gnss:4.1.4'
```

```text
import io.coderf.arklab.googlegps.*  →  import io.coderf.arklab.gnss.*
```

对外类名（`GpsStarter` / `GpsService` 等）保持未改。

| 模块 | 坐标 |
|------|------|
| common | `io.coderf.arklab.common:common:4.8.1` |
| core-base | `io.coderf.arklab.core:base:2.6.0` |
| core-network | `io.coderf.arklab.core:network:2.2.0` |
| core-db | `io.coderf.arklab.core:db:2.1.1` |
| core-ui | `io.coderf.arklab.core:ui:1.3.3` |
| core-utils | `io.coderf.arklab.core:utils:1.2.6` |
| core-log | `io.coderf.arklab.core:log:1.3.0` |
| core-autosize | `io.coderf.arklab.core:autosize:1.1.0` |
| room-processor | `io.coderf.arklab.room:room-processor:1.2.0` |
| core-mqtt | `io.coderf.arklab.mqtt:mqtt:1.6.4` |
| core-ws | `io.coderf.arklab.ws:ws:1.0.3` |
| core-form | `io.coderf.arklab.ui:ui:3.10.2`（原模块名 `commonui`；包名 / Maven 坐标不变） |
| core-media | `io.coderf.arklab.media:media:4.2.2`（原模块名 `commonmedia`；包名 / Maven 坐标不变） |
| core-speak | `io.coderf.arklab.speak:speak:1.1.5`（可选） |
| core-gnss | `io.coderf.arklab.gnss:core-gnss:4.1.4`（原 `googlegps`，包名 `io.coderf.arklab.gnss`，无旧坐标兼容） |
| annotation | `io.coderf.arklab.annotation:annotation:3.3.2` |

---

## 0.2 协程下载真内核：base `1.10.0`

**相对 1.9.0**：新增协程下载 / 更新执行路径；**不是**把 Rx `Observable` 包成 Flow。存量 `DownloadManager`（Rx）仍可用。

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **1.10.0** | `DownloadClient` 真内核；`UpdateManager` 迁 Kotlin 并委托 Client；Rx `DownloadManager` 冻结保留 |
| common | **4.8.0** | Facade 未强制抬版本时，业务请**显式**钉 `base:1.10.0` |

### 双栈对照

| | 1.9.0 及以前（仍可用） | 1.10.0 推荐 |
|--|------------------------|-------------|
| 入口 | `DownloadManager` / `UpdateManager`（Java + Rx） | `DownloadClient` + `UpdateManager`（内部协程） |
| 返回 | `Observable` / `Single` / `Disposable` | `Flow<DownloadEvent>` / `suspend` / `Job` |
| 写盘 | `DownloadObservable` | `DownloadWriter`（同一套断点 / 文件名规则） |
| 错误 UI | 业务自行 `subscribe` onError | ViewModel：`launchRequest` + `downloadResult().awaitSuccess()`；旁路自行 catch |
| APK 更新 | `UpdateManager.update` → Rx | 同 API 名，返回 **`Job`**（原 `Disposable`） |

### 业务侧接入（推荐）

```kotlin
// UI 在 launchRequest；Client 只下文件（对齐 network / db）
launchRequest(RequestOptions.noLoading()) {
    val file = DownloadClient.getInstance()
        .downloadResult(DownloadConfig.Builder(activity, url).build())
        .awaitSuccess()
    // 通常只需处理成功；进度看通知栏，或自行 collect DownloadEvent
}
```

```kotlin
// 需要全屏 Loading（可取消）时
launchRequest(RequestOptions.cancellable().copy(loadingMessage = "正在下载…")) {
    val file = DownloadClient.getInstance().downloadResult(config).awaitSuccess()
}
```

```kotlin
// 完全静默（后台 / 无 Host）：直接 await，自行 catch
DownloadClient.getInstance().downloadAwait(config)
```

```kotlin
// APK：对话框路径 API 不变；静默 update 若保存了返回值请改类型
val job = UpdateManager.getInstance().update(config)
// job.cancel()   // 原 Disposable.dispose()
```

### 兼容与注意

1. **不必立刻改**现有 `DownloadManager.download(...).subscribe(...)`；功能与断点行为保持。
2. **`UpdateManager`**：仅保留 `update(DownloadConfig)` / `checkUpdateInfo(UpdateConfig)` / `getDownloadingUrls()`；参数重载已删除，请改用 Config Builder。返回 `Job`（原 Rx `Disposable`）。
3. **防重复**：`getDownloadingUrls()` / 进行中判断只看协程 `DownloadClient`（不再合并 Rx `DownloadManager`）。
4. **Loading / 错误只走 `launchRequest(RequestOptions)`**；`DownloadClient` 不再接收 `RequestOptions` / `RequestUi`，勿在 Client 上开遮罩。APK 更新旁路自行 Toast / 通知。
5. **取消语义不变**：主动取消 ≠ 失败；保留 `.download` 临时文件便于续传。可取消遮罩时用 `RequestOptions.cancellable()`，Job 由 `launchRequest` 登记。
6. 需要进度条 / 自定义失败文案时再 `collect DownloadEvent` 或设 `DownloadListener`；默认「只处理成功」即可。
7. **`DownloadOptions` 已删除**；ViewModel 路径用 `downloadResult(...).awaitSuccess()` + 外层 `RequestOptions`（下载默认 `noLoading()`；要转圈用 `cancellable().copy(loadingMessage = …)`）。

详见 [core-base/README.md](./core-base/README.md) `1.10.0`、`download` 包 `package-info`。

---

## 0.3 Loading 可取消：base `1.9.0` · network `1.8.0` · db `1.7.0`

**兼容性**：默认 `LoadingCancelPolicy.None`，遮罩仍不可取消；仅显式 `cancellable()` / `cancellableExit()` / Builder 设 policy 后才开放。

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **1.9.0** | `LoadingCancelPolicy`；Host 引用计数；`launchUiRequest` / `cancelUiRequests`；Dialog OnCancel → `onLoadingCancelled` |
| core-network | **1.8.0** | `RequestOptions.loadingCancelPolicy`；工厂 `cancellable()` / `cancellableExit()`；协程 / Rx 双栈接线 |
| core-db | **1.7.0** | `RoomRequestOptions` 同上；协程 / Rx 双栈接线 |
| common | **4.8.0** | Facade 发版号同步（透传上述 core-*） |

### 业务侧接入（必读）

```kotlin
// 1) Repository 声明策略
request(RequestOptions.cancellable()) { api.getDetail(id) }

// 2) ViewModel 必须 launchUiRequest（否则只关框、请求不停）
launchUiRequest {
    iRepository.load().collect { result -> result.onSuccess { ... } }
}
```

- **不要**在 Fragment/Activity `lifecycleScope.launch` 里 collect 带遮罩 Loading 的请求。
- 登录提交 / 支付等关键写操作请保持默认 `None`。
- 完整说明见 [QuickStart.md](./QuickStart.md)「Loading 可取消」、[core-network/README.md](./core-network/README.md)、[core-db/README.md](./core-db/README.md)。

---

## 0.4.3 附件小图优先缩略图：base `1.7.2` · ui `3.7.7`

**兼容性**：默认开启后，若 `thumbnailPath` 为空仍回退 `path`，与旧行为一致；有缩略图地址时列表/宫格会改加载缩略图。

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **1.7.2** | `AttachmentBean.getDisplayPath(preferThumbnail)`；`AttachmentUtil.getDisplayPath`；媒体列表 Adapter（`Image*` / `Media*` / `Video*` Add/Show）小图走展示地址；大图 `Preview*ViewPager` 仍用 `path`；相册条 `PreviewAlbumAdapter` 优先缩略图 |
| core-form（原 commonui） | **3.7.7** | `FormMedia` / `FormUI` 新增 `app:preferThumbnail`（默认 `true`），经 `applyPreviewPhotoConfigure` 下发到 Adapter；`setPreferThumbnail(boolean)` |

### 字段约定

| 字段 | 用途 |
|------|------|
| `path` | 原图/原文件；**大图预览、上传、打开/播放**必须用它 |
| `thumbnailPath` | 缩略图/封面；**列表、宫格、相册条**在 `preferThumbnail=true` 时优先 |
| `relativePath` | 相对路径语义，**不要**再用来存缩略图 |

### 业务侧接入

```kotlin
attachment.path = fileUrl
attachment.thumbnailPath = thumbnailUrl.orEmpty() // 无缩略图保持空串即可
```

```xml
<!-- 默认 true，可省略；强制小图也走原图时再关 -->
<io.coderf.arklab.ui.form.FormImage
    ...
    app:preferThumbnail="true" />
```

```java
formImage.setPreferThumbnail(true);
imageShowAdapter.setPreferThumbnail(false); // 仅该 Adapter
String url = bean.getDisplayPath(true);     // 自定义 Glide 加载
```

### 注意

- 本地刚选图、未写 `thumbnailPath` 时自动回退 `path`，无需特殊处理。
- 若业务曾把缩略图写在 `relativePath`，请改为写 `thumbnailPath`（可读旧数据时自行回填），否则框架默认选址读不到缩略图。

---

## 0.4.2 附件模型简化：base `1.7.1` · db `1.6.2`

**破坏性**（附件本地关联）：去掉 `AttachmentBean.mainId` / `fieldName` 反向挂业务；附件表只存文件，业务侧持有 `mobileId`（集合或逗号串），服务端对接用 `fileId`。

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **1.7.1** | `AttachmentBean` 删除 `mainId`/`fieldName`；`AttachmentUtil` 去掉对应参数，新增 `parseIds` / `normalizeIds` / `getFileIds` |
| core-db | **1.6.2** | Dao/Repo 改为按 `mobileId`/`fileId`（单值、集合、逗号串）查删；`saveOrUpdate` upsert **保留** `mobileId`；新增 `replaceByMobileIds`；`AttachmentDatabase` 2→3 删列 |

```kotlin
// 保存并回写业务字段
bean.attachIds = attachmentRepo.replaceByMobileIds(images, bean.attachIds)
// 加载
val list = attachmentRepo.queryListByMobileIds(bean.attachIds)
// 上传后回写服务端 ID
item.fileId = serverId
attachmentRepo.saveOrUpdate(listOf(item))
```

| 已删除 | 请改用 |
|--------|--------|
| `mainId` / `fieldName` 及按二者查删 | 业务存 `mobileId` csv/`List` + `query*ByMobileIds` / `deleteByMobileIds` |
| `saveOrUpdate(list, mainId[, fieldName])` | `saveOrUpdate(list)` 或 `replaceByMobileIds(list, previousIds)` |
| `AttachmentUtil.*(…, mainId, field)` / `coverAttachmentList` | 去掉业务外键参数 |

业务工程若曾按 `mainId` 反查，改为持有附件 ID 即可；本地历史草稿可接受丢弃时直接升依赖版本。

---

## 0.4.1 core-form（原 commonui）`3.7.6`：移除 formInputType / formImeOptions

**破坏性**（仅影响 `FormEditText` / `FormEditArea` 布局）：

```xml
app:formInputType="number"     →  android:inputType="number"
app:formImeOptions="actionNext" →  android:imeOptions="actionNext"
```

flag 名与系统一致，可全局替换。非输入类 Form 控件上的旧 `formImeOptions` 本就无效，可直接删除。

---

## 0.4 本轮补丁：base `1.6.0` · network `1.7.0` · db `1.6.1` · ws `1.0.1` · ui `3.7.4` · gps `3.4.0`

相对上一矩阵（base `1.5.9` / network·db `1.6.0` / ws `1.0.0` / commonui（现 core-form）`3.7.3` / core-gnss `3.3.x`）的修复与清理；**不强制**改业务调用点，建议宿主显式钉到下表。

| 模块 | 版本 | 要点 |
|------|------|------|
| core-base | **1.6.0** | M3 night 状态色；Dialog 按钮 style 与页面对齐；`ToolbarConfig.setLightMode` 废弃（新增 `setStatusBarIconsLight`）；`DensityUtil` 弃用 `scaledDensity`；软键盘监听可销毁；删除死代码 `SoftHideKeyBoardUtil` |
| core-network | **1.7.0** | **删除**过渡层 `FlowRepositoryImpl` / `PagingFlowRepositoryImpl` / `FlowPaging*`（协程请用 `BaseNetworkRepository`）；保留 Rx `RepositoryImpl`；拦截器 header 快照防并发；签名 body one-shot 安全；`o-appMac`/`o-mediaDrmId` 默认不写（`setLegacyDeviceHeaders(true)` 兼容）；Rx Loading 改主线程 |
| core-db | **1.6.1** | Room Rx Loading 改主线程（与 network 对齐） |
| core-ws | **1.0.1** | `onOpen` 过期连接 early-return，避免乱序回调 |
| core-form（原 commonui） | **3.7.4** | `FormHost.validateAll` / `validate()`；Form dataSource 回调防泄漏；`FormMedia.itemBg` 走主题色 |
| core-gnss | **3.4.0** | **删除**未完成的 Netty `socket` 上传与 `DeviceIdUtil`；去掉 netty / commons-lang3；实时上报请宿主自接 `core-ws` 等 |

`common` facade 仍为 **4.7.0**（未改发布号）；Maven 宿主请**显式钉**上表 core / ui / gps，勿只升 common。

迁移提示：

- 仍继承 `FlowRepositoryImpl` 的工程 → 改 `BaseNetworkRepository` / `NetworkPagingRepository`（见 [core-network/MIGRATION.md](./core-network/MIGRATION.md)）。
- 引用 `core-gnss.socket.*` → 删除调用；定位能力不受影响。

---

## 0.3 core-ws `1.0.0`：取代 wscomponent

新建与 **core-mqtt** 同构的 WebSocket 框架模块（OkHttp），并**删除**未投入生产的 `:wscomponent`。

| 项 | 说明 |
|----|------|
| 坐标 | `io.coderf.arklab.ws:ws:1.0.1`（首发为 1.0.0，见 [§0.4](#04-本轮补丁base-160--network-170--db-161--ws-101--ui-374--gps-340)） |
| 入口 | `Ws` / `WsClient` / `WsConfig` / `WsSession` |
| 鉴权 | Header / Query / `requireAuth(false)` 匿名直连；可选 `WsAuthTokenProvider` |
| 频道 | 逻辑频道 + `WsChannelBinder`（宿主编码订退帧）；`WsSession` Lifecycle / Overlay |
| 重连 | 无限退避 **或** 有限固定间隔 + `WsReconnectDialog` |
| Presence | 独立 `PresenceClient` + `HeartbeatScheduler`；宿主实现 `PresenceManager` |
| 边界 | **禁止**业务信封 / bizCode / SubscribeEnum 进入框架 |
| 日志 | `WsLog` → `ArkLog.ws()`（core-log 已加 `MODULE_WS`） |

```gradle
implementation 'io.coderf.arklab.ws:ws:1.0.1'
// 或
implementation project(':core-ws')
```

Demo：`WsDemoActivity`。明细见 [core-ws/README.md](./core-ws/README.md)。

---

## 0. 1.6.0：network / db 请求 Options 完善

本轮 **不强制** 改业务调用点；以补齐 Options、对齐旧栈语义、修隐患为主。明细见各模块 README。

### 0.1 core-network `1.6.0`

| 项 | 说明 |
|----|------|
| Toast 对等 | `RequestOptions` 新增 `showErrorToast` / `errorToastMessage`；工厂 `noToast()` |
| 通用重试 | `RetryPolicy` **仅瞬时网络失败**；业务 `BaseException` 不再误重试；鉴权仍走 `TokenRefresher` |
| 异常转换 | 新栈 `.catch` 接入 `DefaultExceptionConverter`（HTTP errorBody） |
| ApiRetrofit | `o-timestamp`（签名）、`addNetworkInterceptor`、`setLogBodyMaxBytes` |
| 转换工厂 | null `data` 按 `actualType`；成功路径去掉多余序列化 |
| 旧 Options | 修复 `ApiRequestOptions.Builder` 跨请求串实例 |

```kotlin
// 有 Loading，不弹 Toast
request(RequestOptions.noToast()) { api.submit() }

// 登录：关鉴权刷新 + 关通用退避
request(
    RequestOptions.builder()
        .enableAuthRetry(false)
        .retryPolicy(RetryPolicy.None)
        .build()
) { api.login(body) }
```

```gradle
implementation 'io.coderf.arklab.core:network:1.7.1'   // Options 自 1.6.0；当前见文首
```

完整对照与迁移：[core-network/README.md](./core-network/README.md)、[core-network/MIGRATION.md](./core-network/MIGRATION.md)。

### 0.2 core-db `1.6.0`

| 项 | 说明 |
|----|------|
| Toast / 错误交付 | `RoomRequestOptions`：`deliverErrorToUi`、`showErrorToast`、`errorToastMessage`；`noToast()` |
| `silent()` | 对齐网络：无 Loading + 协程栈不交错误 UI（仍可 collect `RequestResult.Error`） |
| 工厂 | `defaults()`、`noTimeout()` |
| Bug | `query(false, …)` 仍保留 `throwOnEmptyList=true`（不再误用 `silent()`） |

```kotlin
execute(RoomRequestOptions.withLoading("保存中...")) { dao.insertSuspend(e) }

// 无 Loading，空列表仍 NOT_FOUND
RoomRequestOptions.query(false, true)
```

```gradle
implementation 'io.coderf.arklab.core:db:1.6.2'   // Options 自 1.6.0；附件模型见 §0.4.2；当前见文首
ksp 'io.coderf.arklab.room:room-processor:1.2.0'
```

**升级注意：** `RoomDataRepository` 等默认 `silent()` 时，协程失败**不再自动 Toast**；需要提示请用 `withLoading` / `defaults()` 或 `setDeliverErrorToUi(true)`。Rx 栈错误展示仍由订阅方负责。详见 [core-db/README.md](./core-db/README.md)。

### 0.5 历史：core-db `1.5.0` 协程栈（若尚未跟上）

若宿主仍停在 db `≤1.4.x`，请先升到至少 **1.5.0**（协程 `RoomDataRepository` / Dao `*Suspend` / `RoomPagingSource`），再升 **1.6.0+** / 当前 **1.6.2**。  
processor 配套仍为 **`room-processor:1.2.0`**（Bridge suspend RawQuery）。1.6.x **未**改 Bridge，已用 1.2.0 的工程不必为 Options 再升 processor。

---

## 2. 1.2.0：彻底剔除 BaseView / MVP 页面绑定

这是一次 **架构契约** 大版本（相对当时 core-base **1.1.3** / core-form（当时 commonui）**3.6.2** / core-media（当时 commonmedia）**3.4.1**），不是主题变更。目标：ViewModel / Repository **不再持有页面**，请求 Loading / 错误展示只走 **`RequestUi` + `NetworkRequestUiHost`**；业务导航用 LiveData / Flow。后续已进一步删除旧版 `RequestUiCallback`，全链路统一为 `RequestUi`。

> **版本说明：** 下表「当时落点」描述的是 **BaseView 剔除当轮** 的发布号。当前主干已继续演进（见文首矩阵 / 文首 Maven 块），业务工程请钉**当前**坐标，不要只升到表中的 1.2.0。

### 2.1 版本号（BaseView 剔除当轮 → 请再对齐文首当前矩阵）

| 模块 | 剔除前一档 | 剔除当轮落点 | 当前主干（请以此为准） |
|------|------------|--------------|------------------------|
| common（facade） | 4.6.0 | 4.6.0 | **4.8.1** |
| core-base | 1.1.3 | 1.2.0 | **2.6.0** |
| core-network | 1.1.0 | 1.2.0 | **2.2.0** |
| core-db | 1.1.0 | 1.2.0（其后 1.5.0 协程栈） | **2.1.1** |
| core-ui | 1.1.0 | 1.2.0 | **1.3.3** |
| core-utils | 1.1.0 | 1.1.1 | **1.2.6** |
| core-log | 1.0.0 | 1.1.0 | **1.3.0** |
| room-processor | — | 1.2.0（配套 db 1.5.0+） | **1.2.0** |
| core-form（原 commonui） | 3.6.2 | 3.7.0 | **3.10.2** |
| core-media（原 commonmedia） | 3.4.1 | 3.5.0 | **4.2.2** |
| core-mqtt | 1.5.1 | 1.6.0 | **1.6.4** |
| core-ws | — | 1.0.0 | **1.0.3** |
| core-gnss（原 googlegps） | 3.1.7 | 3.2.0（后升至 4.0.0 改名） | **4.1.4** |
| core-speak | — | 1.0.0 | **1.1.5** |
| annotation | 3.2.0 | 3.3.0 | **3.3.2** |

依赖坐标请直接复制文首「当前推荐 Maven 钉版本」。

工程依赖 `implementation project(':common')` 时随源码即可，无需改坐标。

> **说明**：Maven 宿主若只升 `common`，Gradle 可能仍解析到旧 `core-*` POM；请**显式**声明文首坐标，或重新 `publish` 后再 Sync。

### 2.2 架构对照（必读）

| | 旧（MVP 残存） | 现（1.2.0+） |
|--|----------------|-------------|
| 页面契约 | `BaseView` / 业务 `XxxView` | **已删除**；页面实现 `RequestUi`（`BaseActivity` / `BaseFragment` 已实现） |
| ViewModel | `BaseViewModel<IR, BV>`，`createRepository(view)`，`unbindView()` | `BaseViewModel<IR>`，无参 `createRepository()`，`ensureRepository()` |
| Repository | `IRepository<BV>` / `BaseRepository<BV>`，`setBaseView` / `getBaseView` | `IRepository` / `BaseRepository`，仅 `setRequestUi` / `getRequestUi` |
| 工厂 | `RepositoryFactory.create(..., baseView, api)` | **不再传页面**；`create(Class, api)` / `create(Class, dao)` 等 |
| 请求 UI | 仓库直接调 `baseView.showLoading` | 仓库只调 `getRequestUi()`；VM 持有 `NetworkRequestUiHost`，页面 `NetworkRequestUiBinder.bind` |
| 业务导航 | View 接口回调（如 `UserView.openMain()`） | `LiveData` / `SharedFlow`（登录示例：`PostLoginRoute`） |

数据流：

```text
Repository ──写──? NetworkRequestUiHost（RequestUi）──Binder──? Activity/Fragment（RequestUi）
业务状态 / 导航 ──LiveData / Flow──? 页面 observe 后自行处理
```

### 2.3 已删除 / 必须改的 API（编译期 breaking）

按 IDE 报错逐项改即可；典型替换如下。

#### ViewModel

```diff
- class XxxViewModel ... extends BaseViewModel<XxxRepositoryImpl, XxxActivity> {
-     override fun createRepository(view: XxxActivity) =
-         RepositoryFactory.create(XxxRepositoryImpl::class.java, view, api)
- }
+ class XxxViewModel ... extends BaseViewModel<XxxRepositoryImpl> {
+     override fun createRepository() =
+         RepositoryFactory.create(XxxRepositoryImpl::class.java, api)
+ }
```

- 删除对 `unbindView()` 的调用（若有）。
- 删除自定义 `XxxView` 接口；导航改成 VM 暴露 `LiveData` / `SharedFlow`，Activity/Fragment `observe`。

#### Repository

```diff
- class XxxRepositoryImpl(view: Any?, api: XxxApi) :
-     RepositoryImpl<XxxApi, Any>(view, api)
+ class XxxRepositoryImpl(api: XxxApi) :
+     RepositoryImpl<XxxApi>(api)
```

```diff
- baseView?.showLoading(...)
- getBaseView()?.showToast(...)
+ getRequestUi()?.showLoading("加载中…", true)
+ getRequestUi()?.showError(AppError.Unknown("提示文案"))
+ // 或主动 Toast：getNetworkRequestUiHost().showToast("提示文案")
```

分页 / Flow / Room 同理：类型参数里的「页面」位全部去掉，例如：

- `RepositoryImpl<API>`（Rx，保留）/ ~~`FlowRepositoryImpl`~~（过渡层已删除 → `BaseNetworkRepository`）
- `PagingRepositoryImpl<API, T, Q>`（Rx，保留）/ ~~`PagingFlowRepositoryImpl`~~（已删除 → `NetworkPagingRepository`）
- `NetworkPagingRepository<T, Q>`
- `PagingViewModel`（Rx）/ ~~`FlowPagingViewModel`~~（已删除）/ `NetworkFlowPagingViewModel`（新栈）
- `RoomRepositoryImpl(dao)`、`AttachmentRepositoryImpl(dao)` —— **不要再传 view**

#### 页面

- 继承 `BaseActivity` / `BaseFragment` 即可：框架会 `ensureRepository()` + `bindNetworkRequestUi()`。
- 不要再 `implements BaseView` / 业务 View 接口。
- 自定义请求 UI：重写 `provideRequestUi()` 或空实现 `bindNetworkRequestUi()` 后自行 observe `getNetworkRequestUiHost()`。

#### core-form（原 commonui）表单

```diff
- formMedia.setBaseView(this)
+ formMedia.setRequestUi(mViewModel.getNetworkRequestUiHost())
```

应传 **ViewModel 的 Host**（或其它 `RequestUi` 实现），不要把 Activity 当仓库 UI 回调长期挂在控件上。

### 2.4 业务工程落地步骤（建议顺序）

1. **升依赖**到文首当前坐标（至少完成 BaseView 剔除当轮 API，再对齐 network `1.7.1` / db `1.6.2` / base `1.7.1`），Clean + Sync。
2. **全局搜**（业务工程）：`BaseView`、`setBaseView`、`getBaseView`、`unbindView`、`createRepository(this`、`UserView`、`baseView:`、`BaseViewModel<.+,`。
3. **改签名**：所有 `BaseViewModel` / Repository / Factory / Room 构造按 §2.3 去掉页面类型与参数。
4. **改调用**：`baseView?.…` → `getRequestUi()?.…`（错误用 `showError(AppError)`）；表单 `setRequestUi(host)`。
5. **改导航**：删掉页面 View 接口，改为 LiveData/Flow（可参考本仓库 `LoginViewModel` + `PostLoginRoute` + `LoginActivity`）。
6. **编译**：先 `:app:assembleDebug`，再按模块修报错。
7. **回归**：冷启动请求 Loading/Toast、旋转屏后 Loading 不丢不漏、登录跳转、带 `FormMedia` 的上传页、分页列表、媒体选图/压缩加载框。

### 2.5 验证清单

- [ ] 工程内无 `import …BaseView`、无 `setBaseView` / `getBaseView`
- [ ] 所有 `createRepository()` 无页面参数；页面未再把 `this` 传给 Repository 构造
- [ ] 网络 / Room 请求仍出现 Loading，失败 Toast / 业务码（`showError`）正常
- [ ] 配置变更（旋转）后请求 UI 仍正常（Host 在 VM，页面只重新 bind）
- [ ] 登录或其它「跳转」不再通过 View 接口，而是 observe 事件
- [ ] 使用 core-form `FormMedia`：`bindLifecycle` + `MediaUploadConfig`（**3.10.0** 起不再 `setRequestUi` / `setFileApiService`）
- [ ] 使用 core-media 时加载框样式正常

```bash
./gradlew :app:assembleDebug
# 可选：在业务工程搜残留
# rg "BaseView|setBaseView|getBaseView|unbindView|RequestUiCallback|onErrorCode|createRepository\\(this" --glob "*.{java,kt}"
```

### 2.6 请求 UI 统一为 RequestUi（删除 RequestUiCallback）

在 1.2.0「去掉 BaseView」之后，请求 UI 曾短暂并存 **`RequestUiCallback`（旧）** 与 **`RequestUi`（新）**。现已**只保留 `RequestUi`**，避免双契约。

| 已删除 | 替代 |
|--------|------|
| `RequestUiCallback` | `io.coderf.arklab.core.request.RequestUi` |
| `RequestUiAdapters` | 不再需要桥接 |
| `RequestUiBridge` | 不再需要桥接 |
| `provideRequestUiCallback()` | `provideRequestUi()` |
| `onErrorCode(BaseResponse)` | `showError(AppError)` / `onBusinessCode(code, message)` |
| `getRequestUi()?.showToast(msg)`（契约方法） | `getRequestUi()?.showError(AppError.Unknown(msg))` 或 `getNetworkRequestUiHost().showToast(msg)` |

数据流不变：

```text
Repository ──RequestUi──? NetworkRequestUiHost ──LiveData──? NetworkRequestUiBinder ──RequestUi──? 页面
```

页面仍实现 `RequestUi`：`BaseActivity` / `BaseFragment` 已实现 `showError`，业务码走登录过期 / 无权限；非业务错误走 Toast。分页基类等若曾 `override onErrorCode`，请改为 `override fun showError(error: AppError)`。

### 2.7 与 §1 / 网络迁移的关系

- 若宿主仍在 **AppCompat 主题线**，先完成 §1（升到 Material3 + 控件补丁），再做本节。
- 旧 `RepositoryImpl.sendRequest` 仍可用但已 `@Deprecated`；新代码优先 `BaseNetworkRepository`，见 [core-network/MIGRATION.md](./core-network/MIGRATION.md)。**本节不强制迁网络栈**，只强制去掉页面绑定。
- network / db Options 行为见 [§0](#0-160network--db请求-options-完善)。

---

## 1. 4.6.0：AppCompat 主题 → Material3

这是一次 **主题与控件风格** 的大版本，不是再拆模块。官方路线是 **Views + Material Components for Android**，不是 Jetpack Compose。业务 API、页面结构、自定义 Dialog 形态与 AppCompat 工程对齐，观感保持不变。

> 若宿主已经在 Material3 + core-base **≥1.2.0**（无 `BaseView`），可跳过本节；版本请直接对齐文首矩阵，并视需要做 [§0](#0-160network--db请求-options-完善) / [§2](#2-120彻底剔除-baseview--mvp-页面绑定)。

### 1.1 版本号（相对 AppCompat 工程）

中间位 +1、补丁归零。文档里的坐标以 **build.gradle 发布号** 为准（4.5.x 文档曾落后于实际 `core-base 1.0.9` 等）。

| 模块 | AppCompat 线 | 4.6.0 落点（其后继续演进，**当前见文首**） |
|------|----------------|------------------------------------------------|
| common | 4.5.1 | **4.6.0** → 现 **4.8.1** |
| core-base | 1.0.9 | **1.1.0**（控件补丁曾至 1.1.3；BaseView 剔除 → 1.2.0；现 **2.6.0**） |
| core-network | 1.0.3 | **1.1.0** → 1.2.0 → 1.6.0 → 现 **2.2.0** |
| core-db / core-ui / core-utils | 1.0.2 | **1.1.0**（db 现 **2.1.1**；ui 现 **1.3.3**；utils 现 **1.2.6**） |
| core-log | 1.0.0 | **1.1.0** → 现 **1.3.0** |
| room-processor | 1.0.1 | **1.1.0** → 现 **1.2.0** |
| core-mqtt | 1.5.1 | **1.6.0** → 现 **1.6.4** |
| core-ws | — | **1.0.0** → 现 **1.0.3** |
| core-form（原 commonui） | 3.5.1 | **3.6.0** → 3.7.0 → 现 **3.10.2** |
| core-media（原 commonmedia） | 3.3.2 | **3.4.0** → 3.5.0 → 现 **4.2.2** |
| core-gnss（原 googlegps） | 3.1.7 | **3.2.0** → 3.3.x → 3.4.0 → 4.0.0（模块 / 包名与坐标重命名）→ 现 **4.1.4** |
| core-speak | — | **1.0.0** → 现 **1.1.5** |
| annotation | 3.2.0 | **3.3.0** → 现 **3.3.2** |

Maven 示例（仅升主题时的历史坐标；**当前请以文首为准**）：

```gradle
implementation 'io.coderf.arklab.common:common:4.7.0'
implementation 'io.coderf.arklab.core:base:1.7.1'
implementation 'io.coderf.arklab.core:network:1.7.1'
```

### 1.2 主题（必须知悉）

| 项 | AppCompat 线 | 4.6.0 |
|----|----------------|--------|
| `AppBaseTheme` 父类 | `Theme.AppCompat.Light.NoActionBar` | `Theme.Material3.DayNight.NoActionBar` |
| 暗色 | 多为 `forceDarkAllowed=true` 系统强行转暗 | `forceDarkAllowed=false`，走 `values-night` tonal 色板 |
| Primary（亮） | `#1C50B5` | 同种子色，角色拆成完整 M3 token |
| Primary（暗） | 仍偏深品牌蓝 | `#A9C7FF`，字/图标用 `onPrimary`（`#002F67`） |
| Material 库 | 较低 | **1.14.0** |

宿主 Manifest 继续 `android:theme="@style/AppBaseTheme"` 即可，不要改回 `Theme.AppCompat.*`。

### 1.3 行为约定（API 尽量不变）

- **Toolbar**：页面壳为 `CoordinatorLayout > AppBarLayout > MaterialToolbar`（`ActionToolbar` / `TitleBar`），标题仍居中，右侧操作仍是 TextButton。对外 `ToolbarConfig` 未断。
- **圆角控件**：按钮 / 图片直接用 `MaterialButton`、`ShapeableImageView`（见 §1.6）。需要 XML `radius` / `bgColor` / `stroke*` 时用 `CornerTextView` / `CircleTextView` / `CornerConstraintLayout`。
- **`CirclePaddingImageView`**：圆形只做**背景**，`android:padding` 仍内缩图标。不要把它当成裁圆头像（头像用 `ShapeableImageView` + `@style/CircleShapeAppearance`）。
- **自定义确认框 / 底部 ActionSheet**：不改成 `MaterialAlertDialog` / 换 Dialog 父类，链式 API 保持。
- **动态取色（Material You）**：`Config.setDynamicColorEnabled(true)` 须在 `Config.init()` **之前**调用；**默认关**，品牌色不跟壁纸走。
- **屏幕适配 / 崩溃捕获 / 夜间模式 / Edge-to-Edge / 默认占位图**：均在 `Config` 上配置，须在 `init()` 前设置；默认行为与改前一致（适配开、崩溃捕获开且保留 5 天、跟随系统夜间、Edge-to-Edge 开、内置 `ic_default_image`）。接入 Bugly 等请 `setCrashHandlerEnabled(false)`。
- **登录输入框**：仍是自定义圆角底 + `TextInputEditText`，没有强行包 `TextInputLayout`（会改形态）。

### 1.4 宿主要改的（通常很少）

1. 依赖升到文首当前坐标，Clean 后重编译。
2. 自绘「品牌色底 + 写死白字」的地方，暗色下改成 `R.color.onPrimary` / `?attr/colorOnPrimary`（亮色 `onPrimary` 仍是白）。框架内 Tab 选中字、默认日历选中日、GPS 对话框 Primary 已按此处理。
3. 不要把相机 / 视频 / 裁剪叠层上的白字改成语义色。
4. Release 混淆：主题升级**不必改 ProGuard**；`material.**` 与 `io.coderf.arklab.common.**` 已 keep。minify 包请回归登录 JSON（`user.bean` 未单独 keep，属旧债）。

### 1.5 验证建议

- [ ] 亮色 / 暗色：页面底、字色、状态栏图标
- [ ] 普通页 Toolbar、搜索页（品牌底 + onPrimary 字）
- [ ] 登录按钮、圆角输入
- [ ] Tab 选中 pill、默认日历选中日（暗色浅底深字）
- [ ] GPS 确认按钮（暗色浅色 Primary）
- [ ] 相机 / 扫码按钮 padding 与按下态

```bash
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease   # minify 时加测登录
```

### 1.6 补丁：core-base 1.1.1 / core-form（原 commonui）3.6.1（历史）

这是 4.6.0 主题之后的 **控件落地**，不是再改主题父类。详细对照见 [core-base/README.md](core-base/README.md)、[core-form/README.md](core-form/README.md)。当前主干版本以文首为准。

| 已删除 | 替代 |
|--------|------|
| `CornerButton` | `MaterialButton`（`cornerRadius` / `backgroundTint` / `stroke*`） |
| `CornerImageView` / `RoundImageView` | `ShapeableImageView` + `shapeAppearanceOverlay`；填色用 **`android:background`**，不要 `backgroundTint` |
| `CornerEditText` / `CounterEditText` | `TextInputLayout` + `TextInputEditText` |

**仍保留**：`CornerTextView`、`CircleTextView`、`CornerConstraintLayout`（官方没有 XML 圆角属性，背景改为 `MaterialShapeDrawable`）；`ClearableEditText` / `PasswordEditText`（官方 TIL 无法同时清 + 眼）。

主题默认按钮 `inset` / `minHeight` 已清零。`core-form`（原 `commonui`）的 `FormConstraintLayout` / `FormMedia` 改为继承 `CornerConstraintLayout`。

---

## 附录 A：4.5.1（从 4.4.x 单体拆到 core）

> 以下是 **4.4.x → 4.5.1** 的历史说明。若工程已经在 4.5.1 / AppCompat 主题线上，只需看上文 §1（主题）、§2（MVVM）、§0（Options），不必再做附录里的模块拆分。

### A.1 当时升级摘要

| 类别 | 变更 |
|------|------|
| 模块 | 新增 `core-utils` / `core-base` / `core-network` / `core-db` / `core-ui`；`common` 改为 facade |
| 包名 | 业务仍使用 `io.coderf.arklab.common.*`（一般 **import 不用改**） |
| 网络 | 新增 `BaseNetworkRepository` + `RequestResult`；旧 Repository **已 Deprecated，未删除** |
| 解耦 | `user` 去掉对 `mqttcomponent` / `commonmedia`（现 `core-media`）的直接依赖，改走 Gateway |
| 发布 | `common` 与各 `core-*` 补齐 `maven-publish`；混淆规则按模块拆到 `consumer-rules.pro` |

### A.2 宿主工程怎么升（4.4 → 4.5）

**仍用工程依赖：**

```gradle
implementation project(':common')
```

确保 `settings.gradle` 已 `include` 全部 `core-*` 与 `:common`。

**当时 Maven 坐标（已被后续版本取代，勿再新接入）：**

```gradle
implementation 'io.coderf.arklab.common:common:4.5.1'
```

必查：Clean 后重装（`InitProvider` 在 `core-base`）；宿主若拷贝过旧 Manifest，删掉错误包名的相对组件。

### A.3 代码迁移清单

**业务模块依赖：** 不要在业务 module 写 `mqttcomponent` / `core-media`（原 `commonmedia`），改 `@Inject MessageGateway` / `MediaGateway`（接口在 `:base`）。app 侧绑定见 `GatewayModule`、`MediaGatewayModule`。

**网络：** 旧 `sendRequest` 可编译但勿新增；新代码用 `repository.request(RequestOptions) { api.xxx() }`。

**安全：** 请求头不再带 `o-appSecret`；Release 不信任用户安装的 CA。

### A.4 验证（4.5 拆分）

```bash
./gradlew :app:assembleDebug
./gradlew :user:dependencies --configuration debugCompileClasspath
# 输出中不应出现 mqttcomponent、core-media / commonmedia
```

- [ ] 冷启动 / 旋转屏后 Loading、Toast 正常
- [ ] 底部 Tab「我的」、选图、登录 / 反馈媒体能力
- [ ] MQTT 连接与收发（若启用）

### A.5 当时已知未完成（后续版本仍部分存在）

| 项 | 说明 |
|----|------|
| `core-base` 二次削片 | widget / 重 utils 仍集中在此 |
| 旧网络 API | 仅 Deprecated，未删除 |
| 库模块自身 R8 | library 仍 `minifyEnabled false`，靠宿主 + consumer-rules |
| user Gson Bean keep | 开启 minify 时登录 JSON 需回归（见 §1.4） |
| 版本文档漂移 | 请以各模块 `build.gradle` 与本文文首矩阵为准，勿死盯过期 README 号 |
