package io.coderf.arklab.core.request

import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.ui.state.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * [io.coderf.arklab.common.base.BaseViewModel.launchRequest] 块内会话：
 * 继承 [CoroutineScope]，并提供 [collectSuccess] / [collectRequest] / [collectToState] /
 * [awaitSuccess] / [awaitRequest]。
 *
 * 只负责「如何收集 [RequestResult] 且不漏 Host」；Loading 遮罩与 Job 登记仍由 ViewModel 编排。
 *
 * **多步串行必须用 [awaitSuccess] / [awaitRequest]**（失败交 Host 后抛 [AppErrorThrowable]，
 * 后续步骤不执行）。[collectSuccess] 失败不抛，后续语句仍会执行——多步依赖结果时勿用。
 * 只需单步副作用、不要返回值时仍可用 [collectSuccess]。
 *
 * @author fz
 * @version 1.2
 * @since 1.2.0
 * @updated 2026/12/10
 */
class RequestSession(
    scope: CoroutineScope,
    private val options: RequestOptions,
    private val requestUi: RequestUi
) : CoroutineScope by scope {

    /**
     * 只回调成功；Error 默认经 Host 自动处理（登录 / 无权限 / Toast）。
     * 失败**不抛异常**，后续顺序代码仍会执行；依赖上一步数据时请用 [awaitSuccess] 或嵌套写法。
     */
    suspend fun <T> Flow<RequestResult<T>>.collectSuccess(
        deliverErrorToUi: Boolean = options.deliverErrorToUi,
        onSuccess: suspend (T) -> Unit
    ) {
        collectRequest(deliverErrorToUi = deliverErrorToUi, onSuccess = onSuccess)
    }

    /**
     * 成功走 [onSuccess]；Error 先按策略交 Host，再可选 [onError]。
     * 失败**不抛异常**；需要整链短路请用 [awaitRequest] / [awaitSuccess]。
     */
    suspend fun <T> Flow<RequestResult<T>>.collectRequest(
        deliverErrorToUi: Boolean = options.deliverErrorToUi,
        onSuccess: suspend (T) -> Unit = {},
        onError: suspend (AppError) -> Unit = {}
    ) {
        collect { result ->
            when (result) {
                is RequestResult.Success -> onSuccess(result.data)
                is RequestResult.Error -> {
                    if (deliverErrorToUi && result.error !is AppError.Cancelled) {
                        requestUi.showError(
                            RequestErrorMapper.applyToastPolicy(result.error, options)
                        )
                    }
                    onError(result.error)
                }
            }
        }
    }

    /**
     * 成功返回数据；Error 经 Host 处理后抛出 [AppErrorThrowable]，中断当前 [RequestSession] 后续步骤。
     * Token 刷新 / 重试仍在仓库 `request()` 内，与 [collectSuccess] 相同。
     *
     * ```
     * launchRequest(RequestOptions.cancellable()) {
     *     val data = repository.load().awaitSuccess()
     *     repository.save(data).awaitSuccess()
     * }
     * ```
     */
    suspend fun <T> Flow<RequestResult<T>>.awaitSuccess(
        deliverErrorToUi: Boolean = options.deliverErrorToUi
    ): T = awaitRequest(deliverErrorToUi = deliverErrorToUi)

    /**
     * 同 [awaitSuccess]，失败时先可选 [onError]，再抛 [AppErrorThrowable] 短路后续步骤。
     */
    suspend fun <T> Flow<RequestResult<T>>.awaitRequest(
        deliverErrorToUi: Boolean = options.deliverErrorToUi,
        onError: suspend (AppError) -> Unit = {}
    ): T {
        var succeeded = false
        var data: T? = null
        collectRequest(
            deliverErrorToUi = deliverErrorToUi,
            onSuccess = {
                data = it
                succeeded = true
            },
            onError = { error ->
                onError(error)
                throw AppErrorThrowable(error)
            }
        )
        check(succeeded) { "Request Flow completed without Success or Error" }
        @Suppress("UNCHECKED_CAST")
        return data as T
    }

    /**
     * 写入 [state]；Loading 文案用当前 [options]，遮罩仍由外层 launchRequest 控制。
     */
    suspend fun <T> Flow<RequestResult<T>>.collectToState(
        state: MutableStateFlow<UiState<T>>,
        deliverErrorToUi: Boolean = options.deliverErrorToUi
    ) {
        state.value = UiState.Loading(options.loadingMessage)
        collectRequest(
            deliverErrorToUi = deliverErrorToUi,
            onSuccess = { state.value = UiState.Success(it) },
            onError = { error ->
                state.value = UiState.Error(
                    message = error.message,
                    throwable = error.cause,
                    retryable = error !is AppError.Cancelled
                )
            }
        )
    }
}
