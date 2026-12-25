package io.coderf.arklab.core.network

import io.coderf.arklab.core.network.api.BaseApiService
import io.coderf.arklab.core.bean.PagingQuery
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.bean.RetryPolicy
import io.coderf.arklab.core.request.AppErrorThrowable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 新版分页仓库基类：用 [request] 拉一页数据，供 [NetworkPagingSource] 使用。
 *
 * 分页本身无 UI；详情等非 Paging 请求请经 ViewModel `launchRequest` 配 Loading / Toast。
 *
 * 业务筛选条件通过 [Q] 从 ViewModel 经 PagingSource 快照传入 [fetchPage]，
 * **禁止**在 [fetchPage] 内强转 Fragment/Activity 取参。
 *
 * @param T  列表元素类型
 * @param Q  分页查询参数，继承 [PagingQuery]
 *
 * @author fz
 * @version 3.1
 * @since 1.0
 * @updated 2026/12/3
 */
abstract class NetworkPagingRepository<T : Any, Q : PagingQuery>(
    boundApiService: BaseApiService,
    tokenRefresher: TokenRefresher? = null
) : BaseNetworkRepository(boundApiService, tokenRefresher) {

    /**
     * 请求一页数据；实现内应调用 suspend API；本层只做重试 / 鉴权，不含 UI。
     */
    protected abstract suspend fun fetchPage(page: Int, pageSize: Int, query: Q): List<T>

    /**
     * 供 [NetworkPagingSource] 调用：成功发射列表；失败转为异常供 Paging 展示。
     */
    open fun loadPage(page: Int, pageSize: Int, query: Q): Flow<List<T>> {
        return request { fetchPage(page, pageSize, query) }
            .map { result ->
                when (result) {
                    // Java 实现偶发返回 null 列表；分页空页合法，用 emptyList 兜底。
                    is RequestResult.Success -> result.data ?: emptyList()
                    is RequestResult.Error -> throw AppErrorThrowable(result.error)
                    is RequestResult.Progress -> emptyList() // 分页不发 Progress
                }
            }
    }

    /**
     * 带完整 [RequestResult] 的请求（详情页等非 Paging 场景）；UI 由 ViewModel launchRequest 处理。
     */
    fun <R> requestPage(
        enableAuthRetry: Boolean = true,
        retryPolicy: RetryPolicy? = null,
        timeoutMs: Long? = null,
        allowTransientRetry: Boolean = true,
        block: suspend () -> R
    ): Flow<RequestResult<R>> = request(
        enableAuthRetry = enableAuthRetry,
        retryPolicy = retryPolicy,
        timeoutMs = timeoutMs,
        allowTransientRetry = allowTransientRetry,
        block = block,
    )
}
