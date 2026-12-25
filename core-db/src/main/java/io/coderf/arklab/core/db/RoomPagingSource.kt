package io.coderf.arklab.core.db

import androidx.paging.PagingSource
import androidx.paging.PagingState
import io.coderf.arklab.core.db.bean.RoomPagingQuery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull

/**
 * 基于本地 Room 的 Paging3 分页源（协程），对接 [RoomPagingRepository]。
 *
 * 对齐网络侧 [io.coderf.arklab.core.network.NetworkPagingSource]：
 * 页码 key，数据来自 [RoomPagingRepository.loadPage]（默认 Dao 动态分页）。
 *
 * [query] 为创建本 Source 时的查询参数快照；一次分页过程内条件不变。
 * 变更条件须由 ViewModel [RoomFlowPagingViewModel.refreshData] 重建 Source。
 *
 * **分页不经 [io.coderf.arklab.common.base.BaseViewModel.launchRequest]**。
 *
 * [loadMoreEnabled] 为 false 时，本次成功加载后不再 append。
 *
 * ```
 * Pager(config) { RoomPagingSource(repository, startPage, query) }
 * ```
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/10/28
 * @updated 2026/12/4 改为调用 [RoomPagingRepository.loadPage]
 */
class RoomPagingSource<T : Any, Q : RoomPagingQuery>(
    private val repository: RoomPagingRepository<T, Q, *>,
    private val startPage: Int = 0,
    private val query: Q,
    private val loadMoreEnabled: Boolean = true
) : PagingSource<Int, T>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> {
        val currentPage = params.key ?: startPage
        return try {
            val page = repository.loadPage(currentPage, params.loadSize, query).firstOrNull()
                ?: emptyList()
            val prevKey = if (currentPage == startPage) null else currentPage - 1
            val endReached = !loadMoreEnabled || page.isEmpty() || page.size < params.loadSize
            val nextKey = if (endReached) null else currentPage + 1
            LoadResult.Page(
                data = page,
                prevKey = prevKey,
                nextKey = nextKey
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, T>): Int? = startPage
}
