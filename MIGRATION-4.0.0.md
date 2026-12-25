# 预览版迁移：base 4.0.0 及同轮配套

业务工程从当前已发布栈（例如 `core-base 3.1.0`）升到本预览版时，以本文为入口。接入步骤见 [QuickStart.md](./QuickStart.md)，模块职责见各模块 `README.md`。

本轮把「RequestUi Host + 页面 LiveData / 零散 StateFlow」收成 **一条 `uiState`**。这是 MVVM + 单向数据流升级，不引入 MVI Intent / `dispatch`。

**破坏性**：不保留 `AndroidViewModel` 构造、`networkRequestUiHost`、页面 `observe` 业务 LiveData、ViewModel `startActivity`。能力留下：Loading 遮罩与取消策略、并发票据、Toast、`AppError` 分类、登录过期 / 无权限跳转、`RequestOptions`、`launchRequest` / `awaitSuccess`。

同轮必须一起钉的坐标：

| 模块 | 坐标 |
|------|------|
| common | `io.coderf.arklab.common:common:5.0.0` |
| core-base | `io.coderf.arklab.core:base:4.0.0` |
| core-ui | `io.coderf.arklab.core:ui:1.4.0` |
| core-network | `io.coderf.arklab.core:network:3.0.0` |
| core-db | `io.coderf.arklab.core:db:3.0.0` |
| room-processor | `io.coderf.arklab.room:room-processor:1.3.0` |
| core-video / scan / webview | `1.1.0` |
| core-gallery | `1.0.1` |
| core-form | `io.coderf.arklab.ui:ui:5.0.0` |
| core-media | `io.coderf.arklab.media:media:5.0.0` |
| core-utils | `io.coderf.arklab.core:utils:1.3.2` |

Maven 宿主请显式钉住上表，不要只升 `common`。Rx 源码见 [mvvm-rx-demo](https://github.com/fzkf9225/mvvm-rx-demo)。

## 新契约

| 类型 | 职责 |
|------|------|
| `ScreenChrome` | 所有页面共有：`overlay` / `notice` / `route` |
| `ScreenUiState` | 每个屏幕自己的状态，必须带 `chrome` |
| `ContentState` | 内容区 Loading / Success / Empty / Error，只作为页面状态字段 |
| `EmptyUiState` | 无业务字段的空壳页 |

页面只 collect `uiState`。宿主渲染 chrome 后调用 `consumeNotice` / `consumeRoute`，避免旋转重放。

页面自己的 `ScreenUiState` 放到模块 `state` 包，不要放进 `bean`。`bean` 继续只放 DTO / 实体。框架契约仍在 `io.coderf.arklab.core.ui.state`。

```kotlin
data class LoginUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val userName: String = "",
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome) = copy(chrome = chrome)
}

class LoginViewModel @Inject constructor(...) :
    BaseViewModel<LoginUiState>(LoginUiState()) {

    fun login() {
        launchRequest(RequestOptions.cancellable()) {
            repository.login(...).collectSuccess { user ->
                updateState { it.copy(loggedInUser = user) }
            }
        }
    }
}
```

分页：`chrome` 与筛选 / 选中等业务字段进 `uiState`。纯列表页用默认 `EmptyUiState`；有额外业务时让分页 ViewModel 带上本页 `S`。`PagingData` 继续走 `dataFlow`，不要放进 `StateFlow`。

## 对照

| 旧 | 新 |
|----|----|
| `BaseViewModel(application)` / `AndroidViewModel` | `BaseViewModel<S>(initialState)`，无 Application |
| `networkRequestUiHost` / `NetworkRequestUiBinder` | 宿主 collect `uiState`，按 `chrome` 渲染 |
| `ScreenChromeHost.requestUi()` | 宿主直接实现 `RequestUi`，Binder 调用 `showLoading` / `showError` |
| `RequestUi.openLoading` / `closeLoading` / `onBusinessCode` / `NoOpRequestUi` | 并发票据只留在 ViewModel / `ScreenChromeController`；宿主只负责画遮罩与错误 |
| `liveData.observe { }` | 重写 `render(state)` |
| VM `startActivity` | 写入 `chrome.route`，宿主执行 |
| `UiState<T>` 四态独立驱动 | `ContentState<T>` 作为页面状态字段 |
| FormMedia 手动 bind Host | collect 上传 VM 的 `uiState` |
| `RxView.setOnClickListener` | `ClickView.setOnClickListener`（重载、500ms 默认间隔、过快 Toast、可取消句柄均保留） |
| `RxMenuView.setOnMenuItemClickListener` | `MenuClickView.setOnMenuItemClickListener`（回调仍是 `MaterialToolbar`） |
| `io.reactivex.rxjava3.functions.Consumer` | `androidx.core.util.Consumer`（方法仍是 `accept`，Java lambda 可继续用） |
| Rx `Disposable`（`RxView` / `RxMenuView` 返回值） | `ClickDisposable`（`dispose()` / `isDisposed()`） |
| `IRepository` | 删除。仓库不再实现该接口；空的 `addDisposable` 一并去掉 |
| `RepositoryImpl` / `PagingRepositoryImpl` / `RoomRepositoryImpl` | `BaseNetworkRepository` / `NetworkPagingRepository` / `RoomDataRepository` |
| `io.coderf.arklab.common.api.ApiRetrofit` | `io.coderf.arklab.core.network.api.ApiRetrofit` |
| `io.coderf.arklab.common.repository.AttachmentRepositoryImpl` | `io.coderf.arklab.core.db.repository.AttachmentRepositoryImpl` |
| `io.coderf.arklab.common.database.AttachmentDatabase` | `io.coderf.arklab.core.db.database.AttachmentDatabase` |
| `io.coderf.arklab.core.bean.RoomPagingQuery` | `io.coderf.arklab.core.db.bean.RoomPagingQuery` |
| `MediaHelper.getMediaResultLiveData()` | `MediaUiStateBinder.bindResults(...)` 或收集 `MediaHelper.uiState` |
| Form 上传 LiveData / `RequestUi` 绑定 | `FormMediaUploadViewModel.uiState` |

network / db 完整包名表见 [core-network/README.md](./core-network/README.md#300-migration)、[core-db/README.md](./core-db/README.md#300-migration)。form / media 见各自 README 的 5.0.0 迁移说明。

## ViewModel 构造

- 去掉 `Application` 参数。Hilt `@HiltViewModel` 继续可用。
- 原先 `getApplication()` 的依赖下沉到 Repository / `@ApplicationContext`（data 层）。
- 一次性 Context（上传 Uri、清缓存）由页面传入，ViewModel 不保存。

## 页面

- 空壳页通常只需跟随编译，chrome 由基类自动渲染。
- 有业务字段的页面重写 `render(state)`，只画本页内容。
- `useActivityViewModel()==true` 时，chrome 只由 Activity 渲染，Fragment 只 render 内容。
- Loading 取消仍由宿主回调 `cancelUiRequests()`。
