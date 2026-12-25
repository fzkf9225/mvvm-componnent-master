package io.coderf.arklab.core.network

import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.bean.RetryPolicy
import kotlinx.coroutines.flow.Flow

/**
 * 新版网络 Repository 契约：只暴露 Flow 统一入口。
 *
 * 能力（由 [BaseNetworkRepository] 实现）：
 * - 瞬时网络失败的指数退避重试（[RetryPolicy]；业务错误不重试）
 * - 登录过期 Token 刷新 + Single-Flight（[TokenRefresher]）
 *
 * **不负责 UI**：Loading / Toast / 错误展示由 ViewModel
 * [io.coderf.arklab.common.base.BaseViewModel.launchRequest] +
 * `collectSuccess` / `awaitSuccess` 处理；
 * 本层只返回 [RequestResult]。勿在块内对 Flow 裸 `collect`（否则错误不会进 Host）。
 *
 * 响应体 `code/msg/data` 自动拆包仍由 Retrofit
 * [io.coderf.arklab.core.network.converter.BaseConverterFactory] 完成。
 *
 * @author fz
 * @version 3.1
 * @since 1.0
 * @updated 2026/12/9
 */
interface NetworkRepository {
    /**
     * 发起请求，返回 [RequestResult] Flow；不含 Loading / 错误 UI。
     *
     * @param enableAuthRetry 是否走 [TokenRefresher] 鉴权刷新重试；登录 / 验证码 / refresh 自身传 `false`
     * @param retryPolicy 瞬时网络失败退避；`null` 时按 [allowTransientRetry] 选 [RetryPolicy.Default] / [RetryPolicy.None]
     * @param timeoutMs 协程层单次 attempt 超时（毫秒）；`null` 不额外限制（不改 OkHttp 超时）
     * @param allowTransientRetry 是否允许瞬时网络失败重试。写操作（POST/PUT/PATCH/DELETE）应传 `false`
     * @param block suspend API 调用体
     */
    fun <T> request(
        enableAuthRetry: Boolean = true,
        retryPolicy: RetryPolicy? = null,
        timeoutMs: Long? = null,
        allowTransientRetry: Boolean = true,
        block: suspend () -> T
    ): Flow<RequestResult<T>>
}
