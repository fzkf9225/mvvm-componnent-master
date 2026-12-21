# 模块说明与使用指南

> 对应版本（以各模块 `build.gradle` 为准）：**common `5.0.0`** · **core-base `3.0.0`** · **core-video `1.0.0`** · **core-scan `1.0.0`** · **core-gallery `1.0.0`** · **core-webview `1.0.0`** · **core-network `2.5.0`** · **core-db `2.1.2`** · **core-ui `1.3.3`** · **core-utils `1.3.0`** · **core-log `1.3.0`** · **room-processor `1.2.0`** · **core-ws `1.0.3`** · **core-form `4.0.0`** · **core-media `4.3.0`** · **core-speak `1.1.4`** · **core-gnss `4.2.0`** · **core-mqtt `1.6.4`**  
> **本轮（base 3.0）：** 扫码 / 视频 / 预览 / WebView 拆成独立能力模块。详见 [MIGRATION-3.0.0.md](./MIGRATION-3.0.0.md)。  
> **core-base 2.2.0** ViewBinding 双轨见 [UPGRADE.md §0.0](./UPGRADE.md#00-core-base-220viewbinding-双轨兼容增补)；剔除 `BaseView` 见 [UPGRADE.md §2](./UPGRADE.md#2-120彻底剔除-baseview--mvp-页面绑定)。  
> 本文说明各模块职责、依赖关系与日常用法。升级请看 [UPGRADE.md](./UPGRADE.md)。

> **升到 core-* 2.0.0：** 请读 [MIGRATION-2.0.0.md](./MIGRATION-2.0.0.md)。  
> **升到 core-base 2.2.0：** 存量 DataBinding 页可不改；空壳页可选 `BaseVb*`。

---

## 1. 总览

```
app（组装：Hilt / Demo）
  ├─ user（业务）──? userapi（UserService / UserInfo / Router）
  │              └─? base（Gateway、配置、BaseApp* …）  ← case 基建，非框架
  │                      ▲
  │                      │ 实现绑定在 app（适配 media / mqtt）
  ├─ mqttcomponent ──────┘ MessageGateway
  ├─ core-media ──────────┘ MediaGateway
  ├─ core-speak（语音，可选；本期无 Gateway）
  ├─ core-form / core-gnss / core-ws / …
  └─ common（facade）── api ── core-network / core-db / core-ui
                              core-video / core-scan / core-gallery / core-webview
                                      │
                                      ▼
                               core-base ← core-utils / core-log / core-autosize
```

`core-base` 不 `api` 新能力模块。`common` 继续聚合，供 Demo / 旧入口使用。

**业务侧推荐入口：**

```gradle
implementation project(':common')   // 或 Maven: common:5.0.0；建议显式钉 base:3.0.0 与所需能力模块
implementation project(':base')     // Gateway / AppPropertiesConfig / BaseAppActivity 等
implementation project(':userapi')  // 仅需要用户契约时
```

`common` 是兼容门面：本身几乎无业务代码，通过 `api` 把 `core-*` 透传出去，便于旧工程继续只依赖一个坐标。

> **命名注意：** Gradle 模块 `:base`（case）≠ Maven `io.coderf.arklab.core:base`（框架 `:core-base`）。

---

## 2. 核心分层模块

### `common`（facade）

| 项 | 说明 |
|----|------|
| 职责 | 依赖聚合（facade，统一入口） |
| 包名 / namespace | `io.coderf.arklab.common.facade` |
| 何时用 | 宿主 / 业务模块统一依赖此入口即可 |
| 注意 | Manifest 不要再声明相对类名组件；基座 Activity 在 `core-base`，扫码 / 播放 / WebView Activity 分别在对应能力模块，`InitProvider` 在 `core-autosize` |

### `core-base`

| 项 | 说明 |
|----|------|
| 职责 | Host + **DataBinding / ViewBinding 双轨**页面基类、`BaseViewModel`、历史 widget、helper、**全部 common 资源** |
| namespace | `io.coderf.arklab.common`（保留旧 R / 包名，业务 import 基本不用改） |
| 何时用 | 一般通过 `common` 间接依赖；Maven 宿主请显式钉 `io.coderf.arklab.core:base:3.0.0` |
| 双轨 | DB：`BaseActivity` / `BaseFragment` / `Base*Adapter`；VB：`base.viewbinding.BaseVb*`；共享 `base.host` + `ActivityToolbarShell`。空壳页推荐 VB，真 `@{}` 页留 DB。见 [core-base/README.md](./core-base/README.md#220) |
| 能力 | 扫码 / 视频 / 预览 / WebView 已迁出，见下方独立模块。`core-base` 只保留打开回调 SPI |
| 现状 | 主题为 Material3，`ActionToolbar` / `TitleBar` 为 `MaterialToolbar`。SmartPaging 壳已无 `<layout>`。 |
| 请求 | **无泛型** `BaseViewModel` + 唯一入口 `launchRequest`（推荐 Flow 重载；多步 Session + `awaitSuccess` / `collectSuccess`）；页面 bind `networkRequestUiHost`。**【已过时】** `BaseRxViewModel`（Rx 存量）。已删除 `createRepository` / `ensureRepository` / `launchUiRequest`。 |

### `core-network`

| 项 | 说明 |
|----|------|
| 职责 | Retrofit / OkHttp 封装、旧 `RepositoryImpl*`、新 `BaseNetworkRepository` |
| 依赖 | `api` → `core-base`；**不依赖** `core-db`（网络与 Room 分层独立） |
| 新 API | `RequestOptions`（在 core-base）/ `RequestResult` / `AppError` / `RequestUi` |
| 旧 API | `RepositoryImpl`（Rx）仍保留；过渡层 `FlowRepositoryImpl` **已删除**，协程请用 `BaseNetworkRepository` |

**推荐：ViewModel Flow 重载 `launchRequest` + Repository 只返回 Flow（无 UI）：**

```kotlin
class XxxRepository @Inject constructor(
    private val api: XxxApi
) : BaseNetworkRepository(boundApiService = api) {
    fun load(): Flow<RequestResult<Xxx>> = request { api.getXxx() }
}

// ViewModel（内部强制 Host；showLoading / deliverErrorToUi 只写在这里）
fun load() {
    launchRequest(
        options = RequestOptions.cancellable(),
        flow = { xxxRepository.load() }
    ) { /* 更新 LiveData / StateFlow */ }
}
```

**分页**：列表翻页不走 `launchRequest`；用 `NetworkFlowPagingViewModel`（默认 `onAppError` → Host）。页内详情仍用上面的 `launchRequest`。

**【已过时】Rx**：可用 `BaseRxViewModel.subscribeRequest`（Demo：`LegacyRxSampleViewModel`）；勿在新功能扩展 Repository 内 UI 耦合。

Demo 参考：`SampleCoreNetworkRepository`、`LoginViewModel`、`DemoFlowPagingViewModel`（含 `awaitSuccess` 链式写法参考）、`VerifyViewModel`（Room 多步 `awaitRequest`）。

### `core-db`

| 项 | 说明 |
|----|------|
| 职责 | Room DAO / Database / Entity / `RoomRepository*` / `DefaultRoomRepository`（无 RequestUi，对齐网络层） |
| 何时用 | 本地持久化；经 `common` 或直接 `api project(':core-db')`；UI 走 ViewModel `launchRequest` |

### `core-ui`

| 项 | 说明 |
|----|------|
| 职责 | Activity 委托：`ToolbarDelegate`、`InitDataPolicy` 等 |
| 现状 | 代码量少；控件仍在 `core-base`（受 R/DataBinding 限制） |
| 用法 | `BaseActivity` 已接入 `InitDataPolicy`（默认 `AlwaysInitData`） |

### `core-utils`

| 项 | 说明 |
|----|------|
| 职责 | 无 Android R 依赖的轻量工具与通用扩展（`CoreLogger`、日期/数值/密度/View 等）；Runnable 门面 **`CoreExecutors`** |
| 包名 | `io.coderf.arklab.core.utils`；扩展统一在 `io.coderf.arklab.core.utils.ext` |
| 现状 | 已从 `core-base` 下沉原 `Extensions.kt`；`DrawableUtil` 等带 R / 重 UI 的仍留在 `core-base` |
| 新代码 | `import io.coderf.arklab.core.utils.ext.*`（勿再依赖 `common.utils.common` 下的旧扩展）；后台 Runnable 用 `CoreExecutors.io()` / `bounded()` / `serial()` / `cpu()` / `main()` |
| 兼容 | `core-base` 的 `Extensions.kt` 仍保留同签名 `@Deprecated` 转发；旧 `ThreadExecutor*` 已移除，请用 `CoreExecutors` |
| Maven | `io.coderf.arklab.core:utils:1.2.3` |

#### util 说明（暂缓整批迁入 core-utils）

整库工具迁 `core-utils` 暂不划算（`annotation` 为纯 Java，`core-utils` 为 Android Library；收益低于改包成本）。  
当前约定：

- 新 Kotlin 扩展可选用 `core-utils` `ext.*`；历史 Java 工具多数仍在 `core-base`
- `DensityUtil.setDensity` 已废弃为空操作（防泄漏），屏幕适配走 AutoSize
- `RegexUtils`：业务通用校验在 `core-utils`（`io.coderf.arklab.core.utils.RegexUtils`）；`annotation` 内仍有表单校验同源副本，双份收敛以后再说

### `core-autosize`

| 项 | 说明 |
|----|------|
| 职责 | 今日头条密度适配（AndroidAutoSize）：`AutoSize` / `AutoSizeConfig` / `InitProvider` |
| Maven | `io.coderf.arklab.core:autosize:1.1.0` |
| namespace | `io.coderf.arklab.core.autosize` |
| 包 | Kotlin 实现；与 namespace / Maven 对齐；子包 `strategy` / `lifecycle` / `external` / `unit` / `util` / `internal` |
| 依赖 | **无** `core-utils` / 其它 project；Java 可调（无 ktx 双轨） |
| 何时用 | 一般经 `core-base` / `common` 间接依赖；仅需适配时可显式依赖本模块 |
| 开关 | `Config.setAutoSizeEnabled`（须在 `Config.init` 前）；宿主 meta：`design_width_in_dp` / `design_height_in_dp`；Kotlin：`AutoSizeConfig.configure { }` |
| 说明 | 详见 [core-autosize/README.md](./core-autosize/README.md)；下游应用升版本后回归即可，调用面一般无需改 |

---

## 3. 业务与能力模块

| 模块 | 职责 | 业务应如何依赖 |
|------|------|----------------|
| `base` | **Demo/case 基建**（非框架）：`MediaGateway` / `MessageGateway`、`AppPropertiesConfig`、`BaseAppActivity`、通用枚举等 | `api`/`implementation project(':base')` |
| `userapi` | 用户模块对外契约（`UserService` / `UserInfo` / Router） | `implementation project(':userapi')` |
| `user` | 用户业务 UI / 逻辑 | 依赖 `common` + `base` + `userapi`，**禁止**直接依赖 mqtt / media |
| `mqttcomponent` | MQTT 实现（`MqttClient` 等） | 仅 app 依赖；Gateway 适配写在 app |
| `core-media` | 拍照/选图/压缩（`MediaHelper` 等）；依赖 gallery 做预览 | 仅 app 依赖；Gateway 适配写在 app |
| `core-video` | 视频播放（GSY 定制）；`VideoPlayerActivity` | 不走 `common` 时按需；form 已显式依赖 |
| `core-scan` | 相机扫码 / 识码 / ZXing；`CaptureActivity` | 需要扫码时按需 |
| `core-gallery` | 大图预览；入参 `PreviewItem` | form / media 已显式依赖；不走 `common` 时自行声明 |
| `core-webview` | WebView 容器与 JsBridge；`WebViewActivity` | 不走 `common` 时按需；**不**强制依赖 scan |
| `core-speak` | 仿微信输入法语音：`SpeakHelper.attach(View)` / `SpeakButton` 便捷壳 / `VoiceFileStore` / Room | 按需；本期无 Gateway/ASR；详见 [core-speak/README.md](./core-speak/README.md) |
| `core-form` | 表单等通用 UI 组件 | 按需；`FormHost.validateAll` / `formStyle` 见 core-form README |
| `core-gnss` | 定位能力（`GpsStarter`）；本轮已删除 WebView 增强壳 | 按需；见下方边界 |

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
| WebView GNSS 增强壳 | 本轮已删除；以后如需再以 `core-webview-gnss` 加回 |
| Session 轨迹缓冲 / GPX·CSV | 可选；`GpsSettingConfig.maxLocationHistorySize` 默认 **1000**（`0`=不限制） |
| 实时位置上报 | **不在本库**；宿主自行接 `core-ws` / MQTT / HTTP（原 Netty `socket` 包已删除） |
| 进程级 `getInstance()` 单例 | 注意跨会话串扰；停止定位时调用 Session `clear` |

#### core-media 能力边界

| 能力 | 建议 |
|------|------|
| `MediaHelper` 选图/拍照/压缩 + app 侧 `MediaGateway` | **保留**（组件化主路径）；`previewImages` 适配 gallery `PreviewPhotoDialog` |
| `MediaWebViewActivity` / `MediaWebChromeClient` | 本轮已删除；以后如需再以 `core-webview-media` 加回 |
| 压缩 4.0：Media3 Transformer + ImageDecoder/WebP | 已落地；业务经 `MediaGateway`，勿直接依赖 `core-media` |
| `MediaBuilder` 默认 `PICK` | 与 Hilt / Form 一致；MIME 过滤用 `DEFAULT`；半屏相册用 `SHEET` + `setAlbumSheetConfig` |
| 平行 `UIController` / `DebugUtil` / `LogUtil` | 计划删除，收敛到 core |
| `core-form` → `implementation core-media` | 已知耦合（Form 是框架 UI，可直连）；`bindLifecycle` 已自动设 Result key 前缀 |
| `core-ws` | WebSocket（OkHttp，对齐 core-mqtt 分层） | 按需；业务信封勿写入框架 |
| `annotation` / `room-processor` | 校验注解与 Room 处理器 | 按需 |
| `app` | Demo 组装：Hilt Module、Gateway 适配与绑定 | 宿主样板 |

---

## 4. Gateway 用法（组件解耦）

业务模块**只依赖接口**，实现由 app 注入。

### MessageGateway（MQTT）

```kotlin
@Inject lateinit var messageGateway: MessageGateway

messageGateway.connect()
messageGateway.subscribe("topic/x") { topic, payload -> /* … */ }
```

绑定示例见 `app/.../di/GatewayModule.kt`、`app/.../mqtt/MqttMessageGateway`。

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
- 参考：`FeedBackActivity`（Activity）、`MeFragment`（Fragment）

**禁止：** 在 `user` 等业务 module 的 `build.gradle` 里写 `mqttcomponent` / `core-media`。  
**禁止：** `core-media` / `mqttcomponent` / `core-*` 依赖 `:base` / `userapi`。

字典类枚举（如业务 `DicTypeEnum`）按项目放在各自的 case `:base`，Demo 不内置业务字典码。

---

## 5. Maven 发布坐标

推送需环境变量 `ALIYUN_USER_NAME` / `ALIYUN_PASSWORD`，例如：

```bash
./gradlew :common:publish
./gradlew :core-base:publish :core-video:publish :core-scan:publish :core-gallery:publish :core-webview:publish
./gradlew :core-network:publish :core-db:publish :core-ui:publish :core-utils:publish :core-log:publish :core-autosize:publish
```

| 模块 | 坐标 |
|------|------|
| common | `io.coderf.arklab.common:common:5.0.0` |
| core-base | `io.coderf.arklab.core:base:3.0.0`（能力模块已拆出；见 [MIGRATION-3.0.0.md](./MIGRATION-3.0.0.md)） |
| core-video | `io.coderf.arklab.core:video:1.0.0` |
| core-scan | `io.coderf.arklab.core:scan:1.0.0` |
| core-gallery | `io.coderf.arklab.core:gallery:1.0.0` |
| core-webview | `io.coderf.arklab.core:webview:1.0.0` |
| core-network | `io.coderf.arklab.core:network:2.5.0`（见 [core-network/README.md](./core-network/README.md)） |
| core-db | `io.coderf.arklab.core:db:2.1.2`（见 [core-db/README.md](./core-db/README.md)） |
| core-ui | `io.coderf.arklab.core:ui:1.3.3` |
| core-utils | `io.coderf.arklab.core:utils:1.3.0` |
| core-log | `io.coderf.arklab.core:log:1.3.0` |
| core-autosize | `io.coderf.arklab.core:autosize:1.1.0` |
| room-processor | `io.coderf.arklab.room:room-processor:1.2.0`（见 [room-processor/README.md](./room-processor/README.md)） |
| core-mqtt | `io.coderf.arklab.mqtt:mqtt:1.6.4` |
| core-ws | `io.coderf.arklab.ws:ws:1.0.3` |
| core-media | `io.coderf.arklab.media:media:4.3.0`（原 `commonmedia`；预览走 gallery） |
| core-speak | `io.coderf.arklab.speak:speak:1.1.4`（可选；见 [core-speak/README.md](./core-speak/README.md)） |
| core-form | `io.coderf.arklab.ui:ui:4.0.0`（原 `commonui`；显式依赖 gallery + video） |
| core-gnss | `io.coderf.arklab.gnss:core-gnss:4.2.0`（原 `googlegps`，包名 `io.coderf.arklab.gnss`，无旧坐标兼容） |
| annotation | `io.coderf.arklab.annotation:annotation:3.3.2` |

宿主若只引 `common`，会通过 POM / `api` 依赖带上对应 `core-*`（以实际发布 POM 为准）。Maven 工程请按 [UPGRADE.md 文首](./UPGRADE.md) **显式钉版本**，避免传递依赖解析到旧 POM。

---

## 6. 新代码约定

1. 业务不直接依赖 mqtt / media 实现模块，只依赖 Gateway。
2. 新网络代码优先 `BaseNetworkRepository.request` + ViewModel `launchRequest`，勿再扩 `sendRequest` 重载。
3. Repository 不要持有页面、不要在 Flow 里 showLoading；Loading / 错误由 `launchRequest` 写 Host。
4. 新页面无 DataBinding 表达式时优先 `BaseVb*` + `viewBinding`；真 `@{}` 页继续 DataBinding 轨。
5. `core-*` 禁止依赖 `user` / `app`。
5. 不要把 `APP_SECRET` 明文放进 HTTP Header（仅本地签名）。
6. 主题使用 `AppBaseTheme`（Material3 DayNight）；品牌色底上的字用 `onPrimary`，不要写死白色。
7. `Config.setDynamicColorEnabled` 默认关；若打开须在 `Config.init()` 之前。屏幕适配、崩溃捕获、夜间模式、Edge-to-Edge、默认占位图同样走 `Config`，且须在 `init()` 前设置。
