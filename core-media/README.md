# core-media

可选媒体能力库：选图 / 拍照 / 录像 / 压缩 / 水印 / 裁剪等（`MediaHelper` / `MediaBuilder` …）。

| 项 | 值                                    |
|----|--------------------------------------|
| 当前版本 | **5.0.1**                            |
| Maven | `io.coderf.arklab.media:media:5.0.1` |
| namespace | `io.coderf.arklab.media`             |
| Gradle 模块 | `:core-media`（原 `:commonmedia`）      |

> **模块重命名**：工程模块由 `commonmedia` 改为 `core-media`；**包名与 Maven 坐标不变**（`io.coderf.arklab.media:media`）。依赖请写 `project(':core-media')` 或上述 Maven 坐标。

---

## 职责

- 选图、拍摄、文件/音频选择、压缩、水印、独立裁剪页
- 三种选择器：`PICK`（系统 Photo Picker，默认）/ `DEFAULT`（OPEN_DOCUMENT）/ `SHEET`（自研半屏相册）
- 提供 Hilt 作用域下的 `MediaHelper`（`MediaModule`）
- **不**依赖 case 层 `userapi` / `:base`；Gateway 适配写在宿主 app

---

## 接入路径（怎么选）

| 场景 | 用法 |
|------|------|
| 业务 module（如 `:user`） | 只注入 `:base` 的 `MediaGateway`；由 app 的 `MediaHelperGateway` 适配 |
| 框架 UI（`core-form` Form*） | 可直连 `MediaHelper` / `MediaBuilder`（Form 已自动设 Result key 前缀；可用 `app:chooseType`） |
| WebView 选图增强 | 本轮已删除 `MediaWebViewActivity` / `MediaWebChromeClient`；以后如需再以 `core-webview-media` 加回 |
| Demo / 组装层 | 可直连 `MediaHelper` 验证全能力 |
| 自定义相机预览控件 | 用 `core-base` 的 `CameraHelper` / `CameraView`，**不是** `MediaHelper.camera()`（后者调系统相机） |
| 大图预览 | `core-gallery` 的 `PreviewPhotoDialog`；半屏相册构造 `PreviewItem` |

---

## 依赖

- 工程内：`api project(':core-log')`、`api project(':core-base')`（≥4.0.0）、`api project(':core-gallery')`（半屏 Adapter 走 `BaseVb*`，需 ViewBinding；预览走 gallery）
- Media3 Transformer / Effect / Common **1.11.1**（视频压缩）
- 对外：`appcompat` / `material` / `activity` / `lifecycle` / Hilt / ExifInterface 等（见 `build.gradle`）

---

## 何时依赖

**仅 app（组装层）** 依赖本模块并做 Gateway 绑定；业务模块应注入 `MediaGateway`（在 case `:base`），禁止直接依赖 media：

```gradle
// app
implementation 'io.coderf.arklab.media:media:5.0.0'
```

Demo 参考：`app/.../media/MediaHelperGateway`、`MediaGatewayModule`、`MediaActivity`。

---

## 用法说明

### 1. Hilt 注入（推荐）

```java
@Inject
@ActivityMediaHelper   // Fragment 用 @FragmentMediaHelper
MediaHelper mediaHelper;
```

```java
mediaHelper.getMediaBuilder()
    .setImageMaxSelectedCount(5)
    .setVideoMaxSelectedCount(2)
    // 默认已是 PICK，可省略；MIME 过滤用 DEFAULT；半屏相册用 SHEET
    .setChooseType(MediaPickerTypeEnum.PICK)
    .setAlbumSheetConfig(new AlbumSheetConfig()) // 仅 SHEET / openSheet* 生效
    .setWriteCaptureExifMetadata(true)
    .setImageTargetSizeKb(200)
    .setImageSkipUnderKb(200)
    .setImageMaxLongSide(1920)
    .setVideoPreset(VideoExportPreset.MEDIUM)
    .setImageSelectedListener(() -> imageList.size());
```

### 2. 手动创建

```java
MediaHelper mediaHelper = new MediaBuilder(this)
    .bindLifeCycle(this)
    // 默认 PICK；同页多个 Helper 时请设互不相同的 activityResultKeyPrefix
    .setImageCompressOptions(new ImageCompressOptions(1920, 200, 200, ImageOutputFormat.WEBP, 80))
    .setVideoCompressOptions(new VideoCompressOptions(VideoExportPreset.MEDIUM, null, null, true, 0, 120_000L))
    .setFileProviderAuthority(null)
    .builder();
```

### 2.1 公共目录名

拍照 / 压缩默认写入 `Pictures/{folder}/image`、`Movies/{folder}/video`。`folder` 按下面顺序解析：

1. 控件或 `MediaBuilder.setDefaultImageSubPath` / `setDefaultVideoSubPath`、Form 的 `app:saveSubPath`
2. Application 全局配置：`Config.setFolderName("uacs")` 或 `MediaGlobalConfig.setFolderName("uacs")`
3. 包名最后一段，例如 `cn.com.uacs.dlap.serm` → `serm`

```java
// Application.onCreate
Config.getInstance().setFolderName("uacs");
// 或只接 media 时：
MediaGlobalConfig.setFolderName("uacs");
```


### 3. 选择器类型

| `MediaPickerTypeEnum` | 行为 |
|-----------------------|------|
| `PICK`（默认） | 系统 Photo Picker；按「上限 − 已选」限制本次可选数 |
| `DEFAULT` | OPEN_DOCUMENT 等传统文档选择 |
| `SHEET` | 自研半屏相册（`AlbumSheetDialog`）；可用 `setAlbumSheetConfig` / `openSheetImage|Video|Media` |

`MediaPickerTypeEnum.fromValue(int)` 与 FormUI `app:chooseType` 枚举值对齐。

### 4. 压缩入口

```java
mediaHelper.startCompressImage(uriList);
mediaHelper.startCompressImage(uriList, imageOptions); // 覆盖 Builder
mediaHelper.startCompressVideo(uriList);
mediaHelper.startCompressVideo(uriList, videoOptions);
mediaHelper.startCompressMedia(uriList); // 按 MIME 分流，串行
// 半屏结果可带 mergeDisplay / sendOriginal（勾选原图时 Form 侧跳过压缩）
```

默认：**图片 WebP**、目标约 200KB；**视频 MEDIUM**（长边约 1280、约 2.5Mbps），优先 H.265，失败自动回退 H.264。

### 4.1 UiState 结果订阅

`MediaHelper` 在绑定的 `LifecycleOwner` 对应的 `ViewModelStore` 中持有媒体会话 `MediaViewModel`，并公开只读 `uiState: StateFlow<MediaUiState>`。页面通过 binder 在 `STARTED` 阶段订阅结果；binder 回调完成后会按事件 ID 消费该结果。压缩和水印的进行中、进度、失败及完成状态也由该会话状态维护。

```java
MediaUiStateBinder.bindResults(this, mediaHelper, result -> {
    if (result instanceof MediaResult.Pick) {
        // 选择、拍照或录像完成
    } else if (result instanceof MediaResult.Compress) {
        // 压缩完成
    } else if (result instanceof MediaResult.WaterMark) {
        // 水印完成
    }
});
```

同一宿主需要创建多个独立 `MediaHelper` 时，为每个 builder 配置不同的 `setMediaSessionKey()`；核心表单控件会使用稳定的 Activity Result 前缀生成独立会话 key。

**与页面 uiState 的边界：** 媒体会话状态独立于页面 `ScreenUiState`。优先用 `MediaUiStateBinder.bindResults`（回调后按事件 ID 消费）；仅在确需把结果写入页面字段时，在回调里更新页面 ViewModel，避免对同一结果流再 `collect getUiState()` 导致重复处理。压缩进行中的进度/失败由会话 uiState 维护，一般不必打进 `ScreenChrome.overlay`（除非产品明确要求全屏遮罩）。

### 5. Gateway（业务侧）

业务只调 `:base` 的 `MediaGateway` + `GatewayImageCompressOptions` / `GatewayVideoCompressOptions`。  
app 的 `MediaHelperGateway` 负责映射到 media 内部 Options；`previewImages` 接到 `PreviewPhotoDialog`。  
注入须带限定符：`@ActivityMediaGateway`（Activity）/ `@FragmentMediaGateway`（Fragment，跟 Fragment Lifecycle + `@FragmentMediaHelper`）。

```kotlin
@Inject @ActivityMediaGateway lateinit var mediaGateway: MediaGateway
// Fragment: @FragmentMediaGateway

mediaGateway.pickImages(9) { uris -> /* … */ }
mediaGateway.pickVideos(2) { uris -> /* … */ }
mediaGateway.compressImages(uris) { out -> /* 上传 */ }
mediaGateway.compressImages(uris, GatewayImageCompressOptions.JpegUpload) { out -> }
mediaGateway.compressVideos(uris, GatewayVideoCompressOptions.LowFast) { out -> }
mediaGateway.compressMedia(mixedUris) { out -> /* 按 MIME 分流 */ }
mediaGateway.previewImages(uris, startIndex = 0)
```

---

## MediaBuilder 压缩相关配置（4.0）

| 方法 | 说明 |
|------|------|
| `setImageCompressOptions` | 完整图片 Options |
| `setImageTargetSizeKb` | 目标体积 kb（默认 200） |
| `setImageSkipUnderKb` | 小于该 kb 跳过（默认 200） |
| `setImageMaxLongSide` | 长边上限 px（默认 1920；0=不限） |
| `setVideoCompressOptions` | 完整视频 Options |
| `setVideoPreset` | `LOW` / `MEDIUM` / `HIGH` |
| `setVideoSkipCompressUnderKb` | 视频跳过阈值；0=不跳过 |
| `setVideoCompressTimeoutMs` | 超时毫秒；0=不超时（Builder 默认 120s） |
| `setAlbumSheetConfig` | 半屏列数 / 原图 / 合并展示 / 发送按钮等（**4.2.0**） |

**已删除（破坏性）：** `setImageQualityCompress`、`setImageCompressMaxSize`、`setVideoQuality` / `VideoQualityEnum`、自研 `ImgCompressor` / `VideoController` / mp4parser。

体积策略：图片超标时 **二分 quality**，必要时再降长边；视频码率为 preset 表定量级，**禁止**再使用 `w×h×系数`。

---

## 版本变更


### 5.0.1 — 2026-12-28
- 新增全局配置类`MediaGlobalConfig`，单个控件实例可单独配置优先级高于此全局配置
- 选图模式`MediaPickerTypeEnum`原`DEFAULT`修改为`DOCUMENT`，但对应的值并不会变，如果你不指定此模式的话无需适配
- `AlbumSheetConfig` 增加 `originalChecked`（默认勾选，`null` 表示未指定）与 `originalEditable`（显示时能否改）；`MediaGlobalConfig` / `MediaBuilder.setSheetCompressEnabled` 可控制半屏未勾选原图时是否压缩 

### 5.0.0 — 2026-12-24

- 媒体结果和压缩/水印操作状态统一由宿主 `ViewModelStore` 中的 `MediaViewModel` 管理
- 移除旧的结果 LiveData/Flow 发布订阅入口，改用 `MediaHelper.uiState` 与 `MediaUiStateBinder`
- 属于破坏性升级，迁移方式见下方 [5.0.0 迁移说明](#500-迁移说明)

## 5.0.0 迁移说明

`5.0.0` 将媒体结果订阅和操作状态迁入 UiState 驱动，属于破坏性升级。旧版 `MediaResultPublisher`、结果 LiveData/Flow 观察入口不再保留兼容层。

### 更新依赖

```gradle
implementation 'io.coderf.arklab.media:media:5.0.0'
```

工程内依赖使用 `implementation project(':core-media')`。

### 迁移结果订阅

旧版通过 `getMediaResultLiveData()` / `getMediaResultFlow()` 观察媒体结果。改为使用 `MediaUiStateBinder`，它会在宿主处于 `STARTED` 时分发结果，并在回调正常完成后按事件编号消费结果：

```java
MediaUiStateBinder.bindResults(this, mediaHelper, result -> {
    if (result instanceof MediaResult.Pick) {
        // 选择、拍照或录像结果
    } else if (result instanceof MediaResult.Compress) {
        // 压缩结果
    } else if (result instanceof MediaResult.WaterMark) {
        // 水印结果
    }
});
```

Kotlin 页面也可以收集 `mediaHelper.uiState`，处理 `pendingResults` 后调用 `mediaHelper.consumeResult(event.id)`。结果事件是一次性事件，消费后会从状态中移除。

### 读取操作状态

`MediaHelper.uiState.operation` 描述压缩或水印操作的进行中、进度、失败和完成状态。模块状态只描述媒体功能；页面需要时再将它汇总进自己的页面 UiState。

```kotlin
mediaHelper.uiState.collect { mediaState ->
    val operation = mediaState.operation
    // 将媒体操作状态映射到页面自己的 UiState
}
```

单张图片编码没有可靠的实时百分比，`Running.progress` 可能为 `null`；多图批次按已完成图片数报告进度，视频压缩报告批次进度。

### 多个媒体会话

同一个 Activity/Fragment 中创建多个相互独立的 `MediaHelper` 时，为每个 Builder 指定不同的 `setMediaSessionKey()`。设置了不同 Activity Result 前缀的表单媒体控件会自动使用对应的独立会话键。

```kotlin
val helper = MediaBuilder(context)
    .bindLifeCycle(owner)
    .setMediaSessionKey("profile.avatar")
    .builder()
```

### 需要调整的旧调用

| 旧接口 | 新接口 |
|---|---|
| `getMediaResultLiveData()` / `getMediaResultFlow()` | `MediaUiStateBinder.bindResults(...)` 或收集 `MediaHelper.uiState` |
| `MediaResultPublisher` | 删除；结果由内置 `MediaViewModel` 发布到 `pendingResults` |
| 多个 Helper 使用隐式共享结果状态 | 为每个独立会话设置不同 `mediaSessionKey` |

选取、压缩、水印、相册、相机、文件选择和结果内容仍由 `MediaHelper` / `MediaBuilder` 提供；调用这些功能的配置方式无需因本次状态改造而重写。

### 4.3.0 — 2026-12-21

- 删除 `MediaWebViewActivity` / `MediaWebChromeClient`
- 显式依赖 `core-gallery`；半屏相册预览改为 `PreviewItem`

### 4.2.2 — 2026-12-15

- 新增`JsBridge`增强版封装
- 去除一些历史兼容过度的过时代码
- 优化极端视频格式压缩错误的情况的提示问题（暂未处理这些极端格式的问题）

### 4.2.1 — 2026-12-10

小修。无 API 迁移项。

### 4.2.0 — 2026-12-09

- 自研半屏相册：`MediaPickerTypeEnum.SHEET`、`AlbumSheetDialog` / `AlbumSheetConfig`、`openSheet*`
- `setAlbumSheetConfig`；压缩结果可携带 `mergeDisplay` / `sendOriginal`
- PICK 按剩余可选槽位启动单选 / 多选；拍照与录像权限拆分（拍照不再要 `RECORD_AUDIO`）
- `fromValue` 供 Form `app:chooseType` 映射；依赖 `core-base` + ViewBinding（半屏 Adapter）

### 4.1.1 — 2026-12-07

- `MediaBuilder` 默认选择器与 Hilt / Form 对齐为 `PICK`
- 取消拍照/录像清理预创建 MediaStore / 临时文件
- Form 媒体控件 `bindLifecycle` 自动设置 Activity Result key 前缀
- Gateway：`previewImages` 接通 `PreviewPhotoDialog`；新增 `pickVideos` / `compressMedia`（`:base` + app 适配）
- 文档 / ProGuard / 死常量清理

### 4.1.0 — 2026-12-01

- 全面Kotlin化，并收拢`MediaLifecycleObserver`等类行为

### 4.0.0 — 2026-11-26

**破坏性变更：压缩管线重写**

- 视频：Media3 Transformer 1.11.1；优先 HEVC，失败回退 H.264；`VideoExportPreset` 替代 `VideoQualityEnum`
- 图片：ImageDecoder（API 28+）/ BitmapFactory 兜底；默认 WebP；二分 quality
- 调度：`CompressScheduler` 串行；删除旧 `*CompressHandler` 与 mp4parser / isoparser
- Gateway：`compressImages/Videos` 支持 base 侧精简 Options（方案 A）
- Maven 版本 **4.0.0**

### 3.7.0 — 2026-10-28

权限与回调加固、Manifest 瘦身、Dialog/M3 对齐与若干体验优化。

---

## 发布

```bash
./gradlew :core-media:publish
```
