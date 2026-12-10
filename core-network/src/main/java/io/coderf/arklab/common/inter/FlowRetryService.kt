package io.coderf.arklab.common.inter

/**
 * 历史协程重试接口（适配层）。
 *
 * Flow 网络栈（[io.coderf.arklab.core.network.BaseNetworkRepository]）**只认**
 * [io.coderf.arklab.core.network.TokenRefresher]：鉴权刷新走 `shouldRefresh` / `refresh`，
 * 瞬时退避走 [io.coderf.arklab.core.bean.RetryPolicy]。本接口上的
 * [shouldRetry] / [refreshToken] / [getMaxRetryCount] **不会**被 Flow 仓库调用。
 *
 * 新业务请实现 [io.coderf.arklab.core.network.TokenRefresher]，经
 * `ApiRetrofit.Builder.setTokenRefresher` 挂载；Builder 会经
 * [io.coderf.arklab.core.network.TokenRefresher.asFlowRetryService] 写入本类型仅作兼容。
 * Rx 栈继续使用 [RetryService]。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/10
 */
interface FlowRetryService {
    /** @deprecated Flow 栈不调用；请实现 TokenRefresher.shouldRefresh */
    suspend fun shouldRetry(throwable: Throwable): Boolean

    /** @deprecated Flow 栈不调用；请实现 TokenRefresher.refresh */
    suspend fun refreshToken()

    /** @deprecated Flow 栈不调用 */
    fun setMaxRetryCount(maxRetryCount: Int)

    /** @deprecated Flow 栈不调用 */
    fun getMaxRetryCount(): Int
}
