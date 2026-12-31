# 模块说明与使用指南

> 对应版本（以各模块 `build.gradle` 发布号为准）：**common `5.0.0`** · **core-base `4.0.1`** · **core-video `1.1.0`** · **core-scan `1.1.0`** · **core-gallery `1.0.1`** · **core-webview `1.1.0`** · **core-network `3.0.0`** · **core-db `3.0.0`** · **core-ui `1.4.0`** · **core-utils `1.3.2`** · **core-log `1.3.0`** · **core-autosize `1.1.0`** · **room-processor `1.3.0`** · **core-ws `2.0.0`** · **core-mqtt `2.0.0`** · **core-form `5.0.1`** · **core-media `5.0.1`** · **core-speak `1.1.5`** · **core-gnss `5.0.3`** · **annotation `3.3.2`**
>
> 本文说明各模块职责、依赖关系与日常用法。接入见 [QuickStart.md](./QuickStart.md)；升到本预览版（`uiState` 单向数据流）见 [MIGRATION-4.0.0.md](./MIGRATION-4.0.0.md)。各模块当前 API 以目录下 `README.md` 为准。
>
> 历史文档仍保留备查：[MIGRATION-3.0.0.md](./MIGRATION-3.0.0.md)（扫码 / 视频 / 预览 / WebView 拆分）、[MIGRATION-2.0.0.md](./MIGRATION-2.0.0.md)、[UPGRADE.md](./UPGRADE.md)。

---

## 1. 总览

Gradle 模块以根目录 `settings.gradle` 为准。`mqttcomponent` / `commonmedia` / `commonui` 已更名为 **`core-mqtt` / `core-media` / `core-form`**。

```
app（组装：Hilt / Demo / Gateway 绑定）
  ├─ user（业务）──► userapi（UserService / UserInfo / Router）
  │               └─► base（Gateway、配置、BaseApp* …）  ← case 基建，非框架
  │                       │  api → core-media / core-network
  │                       ▼
  │                 app 绑定实现：
  │                   MediaGateway   ← core-media
  │                   MessageGateway ← core-mqtt（可选再接 core-ws）
  ├─ core-mqtt / core-ws（仅 app；不依赖 :base / userapi）
  ├─ core-media
  ├─ core-speak（语音，可选；本期无 Gateway）
  ├─ core-form / core-gnss / core-annotation / room-processor
  └─ common（facade）── api ── core-network / core-db / core-ui
                              core-video / core-scan / core-gallery / core-webview
                                      │
                    能力模块 / network / db ── api ──► core-base
                                      │
                         core-base ── api ── core-ui / core-utils / core-log / core-autosize
```

**分层依赖（与各模块 `build.gradle` 一致）：**

| 模块 | 工程 `project` 依赖 |
|------|---------------------|
| `core-utils` / `core-log` / `core-autosize` / `core-ui` | 无其它工程模块 |
| `core-base` | `api`：`core-utils` / `core-log` / `core-autosize` / `core-ui` |
| `core-network` / `core-db` / `core-video` / `core-scan` / `core-webview` | `api`：`core-base` |
| `core-gallery` | `api`：`core-base` / `core-video` / `core-scan` |
| `common` | `api`：`core-network` / `core-db` / `core-ui` / `core-video` / `core-scan` / `core-gallery` / `core-webview`（`core-base` / utils / log / autosize 随传递带入） |
| `core-media` | `api`：`core-base` / `core-gallery` / `core-utils` / `core-log` |
| `core-form` | `api`：`core-network` / `core-gallery` / `core-video` / `core-media` / `core-utils` |
| `core-speak` | `api`：`core-db` / `core-utils` / `core-log` |
| `core-gnss` | `api`：`core-utils` / `core-log`；**不**依赖 `core-base` |
| `core-mqtt` / `core-ws` | `api`：`core-log`；**不**依赖 `:base` / `userapi` |
| `base`（case） | `api`：`core-media` / `core-network` |
| `user` | `common` + `userapi` + `base`；禁止直接依赖 `core-mqtt` / `core-media` |
| `userapi` / `core-annotation` / `room-processor` | 无框架 `core-*` 工程依赖 |

`core-base` **不** `api` 扫码 / 视频 / 预览 / WebView。`common` 继续聚合这些能力模块，供 Demo / 旧入口使用。不走 `common` 时按需自行声明能力模块。

仓库里另有 `rx-network` / `rx-db` 源码目录，**未** `include` 进本工程；Rx 轨见 [mvvm-rx-demo](https://github.com/fzkf9225/mvvm-rx-demo)。

**业务侧推荐入口：**

```gradle
implementation project(':common')   // 或 Maven: io.coderf.arklab.common:common:5.0.0
implementation project(':base')     // Gateway / AppPropertiesConfig / BaseAppActivity 等
implementation project(':userapi')  // 仅需要用户契约时
```

Maven 宿主请 **显式钉住** `io.coderf.arklab.core:base:4.0.1` 以及所需能力模块，不要只升 `common`。`common` 是兼容门面：本身几乎无业务代码，通过 `api` 把 `core-*` 透传出去。

> **命名注意：**
> - Gradle `:base`（case）≠ Maven `io.coderf.arklab.core:base`（框架 `:core-base`）
> - Maven `io.coderf.arklab.core:ui`（`:core-ui`）≠ `io.coderf.arklab.ui:ui`（`:core-form`）

---

## 2. 核心分层模块

### `common`（facade）

| 项 | 说明 |
|----|------|
| 职责 | 依赖聚合（facade，统一入口） |
| 包名 / namespace | `io.coderf.arklab.common.facade` |
| 版本 / Maven | **5.0.0** · `io.coderf.arklab.common:common:5.0.0` |
| 何时用 | 宿主 / 业务模块统一依赖此入口即可 |
| 注意 | Manifest 不要再声明相对类名组件；基座 Activity 在 `core-base`，扫码 / 播放 / 预览 / WebView Activity 分别在对应能力模块，`InitProvider` 在 `core-autosize` |

### `core-base`

| 项 | 说明 |
|----|------|
| 职责 | Host + **DataBinding / ViewBinding 双轨**页面基类、`BaseViewModel`、历史 widget、helper、**全部 common 资源** |
| namespace | `io.coderf.arklab.common`（保留旧 R / 包名，业务 import 基本不用改） |
| 版本 / Maven | **4.0.1** · `io.coderf.arklab.core:base:4.0.1` |
| 何时用 | 一般通过 `common` 间接依赖；Maven 宿主请显式钉上述坐标 |
| 双轨 | DB：`BaseActivity` / `BaseFragment` / `Base*Adapter`；VB：`base.viewbinding.BaseVb*`；共享 `base.host` + `ActivityToolbarShell`。空壳页推荐 VB，真 `@{}` 页留 DB。见 [core-base/README.md](./core-base/README.md) |
| 能力 | 扫码 / 视频 / 预览 / WebView 已迁出，见下方独立模块。`core-base` 只保留打开回调 SPI |
| 现状 | 主题为 Material3，`ActionToolbar` / `TitleBar` 为 `MaterialToolbar`。页面由单一 `uiState` 驱动 |
| 请求 | `BaseViewModel<S : ScreenUiState>` + `launchRequest`。推荐 Flow 重载；多步用 Session + `awaitSuccess` / `collectSuccess`。宿主 collect `uiState`，按 `chrome` 渲染 Loading / Toast / 错误 / 登录跳转。已删除 `createRepository` / `ensureRepository` / `launchUiRequest` / 页面 bind `networkRequestUiHost` |

### `core-ui`

| 项 | 说明 |
|----|------|
| 职责 | Activity 委托（`ToolbarDelegate`、`InitDataPolicy`）以及屏幕状态契约：`ScreenChrome` / `ScreenUiState` / `ContentState` / `EmptyUiState` |
| 版本 / Maven | **1.4.0** · `io.coderf.arklab.core:ui:1.4.0` |
| namespace | `io.coderf.arklab.core.ui` |
| 依赖 | 无其它工程 `project`；被 `core-base` / `common` 引用 |
| 用法 | 宿主 collect 与 chrome 渲染在 `core-base`。页面 `render(state)`。详见 [core-ui/README.md](./core-ui/README.md) |
| 注意 | 控件仍在 `core-base`（受 R/DataBinding 限制）。勿与 `:core-form` 的 `io.coderf.arklab.ui` 混淆 |

### `core-network`

| 项 | 说明 |
|----|------|
| 职责 | Retrofit / OkHttp 封装、`BaseNetworkRepository`、文件上传（`FileApiService` → Uploader） |
| 版本 / Maven | **3.0.0** · `io.coderf.arklab.core:network:3.0.0` |
| 依赖 | `api` → `core-base`；**不依赖** `core-db`（网络与 Room 分层独立） |
| API | `RequestOptions`（在 core-base）/ `RequestResult` / `AppError` / `RequestUi` |

**推荐：ViewModel Flow 重载 `launchRequest` + Repository 只返回 Flow（无 UI）：**

```kotlin
class XxxRepository @Inject constructor(
    private val api: XxxApi
) : BaseNetworkRepository(boundApiService = api) {
    fun load(): Flow<RequestResult<Xxx>> = request { api.getXxx() }
}

// ViewModel（Loading / 错误只写在这里）
fun load() {
    launchRequest(
        options = RequestOptions.cancellable(),
        flow = { xxxRepository.load() }
    ) { /* 更新 uiState */ }
}
```

**分页**：列表翻页不走 `launchRequest`；用 `NetworkFlowPagingViewModel`（默认 `onAppError` → Host）。页内详情仍用上面的 `launchRequest`。`PagingData` 继续走 `dataFlow`，不要放进页面 `StateFlow`。

Demo 参考：`user/.../LoginViewModel`、`app/.../DemoFlowPagingViewModel`、`app/.../VerifyViewModel`（Room 多步 `awaitRequest`）。

### `core-db`

| 项 | 说明 |
|----|------|
| 职责 | Room DAO / Database / Entity / `RoomDataRepository` / `BaseRoomRepository` / `RoomPagingRepository`（无 RequestUi，对齐网络层） |
| 版本 / Maven | **3.0.0** · `io.coderf.arklab.core:db:3.0.0` |
| 配套 | KSP `room-processor` **1.3.0** |
| 何时用 | 本地持久化；经 `common` 或直接 `api project(':core-db')`；UI 走 ViewModel `launchRequest` |

入口已改为协程：`RoomDataRepository`。不要再写 `RoomRepositoryImpl` / Rx `DefaultRoomRepository`。

### `core-utils`

| 项 | 说明 |
|----|------|
| 职责 | 无 Android R 依赖的轻量工具与通用扩展（日期/数值/密度/View 等）；Runnable 门面 **`CoreExecutors`** |
| 版本 / Maven | **1.3.2** · `io.coderf.arklab.core:utils:1.3.2` |
| 包名 | `io.coderf.arklab.core.utils`；扩展统一在 `io.coderf.arklab.core.utils.ext` |
| 现状 | 已从 `core-base` 下沉原 `Extensions.kt`；`DrawableUtil` 等带 R / 重 UI 的仍留在 `core-base` |
| 新代码 | `import io.coderf.arklab.core.utils.ext.*`（勿再依赖 `common.utils.common` 下的旧扩展）；后台 Runnable 用 `CoreExecutors.io()` / `bounded()` / `serial()` / `cpu()` / `main()` |
| 兼容 | `core-base` 的 `Extensions.kt` 仍保留同签名 `@Deprecated` 转发；旧 `ThreadExecutor*` 已移除，请用 `CoreExecutors` |

#### util 说明（暂缓整批迁入 core-utils）

整库工具迁 `core-utils` 暂不划算（`core-annotation` 为纯 Java，`core-utils` 为 Android Library；收益低于改包成本）。  
当前约定：

- 新 Kotlin 扩展可选用 `core-utils` `ext.*`；历史 Java 工具多数仍在 `core-base`
- `DensityUtil.setDensity` 已废弃为空操作（防泄漏），屏幕适配走 AutoSize
- `RegexUtils`：业务通用校验在 `core-utils`（`io.coderf.arklab.core.utils.RegexUtils`）；`core-annotation` 内仍有表单校验同源副本

### `core-log`

| 项 | 说明 |
|----|------|
| 职责 | PrettyLogger 初始化与本地 Logcat 落盘；各业务 / 框架模块只保留自己的控制台 debug 开关 |
| 版本 / Maven | **1.3.0** · `io.coderf.arklab.core:log:1.3.0` |
| namespace | `io.coderf.arklab.log` |
| 何时用 | 一般经 `core-base` / `common` 间接依赖；mqtt / ws / gnss / speak / media 也会 `api` 本模块 |

### `core-autosize`

| 项 | 说明 |
|----|------|
| 职责 | 今日头条密度适配（AndroidAutoSize）：`AutoSize` / `AutoSizeConfig` / `InitProvider` |
| 版本 / Maven | **1.1.0** · `io.coderf.arklab.core:autosize:1.1.0` |
| namespace | `io.coderf.arklab.core.autosize` |
| 包 | Kotlin 实现；与 namespace / Maven 对齐；子包 `strategy` / `lifecycle` / `external` / `unit` / `util` / `internal` |
| 依赖 | **无** `core-utils` / 其它 project；Java 可调（无 ktx 双轨） |
| 何时用 | 一般经 `core-base` / `common` 间接依赖；仅需适配时可显式依赖本模块 |
| 开关 | `Config.setAutoSizeEnabled`（须在 `Config.init` 前）；宿主 meta：`design_width_in_dp` / `design_height_in_dp`；Kotlin：`AutoSizeConfig.configure { }` |
| 说明 | 详见 [core-autosize/README.md](./core-autosize/README.md)；下游应用升版本后回归即可，调用面一般无需改 |

---

## 3. 能力模块（从 core-base 拆出）

| 模块 | 版本 | 职责 | 业务应如何依赖 |
|------|------|------|----------------|
| `core-video` | 1.1.0 | 视频播放（GSY 定制）；`VideoPlayerHelper` / `VideoPlayLaunchConfig` | `common` 已聚合；不走 facade 时按需。`core-form` / `core-gallery` 已显式依赖 |
| `core-scan` | 1.1.0 | 相机扫码 / 识码 / ZXing；`CaptureActivity` | 需要扫码时按需；`common` 已聚合。WebView **不**强制依赖 scan |
| `core-gallery` | 1.0.1 | 大图预览；入参 `PreviewItem` | `common` 已聚合；form / media 已显式依赖 |
| `core-webview` | 1.1.0 | WebView 容器与 JsBridge；`WebViewHelper` / `WebViewActivity` | `common` 已聚合；宿主信息 `WebViewHostInfo.install(...)` |

---

## 4. 业务与可选能力模块

| 模块 | 职责 | 业务应如何依赖 |
|------|------|----------------|
| `base` | **Demo/case 基建**（非框架）：`MediaGateway` / `MessageGateway`、`AppPropertiesConfig`、`BaseAppActivity`、通用枚举等 | `api`/`implementation project(':base')` |
| `userapi` | 用户模块对外契约（`UserService` / `UserInfo` / Router） | `implementation project(':userapi')` |
| `user` | 用户业务 UI / 逻辑 | 依赖 `common` + `base` + `userapi`，**禁止**在 `build.gradle` 直接写 mqtt / media |
| `core-mqtt` | MQTT 实现（Paho v5，协程 + Flow） | 仅 app 依赖；Gateway 适配写在 app |
| `core-ws` | WebSocket（OkHttp，对齐 core-mqtt） | 按需；业务信封勿写入框架 |
| `core-media` | 拍照/选图/压缩（`MediaHelper` 等）；依赖 gallery 做预览 | 仅 app / form 直连；业务经 `MediaGateway` |
| `core-form` | 表单等通用 UI 组件 | 按需；`FormHost.validateAll` / `formStyle` 见 [core-form/README.md](./core-form/README.md) |
| `core-speak` | 仿微信输入法语音：`SpeakHelper.attach(View)` / `SpeakButton` 便捷壳 / `VoiceFileStore` / Room | 按需；本期无 Gateway/ASR；详见 [core-speak/README.md](./core-speak/README.md) |
| `core-gnss` | 定位能力（`GpsStarter`）；不依赖 `core-base` | 按需；见下方边界 |
| `core-annotation` | 校验注解与运行时校验器（纯 Java） | 按需；Maven 仍为 `annotation` |
| `room-processor` | `@RoomObservedEntity` KSP 处理器 | 使用 `core-db` 时配套 |
| `app` | Demo 组装：Hilt Module、Gateway 适配与绑定 | 宿主样板 |

#### core-speak 能力边界

| 能力 | 建议 |
|------|------|
| `SpeakHelper.attach(任意 View)` + 权限说明 + 本地 AMR | **默认核心**；底栏图标等不要绑死在 `SpeakButton` |
| `SpeakButton` | 可选便捷壳（XML attrs）；内部仍委托 Helper |
| `VoiceFileStore` / Room `VoiceMessageRepository` | 按需；可换自定义落盘或只用不入库 |
| `SpeakerView` 列表播放 | 按需 |
| ASR / 消息上行 / Gateway | **不在本库**；`Edit` 回调由宿主接转写或编辑页 |

#### core-gnss 能力边界

| 能力 | 建议 |
|------|------|
| FusedLocation + 权限 + GPS 开关检测 | **默认核心**，多数宿主只需这些 |
| WebView GNSS 增强壳 | 已删除；以后如需再以独立模块加回 |
| Session 轨迹缓冲 / GPX·CSV | 可选；`GpsSettingConfig.maxLocationHistorySize` 默认 **1000**（`0`=不限制） |
| 实时位置上报 | **不在本库**；宿主自行接 `core-ws` / MQTT / HTTP |
| Session | 每会话实例，不再使用 `Session.getInstance()`；摘要走 `GpsStarter.sessionState`。有 `lifecycleOwner` 时 Starter 自动 attach / 销毁 detach |
| 页面契约 | 本库不提供 `BaseViewModel`；宿主 collect `sessionState` / `locations` 后投影到页面 `uiState` |

#### core-media 能力边界

| 能力 | 建议 |
|------|------|
| `MediaHelper` 选图/拍照/压缩 + app 侧 `MediaGateway` | **保留**（组件化主路径）；`previewImages` 适配 gallery `PreviewPhotoDialog` |
| `MediaWebViewActivity` / `MediaWebChromeClient` | 已删除；以后如需再以独立模块加回 |
| 压缩：Media3 Transformer + ImageDecoder/WebP | 已落地；业务经 `MediaGateway`，勿在业务模块直接依赖 `core-media` |
| `MediaBuilder` 默认 `PICK` | 与 Hilt / Form 一致；MIME 过滤用 `DEFAULT`；半屏相册用 `SHEET` + `setAlbumSheetConfig` |
| `core-form` → `api core-media` | 已知耦合（Form 是框架 UI，可直连）；`bindLifecycle` 已自动设 Result key 前缀 |

---

## 5. Gateway 用法（组件解耦）

业务模块**只依赖接口**，实现由 app 注入。

### MessageGateway（MQTT）

```kotlin
@Inject lateinit var messageGateway: MessageGateway

messageGateway.connect()
messageGateway.subscribe("topic/x") { topic, payload -> /* … */ }
```

绑定见 `app/.../module/MqttGatewayModule.kt`、`app/.../mqtt/MqttMessageGateway.kt`。

### MediaGateway（媒体）

```java
// Activity
@Inject @ActivityMediaGateway MediaGateway mediaGateway;
// Fragment（Result / 观察跟 Fragment Lifecycle；Dialog 仍用宿主 Activity）
@Inject @FragmentMediaGateway MediaGateway mediaGateway;

mediaGateway.pickImages(1, uris -> { /* 上传头像等 */ });
mediaGateway.pickVideos(2, uris -> { /* 选视频 / 录像 */ });
mediaGateway.compressVideos(uris, out -> { /* … */ });
mediaGateway.compressMedia(mixedUris, out -> { /* 按 MIME 分流压缩 */ });
mediaGateway.previewImages(uris, 0);
```

- 接口 / 限定符：`base/.../MediaGateway`、`ActivityMediaGateway`、`FragmentMediaGateway`
- 适配与绑定：`app/.../media/MediaHelperGateway`、`ActivityMediaGatewayModule` / `FragmentMediaGatewayModule`
- 参考：`user/.../FeedBackActivity`（Activity）、`user/.../MeFragment`（Fragment）

**禁止：** 在 `user` 等业务 module 的 `build.gradle` 里写 `core-mqtt` / `core-ws` / `core-media`。  
**禁止：** `core-media` / `core-mqtt` / `core-ws` / `core-*` 依赖 `:base` / `userapi`。

`:base` 当前 `api` 透出 `core-media`，业务编译期可能看到媒体类型；调用面仍走 Gateway，不要在业务模块直接调 `MediaHelper`。

字典类枚举（如业务 `DicTypeEnum`）按项目放在各自的 case `:base`，Demo 不内置业务字典码。

---

## 6. Maven 发布坐标

推送需环境变量 `ALIYUN_USER_NAME` / `ALIYUN_PASSWORD`，例如：

```bash
./gradlew :common:publish
./gradlew :core-base:publish :core-video:publish :core-scan:publish :core-gallery:publish :core-webview:publish
./gradlew :core-network:publish :core-db:publish :core-ui:publish :core-utils:publish :core-log:publish :core-autosize:publish
```

| 模块 | 坐标 |
|------|------|
| common | `io.coderf.arklab.common:common:5.0.0` |
| core-base | `io.coderf.arklab.core:base:4.0.1`（见 [core-base/README.md](./core-base/README.md)、[MIGRATION-4.0.0.md](./MIGRATION-4.0.0.md)） |
| core-video | `io.coderf.arklab.core:video:1.1.0` |
| core-scan | `io.coderf.arklab.core:scan:1.1.0` |
| core-gallery | `io.coderf.arklab.core:gallery:1.0.1` |
| core-webview | `io.coderf.arklab.core:webview:1.1.0` |
| core-network | `io.coderf.arklab.core:network:3.0.0`（见 [core-network/README.md](./core-network/README.md)） |
| core-db | `io.coderf.arklab.core:db:3.0.0`（见 [core-db/README.md](./core-db/README.md)） |
| core-ui | `io.coderf.arklab.core:ui:1.4.0` |
| core-utils | `io.coderf.arklab.core:utils:1.3.2` |
| core-log | `io.coderf.arklab.core:log:1.3.0` |
| core-autosize | `io.coderf.arklab.core:autosize:1.1.0` |
| room-processor | `io.coderf.arklab.room:room-processor:1.3.0`（见 [room-processor/README.md](./room-processor/README.md)） |
| core-mqtt | `io.coderf.arklab.mqtt:mqtt:2.0.0` |
| core-ws | `io.coderf.arklab.ws:ws:2.0.0` |
| core-media | `io.coderf.arklab.media:media:5.0.1`（原 `commonmedia`；预览走 gallery） |
| core-speak | `io.coderf.arklab.speak:speak:1.1.5`（可选；见 [core-speak/README.md](./core-speak/README.md)） |
| core-form | `io.coderf.arklab.ui:ui:5.0.1`（原 `commonui`；显式依赖 gallery + video + media） |
| core-gnss | `io.coderf.arklab.gnss:core-gnss:5.0.3`（原 `googlegps`，包名 `io.coderf.arklab.gnss`） |
| core-annotation | `io.coderf.arklab.annotation:annotation:3.3.2` |

宿主若只引 `common`，会通过 POM / `api` 依赖带上对应 `core-*`（以实际发布 POM 为准）。Maven 工程请按本文文首与 [MIGRATION-4.0.0.md](./MIGRATION-4.0.0.md) **显式钉版本**，避免传递依赖解析到旧 POM。MIGRATION-4.0.0 文中部分坐标是 4.0.0 发布当时的配套号；**当前工程以各模块 `build.gradle` 为准**（例如 `core-base` 现为 `4.0.1`）。

---

## 7. 新代码约定

1. 业务不直接依赖 mqtt / ws / media 实现模块，只依赖 Gateway。
2. 新网络代码优先 `BaseNetworkRepository.request` + ViewModel `launchRequest`，勿再扩 `sendRequest` 重载。
3. Repository 不要持有页面、不要在 Flow 里 showLoading；Loading / 错误由 `launchRequest` 写入 `ScreenChrome`。
4. 新页面无 DataBinding 表达式时优先 `BaseVb*` + `viewBinding`；真 `@{}` 页继续 DataBinding 轨。
5. 页面只 collect `uiState`，用 `render(state)` 画内容；导航写入 `chrome.route`，由宿主执行。
6. `core-*` 禁止依赖 `user` / `app`。
7. 不要把 `APP_SECRET` 明文放进 HTTP Header（仅本地签名）。
8. 主题使用 `AppBaseTheme`（Material3 DayNight）；品牌色底上的字用 `onPrimary`，不要写死白色。
9. `Config.setDynamicColorEnabled` 默认关；若打开须在 `Config.init()` 之前。屏幕适配、崩溃捕获、夜间模式、Edge-to-Edge、默认占位图同样走 `Config`，且须在 `init()` 前设置。
