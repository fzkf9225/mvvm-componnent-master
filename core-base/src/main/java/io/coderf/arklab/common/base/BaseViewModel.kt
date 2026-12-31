package io.coderf.arklab.common.base

import android.annotation.SuppressLint
import androidx.annotation.IdRes
import androidx.lifecycle.viewModelScope
import io.coderf.arklab.common.base.host.BaseHostViewModel
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.request.AppErrorThrowable
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.core.request.LoadingTicket
import io.coderf.arklab.core.request.RequestErrorMapper
import io.coderf.arklab.core.request.RequestSession
import io.coderf.arklab.core.request.UiRequestTracker
import io.coderf.arklab.core.ui.state.ContentState
import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.core.ui.state.UiRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel 基类（MVVM + 单一 uiState）。
 *
 * 页面只 collect [uiState]。Loading / Toast / 错误 / 导航写入 [ScreenChrome]，由宿主渲染。
 *
 * **推荐主路径**：
 * ```
 * launchRequest(options = RequestOptions.cancellable(), flow = { repository.load(id) }) { data ->
 *     updateState { it.copy(...) }
 * }
 * ```
 *
 * **多步编排**必须用 [RequestSession.awaitSuccess] / [RequestSession.awaitRequest]。
 *
 * 列表分页不走 [launchRequest]，见 [io.coderf.arklab.core.network.NetworkFlowPagingViewModel]。
 *
 * @param S 屏幕状态类型
 * @param initialState 初始 uiState
 *
 * @author fz
 * @version 4.0
 * @since 1.0
 * @updated 2026/12/31
 */
open class BaseViewModel<S : ScreenUiState>(
    initialState: S
) : BaseHostViewModel<S>(initialState.withChrome(ScreenChrome()) as S) {

    private val chromeController = ScreenChromeController()

    /**
     * 与遮罩 Loading 绑定的协程 Job 登记表（一般由 [launchRequest] 间接使用）。
     */
    val uiRequestTracker: UiRequestTracker = UiRequestTracker()

    @SuppressLint("EmptySuperCall")
    override fun onCleared() {
        uiRequestTracker.clear()
        super.onCleared()
    }

    /**
     * 按变换更新整页状态，并同步最新 chrome。
     *
     * @param transform 基于当前状态生成新状态
     */
    protected override fun updateState(transform: (S) -> S) {
        val next = transform(uiState.value)
        @Suppress("UNCHECKED_CAST")
        replaceState(next.withChrome(chromeController.snapshot()) as S)
    }

    /**
     * 仅刷新 chrome 到 uiState（Loading / notice / route 变化后调用）。
     */
    protected fun publishChrome() {
        @Suppress("UNCHECKED_CAST")
        replaceState(uiState.value.withChrome(chromeController.snapshot()) as S)
    }

    /**
     * 宿主展示完当前 notice 后调用，弹出队列下一条。
     *
     * @param id 当前 [io.coderf.arklab.core.ui.state.UiNotice.id]
     */
    fun consumeNotice(id: Long) {
        if (chromeController.consumeNotice(id)) {
            publishChrome()
        }
    }

    /**
     * 宿主执行完当前 route 后调用，弹出队列下一条。
     *
     * @param id 当前 [UiRoute.id]
     */
    fun consumeRoute(id: Long) {
        if (chromeController.consumeRoute(id)) {
            publishChrome()
        }
    }

    /**
     * 业务主动 Toast，写入 chrome.notice。
     *
     * @param msg 文案；空则忽略
     */
    fun showToast(msg: String?) {
        chromeController.offerToast(msg)
        publishChrome()
    }

    /**
     * 将错误写入 chrome.notice，由宿主按类型 Toast 或跳转登录 / 无权限。
     *
     * @param error 统一错误
     */
    fun showError(error: AppError) {
        chromeController.offerError(error)
        publishChrome()
    }

    /**
     * 入队导航，由宿主执行后 [consumeRoute]。
     *
     * @param factory 用生成的 id 构造 [UiRoute]
     */
    fun postRoute(factory: (Long) -> UiRoute) {
        chromeController.offerRoute(factory)
        publishChrome()
    }

    /**
     * 打开应用内 Activity。
     *
     * @param target 目标 Activity
     * @param extras 可选参数
     */
    @JvmOverloads
    fun navigateTo(target: Class<*>, extras: android.os.Bundle? = null) {
        postRoute { id -> UiRoute.ActivityClass(id, target.name, extras) }
    }

    /**
     * 按 Navigation destination / action id 跳转。
     *
     * 宿主用当前 NavController 执行；页面不在导航图内时这次路由会被忽略。
     *
     * @param destId 目标 destination 或 action 的资源 id
     * @param extras 可选参数
     */
    @JvmOverloads
    fun navigateTo(@IdRes destId: Int, extras: android.os.Bundle? = null) {
        postRoute { id -> UiRoute.NavDestination(id, destId, extras) }
    }

    /**
     * 打开系统或外部 Action，例如系统设置页。
     *
     * @param action Intent action
     * @param dataUri 可选 data
     * @param extras 可选 Intent 参数
     */
    @JvmOverloads
    fun navigateSystem(
        action: String,
        dataUri: String? = null,
        extras: android.os.Bundle? = null,
    ) {
        postRoute { id -> UiRoute.SystemAction(id, action, dataUri, extras) }
    }

    /**
     * 发出页面自定义路由，由宿主 [io.coderf.arklab.common.base.host.ScreenChromeHost.handleCustomRoute] 处理。
     *
     * @param key 业务约定的路由键
     * @param extras 可选参数
     */
    @JvmOverloads
    fun navigateCustom(key: String, extras: android.os.Bundle? = null) {
        postRoute { id -> UiRoute.Custom(id, key, extras) }
    }

    /**
     * 登记可随 [cancelUiRequests] 取消的 Job。
     * 业务请优先 [launchRequest]（内部已 track）。
     */
    protected fun trackUiRequest(job: Job) {
        uiRequestTracker.track(job)
    }

    /**
     * 取消当前与遮罩 Loading 绑定的全部请求，并强制关闭 Loading。
     * 由页面在 Loading Dialog OnCancel / 返回取消时调用。
     */
    open fun cancelUiRequests() {
        uiRequestTracker.cancelAll()
        chromeController.forceHideLoading()
        publishChrome()
    }

    /**
     * 占用一次 Loading，返回票据。并发请求必须用票据关闭。
     */
    fun openLoading(
        message: String,
        enableDynamicEllipsis: Boolean,
        cancelPolicy: LoadingCancelPolicy,
    ): LoadingTicket {
        val ticket = chromeController.openLoading(
            message,
            enableDynamicEllipsis,
            cancelPolicy,
        )
        publishChrome()
        return ticket
    }

    /** 按票据关闭 Loading。 */
    fun closeLoading(ticket: LoadingTicket) {
        chromeController.closeLoading(ticket)
        publishChrome()
    }

    /** 刷新最近一次 Loading 文案。 */
    fun refreshLoading(message: String) {
        chromeController.refreshLoading(message)
        publishChrome()
    }

    /** 刷新指定票据的 Loading 文案。 */
    fun refreshLoading(ticket: LoadingTicket, message: String) {
        chromeController.refreshLoading(ticket, message)
        publishChrome()
    }

    /**
     * Session 版请求入口：登记 Job，按 [options] 控制 Loading；
     * 块内对 `Flow<RequestResult<T>>` 必须使用 [RequestSession.collectSuccess] /
     * [RequestSession.collectRequest] / [RequestSession.awaitSuccess] / [RequestSession.awaitRequest]。
     */
    protected fun launchRequest(
        options: RequestOptions = RequestOptions.defaults(),
        block: suspend RequestSession.() -> Unit
    ): Job {
        val job = viewModelScope.launch {
            val session = RequestSession(this, options, this@BaseViewModel)
            val loadingTicket = if (options.showLoading) {
                chromeController.openLoading(
                    options.loadingMessage,
                    options.enableDynamicEllipsis,
                    options.loadingCancelPolicy,
                ).also { publishChrome() }
            } else {
                LoadingTicket.NONE
            }
            try {
                session.block()
            } catch (_: AppErrorThrowable) {
                // await* 已写入 chrome；短路后续步骤，不向上冒泡
            } finally {
                if (loadingTicket.isActive) {
                    withContext(NonCancellable) {
                        chromeController.closeLoading(loadingTicket)
                        publishChrome()
                    }
                }
            }
        }
        if (options.showLoading) {
            uiRequestTracker.track(job)
        }
        return job
    }

    /**
     * 推荐主路径：直接收集 [flow]，Error 默认写入 chrome；成功可选写入 [content] 并回调 [onSuccess]。
     */
    protected fun <T> launchRequest(
        options: RequestOptions = RequestOptions.defaults(),
        content: MutableStateFlow<ContentState<T>>? = null,
        flow: () -> Flow<RequestResult<T>>,
        onSuccess: suspend (T) -> Unit = {}
    ): Job = launchRequest(options) {
        content?.value = ContentState.Loading(options.loadingMessage)
        flow().collectRequest(
            deliverErrorToUi = options.deliverErrorToUi,
            onSuccess = { data ->
                content?.value = ContentState.Success(data)
                onSuccess(data)
            },
            onError = { error ->
                if (content != null) {
                    content.value = ContentState.Error(
                        message = error.message,
                        throwable = error.cause,
                        retryable = error !is AppError.Cancelled
                    )
                }
            }
        )
    }

    /** RequestSession 错误入口：按 options 映射 Toast 策略后写入 chrome。 */
    internal fun deliverRequestError(error: AppError, options: RequestOptions) {
        val mapped = RequestErrorMapper.applyToastPolicy(error, options)
        chromeController.offerError(mapped, showToast = options.showErrorToast)
        publishChrome()
    }

}
