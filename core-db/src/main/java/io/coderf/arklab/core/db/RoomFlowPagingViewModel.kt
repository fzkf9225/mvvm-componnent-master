package io.coderf.arklab.core.db

import android.app.Application
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.cachedIn
import io.coderf.arklab.common.viewmodel.BasePagingViewModel
import io.coderf.arklab.core.bean.RoomPagingQuery
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

/**
 * 新版 Room Flow 分页 ViewModel，对接 [RoomPagingRepository]。
 *
 * 分页数据经 [dataFlow] 下发；页面用 `repeatOnLifecycle` + `collect` 消费。
 *
 * 对齐网络侧 [io.coderf.arklab.core.network.NetworkFlowPagingViewModel]：
 * 业务筛选放在 [pagingQuery]，经 [RoomPagingSource] 快照传给
 * [RoomPagingRepository.fetchPage]，**不要**在 Repository 里强转页面取参。
 *
 * **分页 vs launchRequest**：列表翻页在 [PagingSource.load] 中执行，**禁止**为每一页
 * 调用 [launchRequest]。页内单次写操作（删除 / 插入）仍用 [launchRequest]。
 *
 * 仓库由构造参数注入；首次 [refreshData] 在 init 中延迟启动（等子类构造完成）。
 * 更新 [pagingQuery] 默认**不会**自动请求；需要重新拉数时显式调用 [refreshData]，
 * 或 [updatePagingQuery] 时传入 `refresh = true`。
 *
 * @param T  列表元素 / 实体类型（Paging3 要求非空）
 * @param Q  查询参数类型，须为 [RoomPagingQuery] 或其子类
 * @param application      Android Application，交给 [BasePagingViewModel]
 * @param pagingRepository Room 分页仓库；[createPagingSource] 默认据此创建 [RoomPagingSource]
 *                         （Dao 类型以 `*` 擦除，业务扩展方法可对具体实现强转或单独注入）
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/12/4 12:10
 * @updated 2026/12/4 补充字段 / 参数注释
 */
abstract class RoomFlowPagingViewModel<
        T : Any,
        Q : RoomPagingQuery
        >(
    application: Application,
    protected val pagingRepository: RoomPagingRepository<T, Q, *>
) : BasePagingViewModel(application) {

    companion object {
        /**
         * 默认起始页码。Room 使用 `offset = page × pageSize`，从 **0** 起；
         * 与网络栈 [io.coderf.arklab.core.network.NetworkFlowPagingViewModel] 默认 1 不同。
         */
        const val DEFAULT_START_PAGE = 0

        /** 默认每页条数，同时用作 [PagingConfig.initialLoadSize]。 */
        const val DEFAULT_PAGE_SIZE = 20

        /** 默认预取距离：距列表末尾还剩多少项时触发下一页加载。 */
        const val DEFAULT_PREFETCH_DISTANCE = 3
    }

    /**
     * 分页数据可写源；仅本类 [refreshData] 写入，对外只暴露只读 [dataFlow]。
     */
    protected val _pagingDataFlow = MutableStateFlow<PagingData<T>>(PagingData.empty())

    /**
     * 对外分页数据流。Fragment / Activity 在 `STARTED` 生命周期内 collect，
     * 再 `adapter.submitData(lifecycle, pagingData)`。
     */
    val dataFlow: StateFlow<PagingData<T>> = _pagingDataFlow.asStateFlow()

    /**
     * Paging3 配置。子类可在属性初始化器或构造后改写；须在首次 [refreshData] 前确定。
     *
     * 默认：`pageSize` / `initialLoadSize` = [DEFAULT_PAGE_SIZE]，
     * `prefetchDistance` = [DEFAULT_PREFETCH_DISTANCE]，`enablePlaceholders = false`。
     */
    open var pagingConfig: PagingConfig = PagingConfig(
        pageSize = DEFAULT_PAGE_SIZE,
        prefetchDistance = DEFAULT_PREFETCH_DISTANCE,
        enablePlaceholders = false,
        initialLoadSize = DEFAULT_PAGE_SIZE
    )

    /**
     * 分页起始页码，传给 [RoomPagingSource]。
     * 默认 [DEFAULT_START_PAGE]（0）；一般无需改，除非自定义页码语义。
     */
    open var startPage: Int = DEFAULT_START_PAGE

    /**
     * 当前分页查询参数。子类通过 [createPagingQuery] 提供初值。
     *
     * 仅赋值不会触发重新查询；改完后请调用 [refreshData]，或使用 [updatePagingQuery]。
     */
    var pagingQuery: Q
        get() = _pagingQuery ?: createPagingQuery().also { _pagingQuery = it }
        set(value) {
            _pagingQuery = value
        }

    /** [pagingQuery] 缓存；首次 get 时由 [createPagingQuery] 填充。 */
    private var _pagingQuery: Q? = null

    /**
     * 当前 [dataFlow] 的 collect Job。
     * [refreshData] 会先 cancel 再启动新 Job，避免多次 Pager 并行写流。
     */
    private var pagingCollectJob: Job? = null

    init {
        // 须 yield：Dispatchers.Main.immediate 下 launch 体可能仍在父类构造内同步执行，
        // 此时子类 override 的 pagingConfig / startPage 等属性初始化器尚未跑完。
        viewModelScope.launch {
            yield()
            refreshData()
        }
    }

    /**
     * 提供初始查询参数。首次读取 [pagingQuery] 时调用一次。
     *
     * @return 非空 [RoomPagingQuery]（orderBy / keywords / queryParams 等）
     */
    protected abstract fun createPagingQuery(): Q

    /**
     * 更新查询参数。
     *
     * @param query   新条件，会写入 [pagingQuery]
     * @param refresh 是否立即 [refreshData] 重建 Paging；默认 false，由调用方自行刷新
     */
    fun updatePagingQuery(query: Q, refresh: Boolean = false) {
        pagingQuery = query
        if (refresh) {
            refreshData()
        }
    }

    /**
     * 取消旧的分页 collect，重建 [Pager] 并开始向 [dataFlow] 发射。
     * 下拉刷新 / 筛选变更 / 本地写库后由页面或 [updatePagingQuery] 调用。
     */
    override fun refreshData() {
        pagingCollectJob?.cancel()
        pagingCollectJob = viewModelScope.launch {
            createPagingData().collect { pagingData ->
                _pagingDataFlow.value = pagingData
            }
        }
    }

    /**
     * 构建带 [cachedIn] 的分页 Flow；默认用 [pagingConfig] + [createPagingSource]。
     * 一般无需 override；特殊 Pager 配置时再重写。
     */
    protected open fun createPagingData(): Flow<PagingData<T>> {
        return Pager(
            config = pagingConfig,
            pagingSourceFactory = { createPagingSource() }
        ).flow.cachedIn(viewModelScope)
    }

    /**
     * 创建 [RoomPagingSource]；[pagingQuery] 在创建时快照，本轮分页过程内不变。
     * 分页不经 [launchRequest]。
     *
     * @return 本轮分页使用的 [PagingSource]（key 为页码 Int，默认从 [startPage] 起）
     */
    protected open fun createPagingSource(): PagingSource<Int, T> {
        return RoomPagingSource(
            pagingRepository,
            startPage,
            pagingQuery,
            isLoadMoreEnabled
        )
    }
}
