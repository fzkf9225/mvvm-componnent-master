# core-db

> 当前模块只包含协程数据库栈。Rx 轨见 [mvvm-rx-demo](https://github.com/fzkf9225/mvvm-rx-demo)。

本地持久化：Room Database / DAO / Entity，以及协程 Repository。

当前版本：**3.0.0**  
Maven：`io.coderf.arklab.core:db:3.0.0`  
namespace：`io.coderf.arklab.core.db`  
配套 KSP：`io.coderf.arklab.room:room-processor:1.3.0`（见 [room-processor/README.md](../room-processor/README.md)）  
升到本预览版见 [MIGRATION-4.0.0.md](../MIGRATION-4.0.0.md)；接入见 [QuickStart.md](../QuickStart.md)



## 3.0.0 migration

这是一次破坏性的包与源码拆分。当前模块仅包含协程实现。`RoomPagingQuery` 已移至 `bean` 包中。


| Previous package | 3.0.0 package | Notes |
|---|---|---|
| `io.coderf.arklab.common.dao` | `io.coderf.arklab.core.db.dao` | 基础 DAO、附件 DAO、SQL 辅助工具（SQL helper） |
| `io.coderf.arklab.common.annotation` (`RoomObservedEntity`) | `io.coderf.arklab.core.db.annotation` | Room KSP 注解 |
| `io.coderf.arklab.common.converter` | `io.coderf.arklab.core.db.converter` | Room 转换器 |
| `io.coderf.arklab.common.database` | `io.coderf.arklab.core.db.database` | Attachment database |
| `io.coderf.arklab.common.repository` (`AttachmentRepositoryImpl`) | `io.coderf.arklab.core.db.repository` | 协程附件辅助工具 |
| `io.coderf.arklab.core.bean.RoomPagingQuery` | `io.coderf.arklab.core.db.bean.RoomPagingQuery` | 分页查询模型 |

删除：`RoomRepositoryImpl`。协程入口仍是 `RoomDataRepository` / `RoomPagingRepository`。
---

## 2.1.0

`RoomRequestOptions` 收口无效 UI 字段。建议同升 **core-base ≥2.5.0**。详见 [UPGRADE.md §0.0c](../UPGRADE.md#00c-本轮-base-250--network--db-210--form-3101--media--gnss--mqtt--ws)。

| 项 | 说明 |
|----|------|
| 删除 | `deliverErrorToUi` / `showErrorToast` 及 Builder 对应方法；工厂 `noToast()` 已删除（请用 `defaults()` / `silent()`） |
| 错误 UI | 协程请用 ViewModel `launchRequest(RequestOptions…)`；Rx 仍由订阅方处理 |

### 2.1.0 补充（动态查询约定，无 API 破坏）

| 项 | 说明 |
|----|------|
| 约定 | 见下文 [动态查询约定](#动态查询约定)：复杂条件走 Dao `@Query` / override `fetchPage` |
| null | `queryParams` / `buildWhereClause` 中 **null value 跳过该条件**（不再生成 `col = NULL`） |
| SQL 拼装 | `appendKeywordToWhere` 空格规范化；`buildKeywordClause` 子句不再带前导空格 |

```gradle
implementation 'io.coderf.arklab.core:db:3.0.0'
```

---

## 2.0.5

跟随 **core-base 2.4.0**：仓库 KDoc / Demo 约定改为单次用 Flow 重载、多步优先 `awaitSuccess`。API 签名无破坏；实体若继承 `BaseDaoBean`，请同升 base（`ignoredColumns = mCallbacks`）。

```kotlin
// 单次
launchRequest(flow = { repository.insert(person) }) { }

// 多步（依赖结果；Demo：VerifyViewModel.save）
launchRequest(RequestOptions.cancellable()) {
    val row = repository.findInfoById(id).awaitSuccess()
    repository.update(row).awaitSuccess()
}
```

```gradle
implementation 'io.coderf.arklab.core:db:2.0.5' // 历史；当前请钉 2.1.0
```

---

## 2.0.4

Room 分页对齐网络侧 Flow 栈：新增 `RoomPagingRepository` / `RoomFlowPagingViewModel`。

### 破坏性（直接使用旧 `RoomPagingSource` 签名时）

| 项 | 说明 |
|----|------|
| `RoomPagingSource` | 构造改为 `(RoomPagingRepository<T,Q,*>, startPage = 0, query: Q, loadMoreEnabled = true)`；**不再**直绑 `RoomDataRepository` + Dao 内部分页 |
| `getRefreshKey` | 固定回 `startPage`（不再锚点插值） |
| 加载路径 | `load` 经 `repository.loadPage` → `Flow`，失败抛 `AppErrorThrowable` |

### 兼容增补

| 项 | 说明 |
|----|------|
| `RoomPagingRepository` | 对齐 `NetworkPagingRepository`：默认 `fetchPage` → `BaseRoomDao.findPageListSuspend`；`loadPage` 供 Paging 消费 |
| `RoomFlowPagingViewModel` | 对齐 `NetworkFlowPagingViewModel`：`dataFlow` / `pagingQuery` / `updatePagingQuery` / `refreshData`；**起始页默认 0**（网络侧默认 1） |
| 依赖 | 新增 `lifecycle-viewmodel-ktx`、`androidx.paging.runtime.ktx` |

### 迁移示例

```kotlin
class PersonRepository(dao: PersonDao) :
    RoomPagingRepository<Person, RoomPagingQuery, PersonDao>(dao)

class PersonPagingVm(app: Application, repo: PersonRepository) :
    RoomFlowPagingViewModel<Person, RoomPagingQuery>(app, repo) {
    override fun createPagingQuery() = RoomPagingQuery(/* … */)
}

viewLifecycleOwner.lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.dataFlow.collect { adapter.submitData(lifecycle, it) }
    }
}
```

非分页 CRUD 仍用 `RoomDataRepository` + `launchRequest`；**列表翻页勿对每页 `launchRequest`**。旧 `PagingViewModel` 混用路径未删，新 Room 分页请迁上表。语音列表见 **core-speak ≥1.1.2**。

```gradle
implementation 'io.coderf.arklab.core:db:2.0.4'
```

---

## 2.0.0

**破坏性**（须与 **base / network 2.0.0** 同升）。业务迁移见 [MIGRATION-2.0.0.md](../MIGRATION-2.0.0.md)。

| 项 | 说明 |
|----|------|
| 协程栈 | DefaultRoomRepository / RoomDataRepository **无 RequestUi**；UI 走 ViewModel launchRequest |
| Options | RoomRequestOptions 的 showDialog / deliverErrorToUi 对协程栈**无效**（超时 / 空列表仍有效） |
| Rx | RoomRepositoryImpl 保留；Loading 仍可走 RequestUi（需业务自行注入） |
| processor | 本版未强制抬 room-processor；沿用 1.2.0 即可 |

> 注意：1.6.x / 1.7.x README 中「协程栈 deliverErrorToUi」描述已过时，以 2.0.0 为准。

---

## 1.7.0 变更摘要

Loading 可取消（配合 **core-base ≥1.9.0**），与网络 `RequestOptions` 对齐：

| 项 | 说明 |
|----|------|
| `RoomRequestOptions.loadingCancelPolicy` | 默认 `None`；工厂 `cancellable()` / `cancellableExit()` |
| 协程 `DefaultRoomRepository` | `showLoading` 下发 cancelPolicy |
| Rx `RoomRepositorySupport` | 下发 policy + 登记可取消 Disposable/Subscription；hide 引用计数安全 |

**兼容：** 默认仍不可取消；`insert/query(..., showLoading=true)` 等便捷工厂未改策略。须显式 `cancellable()` 或 Builder，且 ViewModel 用 `launchUiRequest`。

---

## 1.6.2 变更摘要

附件模型简化（**破坏性**，需配合 **core-base ≥1.7.1**）：

- 删除按 `mainId` / `fieldName` 反向关联业务的 Dao / Repo API
- 按 `mobileId` / `fileId`（单值、`List`、逗号串）查询 / 删除
- `saveOrUpdate(list)`：upsert，**保留**已有 `mobileId`（不再整组删建）
- `replaceByMobileIds(list, previousIds)`：替换旧 ID 集合并返回最新 csv，便于回写业务字段
- `AttachmentDatabase` version **3**（`MIGRATION_2_3` 去掉 `mainId`/`fieldName` 列）

业务侧持有附件 `mobileId`；服务端 ID 写 `AttachmentBean.fileId`。详见文末「附件」一节。

---

## 1.6.1 变更摘要

- Room Rx Loading 改主线程投递（与 core-network 对齐）

---

## 1.6.0 变更摘要

相对 **1.5.0**（协程栈落地），本版完善 `RoomRequestOptions` 与协程错误 UI，对齐网络侧 `RequestOptions` 习惯：

| 项 | 说明 |
|----|------|
| Toast / 错误交付 | 新增 `deliverErrorToUi`、`showErrorToast`、`errorToastMessage`；工厂 `noToast()` |
| `silent()` | 对齐网络：无 Loading，**且**协程栈不把错误交给 `RequestUi`（仍可 collect `RequestResult.Error`） |
| 工厂补齐 | `defaults()`、`noTimeout()`（`timeoutSeconds=0`） |
| Bug 修复 | `query(showLoading=false)` 不再误用 `silent()`，**仍保留** `throwOnEmptyList=true` |
| 协程接线 | `DefaultRoomRepository` 按 Options 控制 `showError` / Toast 文案 |
| 日志 | `RoomLog` 打印 `Deliver Error To Ui` / `Show Error Toast` |

**兼容说明：**

- Loading / `timeoutSeconds` / `throwOnEmptyList` 语义不变；超时单位仍为**秒**。
- Rx 栈（`RoomRepositorySupport`）**仍不读** Toast / `deliverErrorToUi`，错误由订阅方处理。
- `RoomDataRepository` 等默认 `silent()` 的调用：升级后协程侧失败**不再自动 Toast**；需要提示时请用 `withLoading(...)` / `defaults()`，或显式 `setDeliverErrorToUi(true)`。
- 无需升级 room-processor（本版未改 Bridge 生成）。

### 1.5.0 回顾（协程栈落地）

| 项 | 说明 |
|----|------|
| 协程栈 | `DefaultRoomRepository` / `BaseRoomRepository` / `RoomDataRepository` |
| Dao | `BaseRoomDao` 增加 Room 原生 `*Suspend` |
| 分页 | 协程 `RoomPagingSource`；Rx 保留 `RxRoomPagingSource` |
| 清理 | 删除过渡 blocking 桥接与过时 DELETE API |

---

## 职责

- Room 基础设施与通用 Attachment 等表能力
- Repository：协程栈（`core.db`）
- Debug 日志：`RoomLog`

---

## 动态查询约定

通用动态 SQL（`RoomPagingQuery` + `RoomSqlHelper` + `BaseRoomDao.findPageList*`）**只覆盖**本地列表最常见场景，不要把它当成任意 SQL 构建器。

| 能力 | 说明 |
|------|------|
| `queryParams` | 多列 **AND**；标量 → `col = ?`；`Collection`/数组 → `IN (...)`；**空集合 → `0 = 1`（恒假）** |
| `keywords` + `keywordsKey` | 多列 **OR** 的 `LIKE %kw%`，再与 `queryParams` **AND** |
| `orderBy` | 单列名；方向由 API（ASC/DESC）决定 |
| null value | **跳过该条件**（等同未 put）；需要 `IS NULL` 请写 Dao `@Query` |

**超出上表时**（范围比较、嵌套 OR、联表、子查询等）：

1. 在业务 Dao 写固定 `@Query` / `@RawQuery`；或
2. override `RoomPagingRepository.fetchPage`，不要往 `queryParams` 塞无法表达的语义。

```kotlin
// 复杂条件示例：Dao 固定查询 + 分页仓库 override
@Query("""
    SELECT * FROM task
    WHERE status = :status AND createTime >= :from
    ORDER BY createTime DESC LIMIT :limit OFFSET :offset
""")
suspend fun findByStatusAndTime(...): List<Task>

override suspend fun fetchPage(page: Int, pageSize: Int, query: TaskQuery): List<Task> {
    return getRoomDao().findByStatusAndTime(
        status = query.status,
        from = query.from,
        limit = pageSize,
        offset = page * pageSize
    )
}
```
- 配合 `:room-processor`（KSP）生成 RawQuery Bridge（含 suspend `do*`）

---

## 协程栈

| | 协程 |
|--|------|
| 包 | `io.coderf.arklab.core.db` |
| 仓库 | CRUD：`RoomDataRepository`；分页：`RoomPagingRepository` |
| Dao 返回 | Room 原生 `*Suspend` / 同步 `List` |
| 结果形态 | `Flow<RequestResult<T>>` |
| 分页 | `RoomPagingSource` + `RoomFlowPagingViewModel`（数据走 `dataFlow`） |
| ViewModel | CRUD：`launchRequest`；分页：`RoomFlowPagingViewModel` |
| Options 错误 UI | Options 的 UI 字段对 `launchRequest` 生效；分页错误走 Paging |

```kotlin
// CRUD（非分页）
class PersonRepository(dao: PersonDao) :
    RoomDataRepository<Person, PersonDao>(dao)

// 单次
launchRequest(flow = { repository.insert(person) }) { }
// 多步（依赖结果；Demo：VerifyViewModel.save）
launchRequest(RequestOptions.cancellable()) {
    val row = repository.findInfoById(id).awaitSuccess()
    repository.update(row).awaitSuccess()
}

// 分页（2.0.4+ 推荐）
class PersonPagingRepository(dao: PersonDao) :
    RoomPagingRepository<Person, RoomPagingQuery, PersonDao>(dao)

class PersonPagingVm(app: Application, repo: PersonPagingRepository) :
    RoomFlowPagingViewModel<Person, RoomPagingQuery>(app, repo) {
    override fun createPagingQuery() = RoomPagingQuery()
}
```

`BaseRoomDao` 同时提供 Rx 与 `*Suspend` 方法；KSP Bridge（processor **1.2.0+**）已生成 suspend RawQuery 入口。

---

## 1.7.0 / 1.6.0 RoomRequestOptions 用法

```kotlin
// 静默：无 Loading；协程栈也不交错误 UI
execute(RoomRequestOptions.silent()) { dao.findAllSuspend() }

// 可取消 Loading（1.7.0+；须配合 launchUiRequest）
execute(RoomRequestOptions.cancellable()) { dao.findInfoByIdSuspend(id) }

// 有 Loading，不弹 Toast
execute(
    RoomRequestOptions.Builder()
        .setShowDialog(true)
        .setDialogMessage("保存中...")
        .setShowErrorToast(false)
        .setLoadingCancelPolicy(LoadingCancelPolicy.CancelRequest)
        .build()
) { dao.insertSuspend(entity) }

// 或工厂：默认无 Loading（需要 Loading 请用 Builder / withLoading / cancellable）
execute(RoomRequestOptions.defaults()) { dao.countAllSuspend() }

// 大批量：不超时
execute(RoomRequestOptions.noTimeout()) { dao.insertAllSuspend(list) }

// 查询：无 Loading 时仍空列表 → NOT_FOUND（1.6.0 已修复）
repository.findAll(RoomRequestOptions.query(false, true))
```

| 字段 / 工厂 | 含义 |
|-------------|------|
| `showDialog` / `dialogMessage` / `enableDynamicEllipsis` | Loading |
| `loadingCancelPolicy` | 用户取消策略；默认 `None`（1.7.0+） |
| `timeoutSeconds` | ≤0 不超时；默认 15 |
| `throwOnEmptyList` | 空 `List` → `NOT_FOUND` |
| `deliverErrorToUi` | 协程栈是否 `RequestUi.showError` |
| `showErrorToast` / `errorToastMessage` | Toast 开关与覆盖文案 |
| `silent()` / `noTimeout()` / `defaults()` / `withLoading(msg)` | 常用工厂 |
| `cancellable()` / `cancellableExit()` | 可取消 Loading（1.7.0+） |
| `query` / `insert` / `update` / `delete` | 按操作类型的默认文案（仍为不可取消） |

**不要硬塞进 Options：** 事务、Dispatcher、鉴权重试等——本地库无鉴权；事务放在 Dao / `block` 内。

---

## 主键策略（推荐客户端赋值）

本模块 **不提供** `@Insert` 返回 rowId 的通用封装。推荐客户端 UUID（如 `AttachmentBean.mobileId`）插入前赋值。

---

## 附件（Attachment）

附件表只存文件，不反向挂业务。

| 字段 | 含义 |
|------|------|
| `mobileId` | 本地主键；业务表存其 csv / 列表 |
| `fileId` | 服务端附件 ID；上传成功后回写 |

```kotlin
val repo = AttachmentRepositoryImpl(AttachmentDatabase.getInstance(app, dbName).attachmentDao)

// 草稿保存：替换旧附件并回写业务字段
// items 为 null 表示本字段不更新；空列表表示清空旧附件（含本地文件已不存在的记录）
bean.attachIds = repo.replaceByMobileIds(images, bean.attachIds)

// 加载
val list = repo.queryListByMobileIds(bean.attachIds)

// 删除业务时一并清附件
repo.deleteByMobileIds(bean.attachIds)
```

`AttachmentUtil.getIds` / `parseIds` / `getFileIds` 用于 csv 与集合互转。

---

## API 演进：及时清理过时方法

`@Deprecated` 只作短期迁移窗口，落地后删除。本模块已移除：DELETE 返回 `Flowable<List>` / DELETE LiveData、过渡用 `RoomRepositoryCoroutineExt`（blocking 桥接）等。

| 已删除 | 请改用 |
|--------|--------|
| `RoomRepositoryCoroutineExt` | `RoomDataRepository` / Dao `*Suspend` |
| `deleteAll()` / `deleteByParams()` → Flowable | `delete*Count` / `delete*Rows` |
| `delete*LiveData` | 同上 |

---

## 依赖

- `api` → `:core-base`（含共享 `RequestResult`）
- `ksp` → `:room-processor` **1.2.0**（或同源工程 `project(':room-processor')`）

```gradle
implementation 'io.coderf.arklab.core:db:3.0.0'
ksp 'io.coderf.arklab.room:room-processor:1.2.0'
// 或本仓库
implementation project(':core-db')
ksp project(':room-processor')
```

---

## Debug 日志

`Config.getInstance().enableDebug(true)`；构建 DB 时 `RoomLog.attachTo(builder)`。Tag：`RoomDb`。

---

## 发布

```bash
./gradlew :core-db:publish
# 若 Bridge 有变更，请同时发布配套 processor
./gradlew :room-processor:publish
```
