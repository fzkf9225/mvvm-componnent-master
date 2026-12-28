# core-form

可选 UI 能力库：通用表单与若干可复用界面组件（日历、文件展示等）。

| 项 | 值                               |
|----|---------------------------------|
| 当前版本 | **5.0.1**                       |
| Maven | `io.coderf.arklab.ui:ui:5.0.1`  |
| namespace | `io.coderf.arklab.ui`           |
| Gradle 模块 | `:core-form`（原 `:commonui`）     |

> **模块重命名**：工程模块由 `commonui` 改为 `core-form`；**包名与 Maven 坐标不变**（`io.coderf.arklab.ui:ui`）。依赖请写 `project(':core-form')` 或上述 Maven 坐标。  
> 勿与 `io.coderf.arklab.core:ui`（`:core-ui`，Activity 委托层）混淆。

需要与 **core-base ≥4.0.0**、**core-gallery ≥1.0.1**、**core-video ≥1.1.0**、**core-media ≥5.0.0**、**core-network ≥3.0.0** 一起使用。迁移见本页 [5.0.0 迁移说明](#500-迁移说明) 和 [MIGRATION-4.0.0.md](../MIGRATION-4.0.0.md)。

---

## 版本
### 5.0.1 — 2026-12-28
- 新增全局配置工具类`FormMediaGlobalConfig`，单个实例优先级高于此配置
- 半屏 `AlbumSheetConfig` 增加原图默认勾选 / 可否修改；Form 可用 `app:showOriginal`、`app:originalChecked`、`app:originalEditable`、`app:showMerge` 覆盖。`compress` 在未显式指定原图默认时，会推导半屏默认是否勾选原图

### 5.0.0 — 2026-12-24

- 自动上传状态迁入 `FormMediaUploadViewModel.uiState`，按生命周期收集并回写附件状态
- 移除上传 ViewModel 的 `Application` 构造参数和 `uploadStatus` LiveData；不再通过 `RequestUi` / `NetworkRequestUiBinder` 接管页面状态
- 属于破坏性升级，迁移方式见下方 [5.0.0 迁移说明](#500-迁移说明)

## 5.0.0 迁移说明

`5.0.0` 将自动上传状态迁入 UiState，并依赖 `core-media 5.0.0` 的媒体结果协议。这是破坏性版本，旧的 ViewModel 构造方式和 LiveData 观察方式不再保留。

### 更新依赖

```gradle
implementation 'io.coderf.arklab.ui:ui:5.0.0'
implementation 'io.coderf.arklab.media:media:5.0.0'
```

工程内依赖使用 `implementation project(':core-form')`，并确保 `core-media`、`core-base` 与上面版本满足要求。

### 自动上传状态

表单控件的常规接入方式不变：配置自动上传后，在页面创建完成时调用控件的 `bindLifecycle(owner)`。控件内部会取得独立的 `FormMediaUploadViewModel`，收集其 UiState，并将最近一条附件状态回写到 adapter。

若业务代码直接使用 `FormMediaUploadViewModel`，按以下方式迁移：

| 旧用法 | 新用法 |
|---|---|
| `FormMediaUploadViewModel(application)` | `FormMediaUploadViewModel()`；Factory 不再接收 Application |
| `uploadStatus: LiveData<UploadItemUi>` | `uiState: StateFlow<FormMediaUploadUiState>`，读取 `lastUpload` |
| `NetworkRequestUiBinder` 绑定上传请求 UI | 页面宿主收集 `chrome`；表单 binder 只负责上传条目状态 |
| `FormMedia.resolveRequestUi(...)` 子类覆盖 | 删除覆盖；上传 VM 不再通过 `RequestUi` 查找宿主 |

```kotlin
FormMediaUploadBinder.bind(owner, viewModel, context) { uploadItem ->
    // 按 mobileId 和 status 更新对应附件
}
```

`FormMediaUploadUiState` 实现 `ScreenUiState`。上传 ViewModel 的 `chrome` 可由表单 binder 委托页面的 `ScreenChromeHost` 渲染；页面自己的 `ScreenUiState` 仍由页面 ViewModel 持有。

### 复合页约定（页面 VM + 上传 + 选图）

| 状态来源 | 职责 |
|----------|------|
| 页面 `BaseViewModel.uiState` | 业务字段 + **页面级** chrome（进页加载、提交） |
| `FormMediaUploadViewModel.uiState` | 单条上传进度；`FormMediaUploadBinder` 可用 `bindChromeOnly` 把上传 chrome 挂到页面宿主，避免业务再写一套 Loading |
| `MediaHelper` / 会话 uiState | 选择、压缩、水印结果；优先 `MediaUiStateBinder`（Form 控件内部已接好） |

同一页不要对**同一条**媒体结果既走 Binder 又手动 `collect mediaHelper.uiState`。需要汇总到页面字段时，在 Binder 回调里 `updateState` 即可。

### 媒体结果协议

Form 内部已改用 `core-media` 的 `MediaUiStateBinder` 消费选择和压缩结果。使用 `FormImage`、`FormVideo`、`FormFile`、`FormImageAndVideo` 的页面不需要自行接管该结果流。若业务代码直接订阅 `MediaHelper`，请按 [core-media README 的迁移说明](../core-media/README.md#500-迁移说明) 迁移。

### 破坏性 API 清单

- 移除 `FormMediaUploadViewModel(Application)` 构造方式及对应 Factory 参数。
- 移除 `uploadStatus` LiveData；状态现在来自 `FormMediaUploadViewModel.uiState`。
- 移除 `FormMedia.resolveRequestUi()` 及 `RequestUi` 绑定路径。
- 依赖的媒体结果观察协议迁移到 `core-media 5.0.0`。

`autoUpload == false` 的表单不会创建上传 ViewModel；普通选择、adapter 展示和手动上传入口保持原有功能。

### 4.0.0

- 显式依赖 `core-gallery` / `core-video`；附件预览改为 `PreviewItemMapper.from(...)`
- 视频播放入口迁到 `io.coderf.arklab.video`

### 3.10.2

- 修复同一个页面出现多个 `Form***` 附件控件时冲突导致无法获取选择结果问题
- 迁移原来`WebView`增强版基础框架到`core-media`
- 修复图片视频选择回调异常的问题

### 3.10.1

小修（跟随 base / media）。无 API 迁移项。

### 3.10.0

媒体表单自动上传协程化；选择器类型可 XML / 代码配置。

#### 破坏性

| 项 | 说明 |
|----|------|
| `FileApiService.performUpload` | `Observable` → **`suspend`**，返回 `Map` |
| `FormMedia.setRequestUi` / `setFileApiService` | 上传路径移除；改由 `bindLifecycle` 内 `FormMediaUploadViewModel` + `MediaUploadConfig` |
| `FormMediaUploadHelper` | **删除**；上传走 `MediaUploadRepository` |
| Rx 依赖 | 本模块不再直接依赖 RxJava / RxAndroid / retrofit rx adapter |

#### 兼容增补

| 项 | 说明 |
|----|------|
| `app:chooseType` | `default` / `pick`（默认）/ `sheet`；对应 `MediaPickerTypeEnum`；也可 `setChooseType`（须在 `bindLifecycle` 前） |
| `FormMediaUploadViewModel` | 选完即传 / 重试；状态经 LiveData 回写 adapter；无全屏 Loading |
| `MediaUploadRepository` | 继承 `BaseNetworkRepository`，挂 `MediaUploadConfig.fileApiService` |
| 压缩与原图 | 半屏勾选「原图」时跳过压缩（依赖 media `sendOriginal`） |
| Result key | `bindLifecycle` 自动按控件 id 生成 Activity Result 前缀 |

```xml
<io.coderf.arklab.ui.form.FormImage
    app:chooseType="sheet"
    app:autoUpload="true"
    … />
```

```java
formImage.setChooseType(MediaPickerTypeEnum.SHEET);
formImage.bindLifecycle(this);
```

### 3.9.2

跟随 **core-base 2.3.0** 的启动入口统一：

| 项 | 说明 |
|----|------|
| WebView 选图 | 原 `UiWebViewActivity` 已删除；本轮 `MediaWebViewActivity` 亦已删除，选文件走系统选择 |
| `FileAddAdapter` / `FileShowAdapter` | 视频预览改 `VideoPlayerHelper` + `VideoPlayLaunchConfig` |

```java
WebViewHelper.show(context, WebViewConfig.create(loadUrl).setTitle(title));
```

### 3.7.7

- `FormMedia` 新增 `app:preferThumbnail`（默认 `true`）与 `setPreferThumbnail(boolean)`：列表/宫格小图优先 `AttachmentBean.thumbnailPath`，无则回退 `path`
- 经已有 `applyPreviewPhotoConfigure` 下发到媒体 Adapter；大图预览、上传仍用 `path`
- 需配合 **core-base ≥1.7.2**

详见 [UPGRADE.md §0.4.3](../UPGRADE.md#043-附件小图优先缩略图base-172--ui-377)。

### 3.7.6

- **破坏性**：移除 `app:formInputType` / `app:formImeOptions`，请改用 `android:inputType` / `android:imeOptions`（由 `FormEditText` / `FormEditArea` 读取并应用到内部 EditText）
- 删除 `attr.xml` 中对系统 inputType/imeOptions flag 的冗余拷贝

### 3.7.5

- `FormHost.validateAll` 覆盖 `FormConstraintLayout` 与 `FormMedia`（`FormValidatable`）
- 媒体 `required` + `minCount`（默认 1）参与整页校验；`setError` 仅底线变色
- 日期/时间选择确认写回 `dataSource`；子类读属性统一走 `obtainFormUi`（formStyle 生效）
- `formEditable`：显式 false 等同 `setEnabled(false)`；未设置不改变现状
- FormRichText 走基类 dataSource 生命周期；Binding AttrChanged / TextWatcher 防重复注册

### 3.7.4

- `FormHost.validateAll` / `validate()` 薄 API
- Form dataSource 回调防泄漏
- `FormMedia.itemBg` 走主题色

### Form 样式扩展（相对 3.7.0）

- 主题 attr `formStyle` + 默认 style `Widget.App.Form`；默认尺寸在 `dimens.xml`，宿主可全局覆盖
- 新增 `requiredText` / `requiredTextColor` / `bottomBorderHeight`
- 运行时：`setFormStyleOverlay(styleRes)`、`applyFormConfig(FormUiConfig)`

宿主 Theme 示例：

```xml
<item name="formStyle">@style/Widget.App.Form</item>
```

### 样式优先级（只记这一条）

```
控件 XML app:*  >  Theme formStyle  >  Widget.App.Form  >  dimens / ThemeAttrs
```

运行时另有 `setFormStyleOverlay` / `applyFormConfig(FormUiConfig)`，**仅用于换肤或动态表单**；日常请：

1. 在宿主 Theme 挂 `formStyle`（继承 `Widget.App.Form` 改默认）
2. 单控件例外才写 XML attrs
3. 不要四通道齐上

### 校验

- 单行：`form.validate()`（`required` 且空 → `setError`）；媒体看条数是否 ≥ `minCount`（默认 1）
- 整页：`FormHost.validateAll(root)`（遍历 `FormValidatable`：输入行 + 媒体行，失败聚焦并滚动）
- **不**默认绑定 `annotation` 的 `EntityValidator`

```java
if (!FormHost.validateAll(binding.formContainer)) {
    return;
}
// 提交
```

### 3.7.2（相对 3.7.0）

新增 `formStyle` 方式可全局配置默认样式能力，新增 `applyFormConfig` 配置方法和动态配置类文件 `FormUiConfig`,见 [FormUiConfig.java](../core-form/src/main/java/io/coderf/arklab/ui/api/FormUiConfig.java)

### 3.7.0（相对 3.6.2）

跟随 core-base 1.2.0：`FormMedia` 等去掉 `setBaseView`，改为 `setRequestUi(RequestUi)`（传 ViewModel 的 `NetworkRequestUiHost` 或其它 `RequestUi` 实现）。

### 3.6.1（相对 3.6.0）

跟随 core-base 1.1.1 的控件落地，表单容器不再自己铺圆角背景。

- `FormConstraintLayout` / `FormMedia` 改为继承 `CornerConstraintLayout`，XML `app:radius` / `app:bgColor` / `app:stroke*` 由父类处理
- 文件选择适配器等圆角改为 `CornerShapeHelper` + `ShapeableImageView`
- 登录等页的 `ShapeableImageView` 填色改为 `android:background`（`backgroundTint` 无效）

业务 XML 里若仍写已删除的 `CornerButton` / `CornerImageView` / `CornerEditText`，请改成官方控件，见 [core-base/README.md](../core-base/README.md)。

### 3.6.0（相对 3.5.1）

Material3 DayNight；日历选中日默认字色为 `onPrimary`。详见仓库 [UPGRADE.md](../UPGRADE.md)。

---

## 职责

- 表单组件与通用 UI 封装（日历选中日默认字色为 `onPrimary`，与品牌色底配对）
- 依赖核心栈（`core-base` / `core-network`），部分能力内部使用 `core-media`

---

## 依赖

- `api` → `:core-base`、`:core-network`
- `implementation` → `:core-media`

**不**再依赖 `common` facade。宿主若只引本库，会带上对应 core；媒体实现按需由 app 侧处理 Gateway。

---

## 何时依赖

需要表单 / 通用 UI、超出 `core-base` 内置 widget 时：

```gradle
implementation 'io.coderf.arklab.ui:ui:5.0.0'
// 或
implementation project(':core-form')
```

> 勿与 `io.coderf.arklab.core:ui`（`:core-ui`）混淆。

---

## 发布

```bash
./gradlew :core-form:publish
```
