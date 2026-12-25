package io.coderf.arklab.core.request

import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.ui.state.ContentState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * [io.coderf.arklab.common.base.BaseViewModel.launchRequest] 块内会话：
 * 继承 [CoroutineScope]，并提供 [collectSuccess] / [collectRequest] / [collectToState] /
 * [awaitSuccess] / [awaitRequest]。
 *
 * 只负责「如何收集 [RequestResult] 且不漏 chrome 错误」；Loading 遮罩与 Job 登记仍由 ViewModel 编排。
 *
 * **多步串行必须用 [awaitSuccess] / [awaitRequest]**（失败写入 chrome 后抛 [AppErrorThrowable]，
 * 后续步骤不执行）。[collectSuccess] 失败不抛，后续语句仍会执行。
 *
 * @author fz
 * @version 2.0
 * @since 1.2.0
 * @updated 2026/12/23
 */
class RequestSession(
    scope: CoroutineScope,
    private val options: RequestOptions,
    private val viewModel: BaseViewModel<*>
) : CoroutineScope by scope {

    /**
     * 只回调成功；Error 默认写入 chrome（登录 / 无权限 / Toast）。
     * 失败**不抛异常**，后续顺序代码仍会执行。
     */
    suspend fun <T> Flow<RequestResult<T>>.collectSuccess(
        deliverErrorToUi: Boolean = options.deliverErrorToUi,
        onProgress: suspend (RequestResult.Progress) -> Unit = {},
        onSuccess: suspend (T) -> Unit
    ) {
        collectRequest(
            deliverErrorToUi = deliverErrorToUi,
            onProgress = onProgress,
            onSuccess = onSuccess
        )
    }

    /**
     * 成功走 [onSuccess]；Error 先按策略写入 chrome，再可选 [onError]；
     * [RequestResult.Progress] 走 [onProgress]（默认忽略）。
     * 失败**不抛异常**；需要整链短路请用 [awaitRequest] / [awaitSuccess]。
     */
    suspend fun <T> Flow<RequestResult<T>>.collectRequest(
        deliverErrorToUi: Boolean = options.deliverErrorToUi,
        onProgress: suspend (RequestResult.Progress) -> Unit = {},
        onError: suspend (AppError) -> Unit = {},
        onSuccess: suspend (T) -> Unit = {}
    ) {
        collect { result ->
            when (result) {
                is RequestResult.Success -> onSuccess(result.data)
                is RequestResult.Error -> {
                    if (deliverErrorToUi && result.error !is AppError.Cancelled) {
                        viewModel.deliverRequestError(result.error, options)
                    }
                    onError(result.error)
                }
                is RequestResult.Progress -> onProgress(result)
            }
        }
    }

    /**
     * 成功返回数据；Error 写入 chrome 后抛出 [AppErrorThrowable]，中断当前会话后续步骤。
     */
    suspend fun <T> Flow<RequestResult<T>>.awaitSuccess(
        deliverErrorToUi: Boolean = options.deliverErrorToUi,
        onProgress: suspend (RequestResult.Progress) -> Unit = {}
    ): T = awaitRequest(deliverErrorToUi = deliverErrorToUi, onProgress = onProgress)

    /**
     * 同 [awaitSuccess]，失败时先可选 [onError]，再抛 [AppErrorThrowable] 短路后续步骤。
     */
    suspend fun <T> Flow<RequestResult<T>>.awaitRequest(
        deliverErrorToUi: Boolean = options.deliverErrorToUi,
        onProgress: suspend (RequestResult.Progress) -> Unit = {},
        onError: suspend (AppError) -> Unit = {}
    ): T {
        var succeeded = false
        var data: T? = null
        collectRequest(
            deliverErrorToUi = deliverErrorToUi,
            onProgress = onProgress,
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
     * 写入内容区 [state]；Loading 文案用当前 [options]，遮罩仍由外层 launchRequest 控制。
     */
    suspend fun <T> Flow<RequestResult<T>>.collectToState(
        state: MutableStateFlow<ContentState<T>>,
        deliverErrorToUi: Boolean = options.deliverErrorToUi
    ) {
        state.value = ContentState.Loading(options.loadingMessage)
        collectRequest(
            deliverErrorToUi = deliverErrorToUi,
            onSuccess = { state.value = ContentState.Success(it) },
            onError = { error ->
                state.value = ContentState.Error(
                    message = error.message,
                    throwable = error.cause,
                    retryable = error !is AppError.Cancelled
                )
            }
        )
    }
}
