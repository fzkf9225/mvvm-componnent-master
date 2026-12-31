# core-base

框架核心 UI / MVVM 基座：Activity / Fragment / ViewModel、历史 widget、helper，以及 **common 体系的资源与 Binding**（R 包名保持 `io.coderf.arklab.common`）。

当前版本：**4.0.1**  
Maven：`io.coderf.arklab.core:base:4.0.1`  
namespace：`io.coderf.arklab.common`

> 注意：本模块 ≠ Demo case 的 Gradle `:base`。Maven 坐标是 `core:base`，对应工程模块是 **`:core-base`**。  
> 升到本预览版见 [MIGRATION-4.0.0.md](../MIGRATION-4.0.0.md)；接入见 [QuickStart.md](../QuickStart.md)。

---

## 4.0.2（未发布）

- 重构网格化菜单自定义控件
- 优化一些代码写法
- 移除`IconDotTextView`控件
- `BaseViewModel` 导航补齐：Activity、Navigation destId + Bundle、系统 Action、自定义路由


## 4.0.1

- 优化一些注释和代码写法

## 4.0.0

破坏性：页面统一由 `BaseViewModel<S : ScreenUiState>` 的 `uiState` 驱动。宿主收集状态并渲染 `ScreenChrome`，页面通过 `render(state)` 绘制业务内容；不再使用 `NetworkRequestUiHost` / `NetworkRequestUiBinder` 作为新页面绑定入口。

- 迁移步骤见 [MIGRATION-4.0.0.md](../MIGRATION-4.0.0.md)
- 请求 Loading、错误提示和路由由 ViewModel 写入 `ScreenChrome`，由宿主统一消费
- **主路径**用 `launchRequest` 自动管理 Loading 票据；`openLoading` / `closeLoading` 仅用于非 `launchRequest` 场景（如扫码解码遮罩），业务默认不要手搓
- `PagingData` 仍走 `dataFlow`，不放入页面 `StateFlow`
- `EmptyUiState` 用于无业务字段页面；有页面字段时定义本页 UiState
- 防连点：`RxView` / `RxMenuView` 改为 `ClickView` / `MenuClickView`，回调 `androidx.core.util.Consumer`，返回 `ClickDisposable`
- 删除 `IRepository`；业务接口不要再继承它
- 同升 `core-ui 1.4.0`、能力模块 `video/scan/webview 1.1.0`
- Rx 网络 / DB / 下载源码见 [mvvm-rx-demo](https://github.com/fzkf9225/mvvm-rx-demo)

## 3.0.0

破坏性：扫码、视频播放、大图预览、WebView / JsBridge 迁到独立模块。本库不再携带 GSY / ZXing / webkit。

- 新坐标与包名见 [MIGRATION-3.0.0.md](../MIGRATION-3.0.0.md)
- 预览改为 `PreviewItem`；附件用 `PreviewItemMapper.from(...)`
- WebView SPI：`WebViewHostInfo.install(...)`，`Config` 不再转发
- Banner / 附件打开预览与播放走可注册回调；接入 gallery / video 后自动注册
- 本库不 `api` 新模块

## 2.7.0

- 迁移文件上传功能到`core-network`，移除旧版的一些工具


## 2.6.0

- 新增`JsBridge`架构，`JsBridge 插件化` 说明见 **[core-webview/WEBVIEW.md](../core-webview/WEBVIEW.md)**
- `MMKV`新增加密算法，和加密存储`API`，同时提供一键迁移能力
- 移除一些过时过度的兼容写法，更新后项目上需要轻微适配
- 优化下载框架，移除`DownloadOptions`配置参数类，移除旧版过度版本的兼容写法，框架更新后续兼容

## 2.5.0

MMKV 敏感库 + Host 错误事件队列。建议同升 **core-network / core-db ≥2.1.0**。完整迁移见 [UPGRADE.md §0.0c](../UPGRADE.md#00c-本轮-base-250--network--db-210--form-3101--media--gnss--mqtt--ws)。

### 兼容增补

| 项 | 说明 |
|----|------|
| `MMKVHelper` Secure | `Config.init` → `initSecureStorage`；`putSecure` / `getSecure*` / `removeSecure*`；`migrateSensitive*Once` + `markSecureMigrated` |
| 业务迁移 | `Config.init` 后调用一次 `UserAccountHelper.migrateSecureStorageOnce()`（或等价）；token / 密码 / UserInfo 走 Secure；`isLogin` **不要**强制 refreshToken |
| `NetworkRequestUiHost` | 错误改为有界 `Channel<AppError>` → `errorEvents`；`NetworkRequestUiBinder` 单消费者；`Cancelled` 不入队 |
| ViewModel `RequestOptions` | `deliverErrorToUi` / `showErrorToast` 仍有效 |

```gradle
implementation 'io.coderf.arklab.core:base:2.5.0'
```

---

## 2.4.0

请求多步短路、`PhotoStackView` 可配置化、WebView 配置收口、预览页指示器开关；Room 实体忽略 DataBinding `mCallbacks`。建议同升 **core-network / core-db ≥2.0.8 / 2.0.5**、**core-form ≥3.10.0**、**core-media ≥4.2.0**。

### 兼容增补

| 项 | 说明 |
|----|------|
| `RequestSession.awaitSuccess` / `awaitRequest` | 成功返回数据；失败交 Host 后抛 `AppErrorThrowable`，整链短路。`BaseViewModel.launchRequest` Session 版已吞掉该异常，Loading 仍在 `finally` 关闭 |
| `collectSuccess` 语义明确 | 失败**不抛**，后续顺序代码仍会执行；依赖上一步结果请改 `awaitSuccess` |
| `PhotoStackView` | 内置展开/收起按钮；`ShapeableImageView` + `PhotoStackAppearance`；完整 XML attrs（尺寸 / 圆角 / 探边 / 按钮文案色位） |
| `PreviewPhotoDialog.setShowPageIndicator` | 默认 `true`；大列表可关圆点指示器，避免海量子 View |
| `WebViewActivity` | 分散字段收拢为 `webViewConfig`；子类统一读配置 |
| `BaseDaoBean` | `@Entity(ignoredColumns = {"mCallbacks"})`，避免 Room 把 DataBinding 回调当列 |

### 多步请求示例

```kotlin
// 单次（推荐 Flow 重载）
launchRequest(flow = { repository.load(id) }) { detail -> … }

// 多步：依赖上一步结果时用 await（任一步失败整链停止）
launchRequest(RequestOptions.cancellable()) {
    val row = repository.findInfoById(id).awaitSuccess()
    repository.update(row).awaitSuccess()
}
```

```gradle
implementation 'io.coderf.arklab.core:base:2.4.0' // 历史；当前请钉 2.5.0
```

---

## 2.3.0

扫码 / WebView / 视频播放 / 大图预览长按菜单统一入口；旧静态 `show` 与 `ImageSaveDialog` 移除。建议同升 **core-form ≥3.9.2**。

### 破坏性

| 项 | 说明 |
|----|------|
| `WebViewActivity` | Java→Kotlin；**删除**全部 `show(Context, …)`。改 `WebViewHelper.show(context, WebViewConfig, …)` / `createIntent` |
| `VideoPlayerActivity` | Java→Kotlin；**删除** `show` 及 `VIDEO_PATH` / `VIDEO_TITLE` 等类常量。改 `VideoPlayerHelper` + `VideoPlayLaunchConfig` |
| `ImageSaveDialog` / `ImageSaveDialogConfig` | **删除**；改 `PreviewActionSheetDialog` / `PreviewActionSheetConfig` / `PreviewActionSheetAction` |
| 预览配置 API | `setGlobalImageSaveDialogConfig` / `setImageSaveDialogConfig` → `setGlobalActionSheetConfig` / `setActionSheetConfig` |
| 扫码包路径 | `helper.QrScanHelper`、`QRCodeUtil`、`utils.zxing.*` **移除** → `io.coderf.arklab.scan.**`（`scan` / `decode` / `action` / `model` / `widget`） |

### 兼容增补

| 项 | 说明 |
|----|------|
| WebView | 新增 `WebViewConfig`、`WebViewHelper`；支持 `setEnableJsBridge` |
| 视频 | 新增 `VideoPlayLaunchConfig`、`VideoPlayerHelper`；本地 `Uri` 默认关边播边缓存 |
| 扫码页 | `CaptureActivity` 重写：冻帧多码点选、风险域名确认、相册 `PickVisualMedia`；共用 `QrCodeConfig` / `DefaultQrCodeActionHandler` |
| 大图识码 | `PreviewGalleryConfig.setGlobalQrCodeConfig`；长按 `PreviewLongPressHelper`（保存 +「识别图中二维码」） |
| PhotoView | `PhotoView` / Attacher / 手势等 Java→Kotlin（包名不变）；手势合并为 `ZoomGestureDetector` |
| 其它 | `ThemeAttrs.surfaceContainerLow`；媒体 Adapter / `AttachmentUtil` 视频改走 Helper；依赖 `kotlinx-coroutines-android` |

### 迁移示例

```kotlin
WebViewHelper.show(context, WebViewConfig.create(url).setTitle(title))
VideoPlayerHelper.show(context, VideoPlayLaunchConfig.create(path).setTitle(fileName))

import io.coderf.arklab.scan.scan.QrScanHelper
import io.coderf.arklab.scan.scan.QrScanConfig

PreviewGalleryConfig.setGlobalActionSheetConfig(config)
PreviewGalleryConfig.setGlobalQrCodeConfig(QrCodeConfig.defaults().copy(confirmBeforeOpen = true))
```

```gradle
implementation 'io.coderf.arklab.core:base:2.3.0'
```

---

## 2.2.1

**ViewPager 族直接迁 ViewBinding**（壳布局无 `@{}` / `<variable>`，原泛型只挂着 `ViewDataBinding`）：

| 类 | 变更 |
|----|------|
| `BaseViewPagerFragment` / `Activity` | 父类改为 `BaseVbFragment` / `BaseVbActivity`；`VB extends ViewBinding` |
| `BaseStyledViewPagerFragment` / `Activity` | 同上 |
| `BaseIndicatorViewPagerFragment` | 同上 |
| 壳布局 | `base_*_tablayout_viewpager.xml` 去掉 `<layout>` |
| `BaseSearchActivity` | 改为 `BaseVbActivity` + `BaseSearchActivityBinding`；`search_view` / `base_search_activity` 去 `<layout>` |
| `BaseSearchTitleActivity` | 改为 `BaseVbActivity`；外壳 VB + 正文 Binding 泛型；原 `@{toolbarConfig.*}` 改为 `applySearchShellConfig` 命令式套用 |

子类**钉死壳 Binding 泛型**即可（如 `BaseTablayoutViewpagerBinding`）；自定义壳换 Binding，控件 id 保持 `viewpager` / `tabLayout` / `ll_tab`（或 Indicator 的 `cl_tab`）。`getLayoutId()` 不再驱动 inflate（VB 由 Binding 决定布局）。`BaseViewPagerAdapter` 无 Binding，未改。

不另提供 `BaseVbViewPager*` / `BaseVbSearch*` 平行类（直接迁更简单）。

```gradle
implementation 'io.coderf.arklab.core:base:2.2.1'
```

---

## 2.2.0

**兼容增补（非破坏）**：在保留既有 **DataBinding 轨** 的前提下，新增 **ViewBinding 轨** 与 Binding 无关的 **Host** 层。存量 `BaseActivity` / `BaseFragment` / 真 DataBinding 页**无需迁移**；空壳页（布局无 `<variable>` / `@{}`）可切到 `BaseVb*`，减少 `<layout>` 与 DataBinding 编译开销。

| 项 | 说明 |
|----|------|
| Host | `io.coderf.arklab.common.base.host`：`BaseHostActivity` / `Fragment` / Adapter / SmartPaging；Auth、Loading、RequestUi、Policy、**ToolbarShell** |
| DataBinding 轨 | `BaseActivity` / `BaseFragment` / `BaseStateful*` / `BaseRecyclerViewAdapter` / `BasePagingAdapter` — **契约不变**，布局仍须 `<layout>` |
| ViewBinding 轨 | `io.coderf.arklab.common.base.viewbinding`：`BaseVbActivity` / `BaseVbFragment` / `BaseVbStateful*` / `BaseVbSmartPagingFragment` / `BaseVbRecyclerViewAdapter` / `BaseVbPagingAdapter` |
| SmartPaging 壳 | `base_smart_paging.xml` **已去掉** `<layout>`；`BaseSmartPagingFragment<VM, T>` 不再带 Binding 泛型 |
| ViewHolder | `BaseViewHolder` 上界为 `ViewBinding`（DataBinding 仍适用） |
| Toolbar | `ActivityToolbarShell` 双轨共用；业务继续 `toolbarBind.getToolbarConfig()` |

### 选轨建议

| 场景 | 选用 |
|------|------|
| 布局有 `<variable>` / `@={}` / BindingAdapter | **DataBinding 轨**（`BaseActivity` 等），不要强迁 |
| 仅找 id、代码里设值 | **ViewBinding 轨**（`BaseVb*`），布局去掉 `<layout>` |
| 列表壳 / SmartPaging | 已与 Binding 解耦；item 可 DB 或 VB（对应 Adapter 轨） |

### ViewBinding 页示例

宿主模块需：

```groovy
buildFeatures {
    dataBinding = true   // 仍依赖框架 DB 资源 / 存量页时保留
    viewBinding = true   // BaseVb* 必需
}
```

官方 ViewBinding **没有** `DataBindingUtil`。框架用 `ViewBindingUtil` 从子类**泛型实参**解析 `XxxBinding` 并反射 `inflate`（带缓存）。  
不能写 `binding.getClass()`：inflate 时 `binding` 还是 null。

```kotlin
@AndroidEntryPoint
class XxxActivity : BaseVbActivity<XxxViewModel, ActivityXxxBinding>() {
    // 泛型已钉死 ActivityXxxBinding，无需 getBindingClass / inflateBinding
    override fun setTitleBar() = "标题"

    override fun initView(savedInstanceState: Bundle?) {
        binding.tvTitle.text = "…"
    }
}
```

```java
public class XxxAdapter extends BaseVbRecyclerViewAdapter<Item, ItemXxxBinding> {
    @Override
    public void onBindHolder(BaseViewHolder<ItemXxxBinding> holder, int pos) {
        holder.getBinding().tvName.setText(mList.get(pos).getName());
    }
}
```

中间抽象层若仍保留 `VB extends ViewBinding` 未钉死，再 override `getBindingClass()`。Release 混淆需保留泛型签名（`core-base` consumer-rules 已含 `-keepattributes Signature`）。

Demo：本仓库 `app` / `user` 已将空壳页迁到 `BaseVb*`，真 DataBinding 页（Verify / Media / Home / Setting 等）仍走原轨。

### 发布与依赖

```gradle
implementation 'io.coderf.arklab.core:base:2.2.0'
```

仅升 `core-base` 即可使用双轨；**不必**同升 network / db（相对 2.0 请求契约无变）。Maven 宿主请显式钉住本坐标，勿只升 `common` 指望传递依赖一定最新。

---

## 2.0.0

**破坏性**（须与 **network / db 2.0.0** 同升）。业务迁移见仓库根目录 [MIGRATION-2.0.0.md](../MIGRATION-2.0.0.md)。

| 项 | 说明 |
|----|------|
| ViewModel | 无泛型 `BaseViewModel`；删除 `createRepository` / `ensureRepository` / `launchUiRequest` |
| 请求入口 | `launchRequest`：推荐 Flow 重载（强制 Host）；多步用 Session + `awaitSuccess` / `collectSuccess`（**2.4.0** 起 await 失败短路） |
| 可见性 | `trackUiRequest` → `protected` |
| Loading 取消 | 仅系统返回 / 手势返回；点外侧不取消 |
| Options | `RequestOptions` UI 字段仅对 `launchRequest` / `collect*` / `await*` 生效；下载 Client 不消费 |

---

## 版本

### 1.10.0

文件下载 / APK 更新：**协程真内核**（与网络栈双轨策略对齐，不是 Rx 外包一层 Flow）：

| 能力 | 说明 |
|------|------|
| `DownloadClient` | 新推荐入口：数据面 `download` / `downloadResult` / `downloadAwait` / `downloadBatch*`，调度 / 权限 / 写盘不经 RxJava |
| `DownloadEngine` + `DownloadWriter` + `DownloadCoroutineApi` | suspend 拉流 + 协程写盘、断点续传、通知栏进度 |
| `DownloadHttpClients` / `DownloadFileNames` | ??????? OkHttp / Retrofit ???????? |
| Loading / 错误 UI | 与 network / db 相同：外层 `launchRequest(RequestOptions)`；Client **不管**遮罩 |
| `UpdateManager`（Kotlin） | 静默 / 对话框更新委托 `DownloadClient`；`update()` 返回 `Job`（原 `Disposable`） |
| 下载内核 | 仅保留协程 `DownloadClient` |

推荐写法（业务通常只处理成功）：

```kotlin
launchRequest(RequestOptions.noLoading()) {
    val file = DownloadClient.getInstance().downloadResult(config).awaitSuccess()
}
```

兼容说明见 [UPGRADE.md §0.2](../UPGRADE.md#02-协程下载真内核base-1100)。

### 1.9.0

Loading 可取消闭环 + 遮罩引用计数（配合 **core-network ≥1.8.0** / **core-db ≥1.7.0**）：

- `LoadingCancelPolicy`：`None` / `CancelRequest` / `CancelRequestAndExit`
- `NetworkRequestUiHost`：Loading 引用计数；`forceHideLoading()`；`RequestLoadingState` 携带 cancelPolicy
- `BaseViewModel`：`launchRequest`（Flow 重载 / Session）/ `cancelUiRequests`；`trackUiRequest` 为 protected
- `LoadingDelegate` / `UIController` / `LoadingProgressDialog`：可取消 + OnCancel → 页面 `onLoadingCancelled`
- `BaseActivity` / `BaseFragment`：取消后按策略留页或 finish / 回退
- `ApiRequestOptions`：`loadingCancelPolicy` + `cancellable()` / `cancellableExit()`
- **默认仍为不可取消**（`None`），兼容历史行为

### 1.7.2

附件列表小图优先缩略图（配合 **core-form ≥3.7.7**）：

- `AttachmentBean.getDisplayPath(preferThumbnail)` / `AttachmentUtil.getDisplayPath`
- `BaseMediaRecyclerViewAdapter.preferThumbnail`（默认 `true`）；列表 Add/Show Adapter 的 Glide 改走展示地址
- 大图 ViewPager 仍加载 `path`；底部相册条优先 `thumbnailPath`

详见 [UPGRADE.md §0.4.3](../UPGRADE.md#043-附件小图优先缩略图base-172--ui-377)。

### 1.7.1

附件实体简化（**破坏性**，需配合 **core-db ≥1.6.2**）：

- `AttachmentBean` 删除 `mainId` / `fieldName`（业务侧持有 `mobileId`，服务端用 `fileId`）
- `AttachmentUtil` 去掉 `mainId`/`field` 参数与 `coverAttachmentList`；新增 `parseIds` / `normalizeIds` / `getFileIds`

详见 [UPGRADE.md §0.4.2](../UPGRADE.md#042-附件模型简化base-171--db-162)、[core-db/README.md](../core-db/README.md)。

### 1.7.0

- 迁移部分工具类至 `core-utils`

### 1.6.0

- M3 night 状态色对齐；Dialog 按钮 style 与页面对齐
- `ToolbarConfig.setLightMode` 已删除 → `setStatusBarIconsLight` / `applyStatusBar`
- `DensityUtil` 弃用 `scaledDensity`；软键盘监听可销毁；删除死代码 `SoftHideKeyBoardUtil`

### 1.2.6
`Config`新增配置
开启（须在 init 前）：
```kotlin
Config.getInstance()
    .setStableImageCacheKeyEnabled(true)
    .addStableImageCacheIgnoredQueryParams("X-Amz-Signature")
    .init(this)
```
通过`Glide`特性注册`prepend 包装器`，解决`MinIO`等一些文件服务中服务地址每次都会变化导致`Glide`缓存测试无法选中的问题，但是其实只是签名等一些算法变化其实是同一张图片，通过配置可以重构缓存策略达到签名等变化可以识别缓存的策略算法

### 1.2.0（相对 1.1.3）

彻底剔除 MVP 页面绑定：删除 `BaseView`；`BaseViewModel` / `IRepository` / `BaseRepository` 不再带页面泛型；请求 UI 经 `NetworkRequestUiHost` + `NetworkRequestUiBinder` 落到页面的 **`RequestUi`**。

已删除旧版 `RequestUiCallback` 及 `RequestUiAdapters`；全链路只使用 `io.coderf.arklab.core.request.RequestUi`（`showLoading` / `hideLoading` / `refreshLoading` / `showError(AppError)` / `onBusinessCode`）。

### 1.1.1（相对 1.1.0）

Material3 控件落地补丁：官方已经能表达的圆角 / 描边不再包一层；官方没有 XML 圆角属性的三个控件改为 `MaterialShapeDrawable`。

**删除（请改用官方控件）**

| 已删除 | 替代 |
|--------|------|
| `CornerButton` | `MaterialButton`：`app:cornerRadius` / `app:backgroundTint` / `app:strokeColor` / `app:strokeWidth` |
| `CornerImageView` | `ShapeableImageView` + `app:shapeAppearanceOverlay`（如 `RoundedShapeAppearanceL`） |
| `RoundImageView` | `ShapeableImageView` + `@style/CircleShapeAppearance` |
| `CornerEditText` / `CounterEditText` | `TextInputLayout` + `TextInputEditText`（密铺可用 `Widget.App.TextInputLayout.Dense`） |

`ShapeableImageView` **填色用 `android:background` / `setBackground()`**。`app:backgroundTint` 只给已有 background 着色，没有 background 时无效（`MaterialButton` 自带 shape 背景，tint 仍然有效）。

**保留并改为 Material3 背景**

- `CornerTextView`、`CircleTextView`、`CornerConstraintLayout`：XML `app:radius` / `app:bgColor` / `app:stroke*`，背景为 `MaterialShapeDrawable`
- `CircleTextView` 文字按圆心 `FontMetrics` 居中，不再 `onDraw` 画圆
- `ClearableEditText` / `PasswordEditText`：官方 `endIconMode` 无法同时清 + 眼、图标尺寸也不同，继续用 compound drawable
- `GridMenuView` 位于 `widget.gridmenu`，继承 `CornerConstraintLayout`；分页走 `ViewPager2` + `RecyclerView`，角标接入 `BadgeHelper`

**其它**

- `CornerShapeHelper`：给 `View` / `ShapeableImageView` / `MaterialButton` 铺圆角；XML 可走 `ShapeView` attrs
- 主题默认 `materialButtonStyle` → `Widget.App.Button`：`insetTop/Bottom=0`、`minHeight=0`，`layout_height` 即视觉高度；Dialog 铺满可用 `Widget.App.Button.Flush`
- `Widget.App.Card.Flush`、`Widget.App.TextInputLayout.Dense`

### 1.1.0（相对 AppCompat 1.0.9）

`AppBaseTheme` 为 Material3 DayNight；Toolbar 为 `AppBarLayout` + `MaterialToolbar`。详见仓库 [UPGRADE.md](../UPGRADE.md)。

---

## 职责

- `BaseActivity` / `BaseFragment`（DataBinding）与 `BaseVb*`（ViewBinding）等页面基类；共享 Host
- Toolbar（`ActionToolbar` / `TitleBar` / `ActivityToolbarShell`）、Loading、通用工具与大量历史 UI 组件
- 统一资源、M3 色板（含 `values-night`）；DataBinding + ViewBinding 双开
- 文件下载 / APK 更新走协程 `DownloadClient`

---

## 依赖

- `api` → `:core-utils`、`:core-ui`、`:core-log`、`:core-autosize`
- `api` → `gsyvideoplayer-java`（布局内 `ArkVideoPlayerView` 的 ViewBinding 生成需解析父类）

业务侧通常通过 `:common` facade 间接依赖，无需单独拆 R。  
屏幕适配实现已下沉到 [`core-autosize`](../core-autosize/README.md)（包名 `io.coderf.arklab.core.autosize`）。

---

## 何时依赖

需要基类 / 通用 UI / Binding 资源时（推荐经 `common`，Maven 仍建议显式钉 base）：

```gradle
implementation 'io.coderf.arklab.core:base:2.5.0'
// 或
implementation project(':core-base')
```

---

## 发布

```bash
./gradlew :core-base:publish
```
