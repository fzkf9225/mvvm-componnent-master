package io.coderf.arklab.core.db

import io.coderf.arklab.core.db.dao.BaseRoomDao
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.db.bean.RoomPagingQuery
import io.coderf.arklab.core.request.AppErrorThrowable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 新版 Room 分页仓库基类：用 [execute] 拉一页数据，供 [RoomPagingSource] 使用。
 *
 * 对齐网络侧 [io.coderf.arklab.core.network.NetworkPagingRepository]：
 * 业务通过 [fetchPage] 提供一页列表；[loadPage] 供 PagingSource 消费。
 *
 * 分页本身无 UI；删除 / 详情等非 Paging 请求请经 ViewModel `launchRequest`
 *（`collectSuccess` / `awaitSuccess`）处理。
 *
 * 业务筛选条件通过 [Q] 从 ViewModel 经 PagingSource 快照传入 [fetchPage]，
 * **禁止**在 [fetchPage] 内强转 Fragment/Activity 取参。
 *
 * ## 默认与自定义
 * - 默认 [fetchPage] 走 Dao [BaseRoomDao.findPageListSuspend]（等值/IN + 关键字 LIKE）
 * - 复杂条件 / 联表：override [fetchPage]，在业务 Dao 使用 `@Query` / `@RawQuery`
 *
 * @param T  列表元素 / 实体
 * @param Q  分页查询参数，继承 [RoomPagingQuery]
 * @param DB Dao 类型
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/4 13:15
 * @updated 2026/12/16
 */
abstract class RoomPagingRepository<T : Any, Q : RoomPagingQuery, DB : BaseRoomDao<T>>(
    roomDao: DB
) : RoomDataRepository<T, DB>(roomDao) {

    /**
     * 查询一页数据；默认动态 SQL 分页。自定义查询时 override。
     *
     * 默认路径会过滤 [RoomPagingQuery.queryParams] 中的 null value（等同于不筛选该列）。
     *
     * @param page     页码（Room 默认从 0 起，与 [RoomFlowPagingViewModel.startPage] 一致）
     * @param pageSize 页大小
     * @param query    查询条件快照
     */
    protected open suspend fun fetchPage(page: Int, pageSize: Int, query: Q): List<T> {
        val offset = page * pageSize
        val sortColumn = query.orderBy?.takeIf { it.isNotBlank() } ?: "id"
        // null value = 不筛选该列；避免 `col = NULL` 恒不匹配
        val queryParams: Map<String, Any> = query.queryParams
            .mapNotNull { (k, v) -> v?.let { k to it } }
            .toMap()
        return getRoomDao().findPageListSuspend(
            queryParams,
            query.keywordsKey,
            query.keywords,
            sortColumn,
            pageSize,
            offset
        )
    }

    /**
     * 供 [RoomPagingSource] 调用：成功发射列表；失败转为异常供 Paging 展示。
     */
    open fun loadPage(page: Int, pageSize: Int, query: Q): Flow<List<T>> {
        return execute { fetchPage(page, pageSize, query) }
            .map { result ->
                when (result) {
                    is RequestResult.Success -> result.data ?: emptyList()
                    is RequestResult.Error -> throw AppErrorThrowable(result.error)
                    is RequestResult.Progress -> emptyList()
                }
            }
    }
}
