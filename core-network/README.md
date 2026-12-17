# core-network

网络层：Retrofit / OkHttp、Repository 基类、**文件上传（BaseApiService → Uploader）**、`RequestProcessor`，以及 `RequestOptions` / `RequestResult` / `RequestUi`。

当前版本：**2.4.0**  
Maven：`io.coderf.arklab.core:network:2.4.0`  
namespace：`io.coderf.arklab.core.network`  
建议同升 **core-base ≥ 2.7.0**（`RequestResult.Progress`）。

---
## 2.4.0

### RequestProcessor

`ApiRetrofit.Builder.addRequestProcessor`：内置头之后、`addInterceptor` 之前。开箱：`TraceIdRequestProcessor`、`CommonParamsRequestProcessor`、`SignRequestProcessor`、`ProgressRequestProcessor`。验签 Demo 用 `MockSignCalculator` + `SignRequestProcessor`（已删除 `MockRequestSignInterceptor`）。

### 上传收编进 ApiRetrofit 协程栈

| 项 | 说明 |
|----|------|
| 入口 | 只注入 `FileApiService`；`multipartUploader()` / `ossUploader()`（ApiServiceWrapper） |
| 解析 | 复用本实例 `Converter`（`setJumpAutoParse` / `setConverterFactory`），无独立 UploadResponseParser |
| 进度 | `RequestResult.Progress`；ViewModel `collectRequest(onProgress=…)`；Repository 用 `uploadRequest` |
| OSS | AWS SDK；`setOssOptions`；**不**走 OkHttp 鉴权 / Processor |
| 下载 | 仍在 **core-base** `DownloadClient` |
| 破坏 | **删除** `UploadClient` / `UploadEvent` / `UploadResponseParser`；form 改 `MediaUploadConfig.setFileApiService` |

```kotlin
@Provides fun provideFileApiService(...): FileApiService =
    ApiRetrofit.Builder(app)
        .setBaseUrl(fileBaseUrl)
        .setJumpAutoParse(true)
        .addRequestProcessor(TraceIdRequestProcessor())
        .addRequestProcessor(ProgressRequestProcessor())
        .addRequestProcessor(SignRequestProcessor(MockSignCalculator(appId)))
        .builder()
        .getApiService(FileApiService::class.java)

class FileRepo @Inject constructor(private val api: FileApiService) :
    BaseNetworkRepository(api) {
    fun upload(config: UploadConfig) = uploadRequest(allowTransientRetry = false) { onProgress ->
        api.multipartUploader().upload<MinioVo>(config, onProgress)
    }
}

// ViewModel
launchRequest(RequestOptions.cancellable().copy(loadingMessage = "正在上传")) {
    repo.upload(config).collectRequest(
        onProgress = { p -> networkRequestUiHost.refreshLoading("正在上传 ${p.percent}%") }
    ) { vo -> /* success */ }
}
```

```gradle
implementation 'io.coderf.arklab.core:network:2.4.0'
```

---
## 2.3.0

上传曾以独立 `UploadClient` 入口迁入本模块（已被 **2.4.0** 收编为 `BaseApiService` Uploader）。下载仍在 core-base。

---
## 2.2.0

- 新增`RequestHeaderProvider`请求头提供者为每个请求实例提供单独配置可变请求头的能力，原`serHeader`为不可变请求头配置，请勿混用
- 去除`TokenRefresher` `Token`刷新`SPI`的一些历史兼容过度方法，不在提供兼容，历史版本需要适配

## 2.1.0

写操作瞬时重试开关。建议同升 **core-base ≥2.5.0**。详见 [UPGRADE.md §0.0c](../UPGRADE.md#00c-本轮-base-250--network--db-210--form-3101--media--gnss--mqtt--ws)。

### 兼容增补

| 项 | 说明 |
|----|------|
| `request` / `requestPage` | 新增 `allowTransientRetry: Boolean = true`；`retryPolicy != null` 时以显式策略为准 |
| 写操作 | POST / PUT / PATCH / DELETE、提交、上传、设备指令等传 **`allowTransientRetry = false`**，避免重复提交 |
| 读操作 | 默认 `true`（`RetryPolicy.Default`）即可；登录等已写 `retryPolicy = None` 可不动 |

```kotlin
fun save(body: Body) = request(allowTransientRetry = false) { api.save(body) }
```

```gradle
implementation 'io.coderf.arklab.core:network:2.1.0'
```

---

## 2.0.8

`ApiRetrofit` 去掉内置验签；删除未使用的 `DefaultNetworkRepository`；仓库约定对齐 **core-base 2.4.0** 的 `awaitSuccess`。

### 破坏性

| 项 | 说明 |
|----|------|
| `ApiRetrofit.Builder` | **删除** `setUseDefaultSign` / `setAppId` / `setAppSecret` 及内置 MD5 `encodeSign` |
| 默认头 | 不再因 `appId` / `useDefaultSign` 自动写 `o-appId` / `o-timestamp` / `o-sign` |
| `DefaultNetworkRepository` | **删除**（请直接继承 `BaseNetworkRepository`） |

### 迁移：业务验签（2.4.0 起推荐 Processor）

```java
new ApiRetrofit.Builder(context)
    .setBaseUrl(url)
    .addRequestProcessor(new SignRequestProcessor(new YourSignCalculator(...)))
    .builder()
    .getApiService(ApiService.class);
```

`addInterceptor` 仍保留为 OkHttp 逃生口。Demo：`MockSignCalculator` + `SignRequestProcessor`。

### 兼容增补

| 项 | 说明 |
|----|------|
| KDoc / 示例 | 单次 `launchRequest(flow=)`；多步 `awaitSuccess` |
| `bodyToString` | 仅调试日志用；one-shot / duplex 返回空串 |

```gradle
implementation 'io.coderf.arklab.core:network:2.0.8' // 历史；当前请钉 2.1.0
```

---

## 2.0.7

Flow 分页统一走 `dataFlow`；与 Room 侧 `RoomFlowPagingViewModel`（**core-db ≥2.0.4**）对齐。

### 破坏性

| 项 | 说明 |
|----|------|
| `NetworkFlowPagingViewModel.items` | **删除** `LiveData<PagingData<T>>`；仅保留 `dataFlow: StateFlow`。原先 `observe(items)` 须改 `repeatOnLifecycle` + `collect(dataFlow)` |

### 兼容增补

| 项 | 说明 |
|----|------|
| `NetworkFlowPagingViewModel` | 注释与字段约定对齐 Room Flow 分页；`createPagingSource` 使用属性 `isLoadMoreEnabled` |
| `PagingViewModel` | KDoc：新 Room 分页请用 `RoomFlowPagingViewModel` + `RoomPagingRepository`，勿再扩展本类 `Any` 仓库混用 |

### 迁移示例

```kotlin
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.dataFlow.collect { pagingData ->
            adapter.submitData(lifecycle, pagingData)
        }
    }
}
```

```gradle
implementation 'io.coderf.arklab.core:network:2.0.7'
```

---

## 2.0.0

**破坏性**（须与 **base / db 2.0.0** 同升）。业务迁移见 [MIGRATION-2.0.0.md](../MIGRATION-2.0.0.md)。

| 项 | 说明 |
|----|------|
| 仓库 | BaseNetworkRepository **无 UI**；
equest(options) 忽略 showLoading / deliverErrorToUi |
| 分页 | NetworkPagingSource.onAppError **非空**；默认 NetworkFlowPagingViewModel.defaultPagingAppErrorHandler → Host |
| 分页约定 | 列表翻页**不**走 launchRequest；override createPagingSource 必须接 Host |
| Rx | RepositoryImpl 保留 @Deprecated；勿再依赖 ensureRepository 注 RequestUi |

旧版网络栈细项仍见 [MIGRATION.md](./MIGRATION.md)（其中 1.x 写法请按 2.0 改为 ViewModel 侧 UI）。

---

## 1.8.0 变更摘要

Loading 可取消（配合 **core-base ≥1.9.0**）：

| 项 | 说明 |
|----|------|
| `RequestOptions.loadingCancelPolicy` | 默认 `None`；工厂 `cancellable()` / `cancellableExit()` |
| 协程 `BaseNetworkRepository` | `showLoading` 下发 cancelPolicy |
| Rx `RepositoryImpl` | 同步下发 policy，并 `trackCancellableIfNeeded` |
| `ErrorConsumer` | 不再重复 `hideLoading`（改由 doFinally / 引用计数） |

**兼容：** 默认仍不可取消；须 Options 显式策略 + ViewModel `launchUiRequest` 才真正取消请求。见 [QuickStart.md](../QuickStart.md)。

---

## 1.7.0 变更摘要

| 项 | 说明 |
|----|------|
| 删除过渡层 | **删除** `FlowRepositoryImpl` / `PagingFlowRepositoryImpl` / `FlowPaging*`；协程请用 `BaseNetworkRepository` / `NetworkPagingRepository` |
| 保留 | Rx `RepositoryImpl` / `PagingRepositoryImpl` |
| 并发 / body | 拦截器 header 快照；签名 body one-shot 安全 |
| 设备头 | 默认不写 `o-appMac` / `o-mediaDrmId`（`setLegacyDeviceHeaders(true)` 兼容旧行为） |
| Rx Loading | 改主线程投递（与 db 对齐） |

迁移见 [MIGRATION.md](./MIGRATION.md)、[UPGRADE.md §0.4](../UPGRADE.md#04-本轮补丁base-160--network-170--db-161--ws-101--ui-374--gps-340)。

---

## 1.6.0 变更摘要

相对 1.5.x / 此前协程栈初版，本版以**实用补齐与行为对齐旧栈**为主，不改变成功路径默认能力：

| 项 | 说明 |
|----|------|
| `RequestOptions` Toast 对等 | 新增 `showErrorToast` / `errorToastMessage`；工厂 `noToast()`，对齐旧 `ApiRequestOptions.isShowToast` / `toastMsg` |
| 通用重试收紧 | `RetryPolicy` **仅对瞬时网络失败**退避；业务 `BaseException` 不再误重试（鉴权刷新仍走 `TokenRefresher` + `enableAuthRetry`） |
| 异常转换对齐 | 新栈 `.catch` 接入 `DefaultExceptionConverter`，保留 HTTP errorBody 业务文案解析 |
| `ApiRetrofit` | 新增 `addNetworkInterceptor`、`setLogBodyMaxBytes`（**2.0.8** 起已移除内置 `useDefaultSign`） |
| 转换工厂 | `data == null` 空壳按 `actualType` 构造；成功有 `data` 时去掉多余 toJson/fromJson |
| 旧 Options | 修复 `ApiRequestOptions.Builder` 多请求串改同一实例的 bug（Rx 栈仍在用） |

**兼容说明：**

- 默认值未改：`showLoading=true`、`deliverErrorToUi=true`、`enableAuthRetry=true`、`RetryPolicy.Default` 数值不变。
- **行为收紧：** 业务码失败不再被通用重试「连打」——这是修隐患，写入类请求更安全。
- Rx 栈继续可用；旧 Flow 过渡层已在 **1.7.0** 删除；完整迁移见 [MIGRATION.md](./MIGRATION.md)。

---

## 职责

- `ApiRetrofit`、拦截器、错误与重试扩展点
- `BaseNetworkRepository` 与统一请求封装
- **上传** `BaseApiService.multipartUploader()`（见 §2.4.0）
- 新写法优先 `request(RequestOptions) { … }`，避免再扩 `sendRequest` 重载

---

## 依赖

- `api` → `:core-base`

**不依赖** `:core-db`（网络与 Room 分层独立；需要本地库时经 `:common` 或直接依赖 `core-db`）。

通常经 `:common` 透出；也可在宿主中显式 `api` 本模块。

---

## 何时依赖

需要 HTTP / Repository 网络栈时：

```gradle
implementation 'io.coderf.arklab.core:network:2.1.0'
// 或
implementation project(':core-network')
```

用法见仓库 [QuickStart.md](../QuickStart.md)、[UPGRADE.md](../UPGRADE.md)。

**从 RxJava3 / 旧 Flow 迁到新版 `request { }`：** 见本模块 [MIGRATION.md](./MIGRATION.md)（含完整对照与示例）。

---

## 1.8.0 / 1.6.0 主要用法

### RequestOptions（协程栈）

```kotlin
// 默认：Loading + 错误交 UI + 鉴权重试 + 瞬时失败退避 + Loading 不可取消
request { api.loadProfile() }

// 可取消 Loading：取消请求后留在本页（须配合 ViewModel.launchUiRequest）
request(RequestOptions.cancellable()) { api.getDetail(id) }

// 可取消并离开当前页
request(RequestOptions.cancellableExit()) { api.bootstrap() }

// 静默：无 Loading、不交错误 UI（仍可 collect RequestResult.Error）
request(RequestOptions.silent()) { api.heartbeat() }

// 有 Loading，不弹 Toast（对齐旧 setShowToast(false)）
request(RequestOptions.noToast()) { api.submit() }

// 登录 / 验证码：关闭鉴权刷新；关键提交通常保持不可取消（None）
request(
    RequestOptions.builder()
        .enableAuthRetry(false)
        .retryPolicy(RetryPolicy.None)
        .build()
) { api.login(body) }

// 自定义 Toast 文案 / 协程层超时（不改写 OkHttp 超时）
request(
    RequestOptions.builder()
        .errorToastMessage("提交失败，请稍后重试")
        .timeoutMs(15_000)
        .loadingCancelPolicy(LoadingCancelPolicy.CancelRequest)
        .build()
) { api.submit() }
```

| 字段 / 工厂 | 含义 |
|-------------|------|
| `deliverErrorToUi` | 是否 `RequestUi.showError` |
| `showErrorToast` / `errorToastMessage` | Toast 开关与覆盖文案（仅 `deliverErrorToUi=true` 时生效） |
| `enableAuthRetry` | 是否走 `TokenRefresher` |
| `retryPolicy` | 瞬时网络失败的指数退避；`null` → `RetryPolicy.Default`；业务错误不走 |
| `timeoutMs` | 协程单次 attempt 超时；**不**改 OkHttp connect/read/write |
| `loadingCancelPolicy` | Loading 用户取消策略；默认 `None` |
| `silent()` / `noToast()` / `noAuthRetry()` | 常用工厂 |
| `cancellable()` / `cancellableExit()` | 可取消 Loading（1.8.0+） |

### ApiRetrofit.Builder 增量

```java
new ApiRetrofit.Builder(context)
    .setBaseUrl(url)
    .setSingleInstance(false)
    .setTokenRefresher(tokenRefresher)   // 按实例挂鉴权，非进程全局
    .addNetworkInterceptor(logging)     // 网络层拦截器（1.6.0+）
    .setLogBodyMaxBytes(512 * 1024)     // debug peek 上限，默认 1MB
    .addInterceptor(signInterceptor)    // 2.0.8+：验签由业务拦截器挂载，无内置默认签
    .builder()
    .getApiService(ApiService.class);
```

### 重试语义（与旧栈对齐）

1. **鉴权：** `enableAuthRetry` + Builder 上的 `TokenRefresher` → 刷新后重试原请求  
2. **通用：** 仅 `IOException` / 超时 / 连接类等瞬时失败按 `RetryPolicy` 退避  
3. **业务 `BaseException`：** 直接失败，不进入通用退避  

---

## 发布

```bash
./gradlew :core-network:publish
```
