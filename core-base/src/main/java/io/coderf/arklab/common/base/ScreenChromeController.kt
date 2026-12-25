package io.coderf.arklab.common.base

import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.core.request.LoadingTicket
import io.coderf.arklab.core.ui.state.OverlayCancelPolicy
import io.coderf.arklab.core.ui.state.OverlayState
import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.UiNotice
import io.coderf.arklab.core.ui.state.UiRoute
import java.util.ArrayDeque
import java.util.concurrent.atomic.AtomicLong

/**
 * 屏幕 chrome 状态机：并发 Loading 票据、notice / route 队列。
 *
 * 只产出 [ScreenChrome] 快照，不碰页面。由 [BaseViewModel] 写入 `uiState`。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
class ScreenChromeController {

    private val nextId = AtomicLong(1L)
    private val sessions = mutableListOf<LoadingSession>()
    private val notices = ArrayDeque<UiNotice>()
    private val routes = ArrayDeque<UiRoute>()

    /** 当前 chrome 快照。 */
    @Synchronized
    fun snapshot(): ScreenChrome = ScreenChrome(
        overlay = renderOverlay(),
        notice = notices.peekFirst(),
        route = routes.peekFirst(),
    )

    /** 占用一次 Loading，返回只属于这次占用的票据。 */
    @Synchronized
    fun openLoading(
        message: String?,
        enableDynamicEllipsis: Boolean,
        cancelPolicy: LoadingCancelPolicy,
    ): LoadingTicket {
        val ticket = LoadingTicket.acquire()
        sessions += LoadingSession(
            ticket,
            message.orEmpty(),
            enableDynamicEllipsis,
            cancelPolicy,
        )
        return ticket
    }

    /** 按票据关闭 Loading。 */
    @Synchronized
    fun closeLoading(ticket: LoadingTicket?) {
        if (ticket == null || !ticket.isActive) {
            return
        }
        sessions.removeAll { it.ticket === ticket }
    }

    /** 刷新最近一次 Loading 文案。 */
    @Synchronized
    fun refreshLoading(message: String) {
        val ticket = sessions.lastOrNull()?.ticket ?: return
        refreshLoading(ticket, message)
    }

    /** 刷新指定票据的 Loading 文案。 */
    @Synchronized
    fun refreshLoading(ticket: LoadingTicket?, message: String) {
        if (ticket == null || !ticket.isActive) {
            refreshLoading(message)
            return
        }
        val index = sessions.indexOfFirst { it.ticket === ticket }
        if (index < 0) {
            return
        }
        val current = sessions[index]
        if (current.message != message) {
            sessions[index] = current.copy(message = message)
        }
    }

    /** 强制清空全部 Loading 会话。 */
    @Synchronized
    fun forceHideLoading() {
        sessions.clear()
    }

    /** 入队 Toast；空文案忽略。 */
    @Synchronized
    fun offerToast(message: String?) {
        if (message.isNullOrEmpty()) {
            return
        }
        notices.addLast(UiNotice.Toast(nextId.getAndIncrement(), message))
    }

    /**
     * 入队错误。登录过期 / 无权限由宿主根据 businessCode 跳转。
     * [AppError.Cancelled] 忽略。
     */
    @Synchronized
    fun offerError(error: AppError, showToast: Boolean = true) {
        if (error === AppError.Cancelled) {
            return
        }
        val kind = when (error) {
            is AppError.Network -> UiNotice.Error.Kind.NETWORK
            is AppError.Business -> UiNotice.Error.Kind.BUSINESS
            is AppError.Timeout -> UiNotice.Error.Kind.TIMEOUT
            else -> UiNotice.Error.Kind.UNKNOWN
        }
        val code = (error as? AppError.Business)?.code
        notices.addLast(
            UiNotice.Error(
                id = nextId.getAndIncrement(),
                message = error.message,
                businessCode = code,
                kind = kind,
                showToast = showToast,
            )
        )
    }

    /** 入队导航。 */
    @Synchronized
    fun offerRoute(factory: (Long) -> UiRoute) {
        routes.addLast(factory(nextId.getAndIncrement()))
    }

    /**
     * 消费当前 notice。id 不匹配则忽略。
     *
     * @return 是否消费成功
     */
    @Synchronized
    fun consumeNotice(id: Long): Boolean {
        val current = notices.peekFirst() ?: return false
        if (current.id != id) {
            return false
        }
        notices.removeFirst()
        return true
    }

    /**
     * 消费当前 route。id 不匹配则忽略。
     *
     * @return 是否消费成功
     */
    @Synchronized
    fun consumeRoute(id: Long): Boolean {
        val current = routes.peekFirst() ?: return false
        if (current.id != id) {
            return false
        }
        routes.removeFirst()
        return true
    }

    private fun renderOverlay(): OverlayState {
        val last = sessions.lastOrNull() ?: return OverlayState.Hidden
        return OverlayState.showing(
            last.message,
            last.enableDynamicEllipsis,
            mergePolicy(),
        )
    }

    private fun mergePolicy(): OverlayCancelPolicy {
        var merged = OverlayCancelPolicy.CancelRequestAndExit
        for (session in sessions) {
            merged = OverlayCancelPolicy.stricter(merged, session.cancelPolicy.toOverlay())
        }
        return merged
    }

    private data class LoadingSession(
        val ticket: LoadingTicket,
        val message: String,
        val enableDynamicEllipsis: Boolean,
        val cancelPolicy: LoadingCancelPolicy,
    )
}

/** 请求层取消策略映射到 chrome 枚举。 */
internal fun LoadingCancelPolicy.toOverlay(): OverlayCancelPolicy = when (this) {
    LoadingCancelPolicy.None -> OverlayCancelPolicy.None
    LoadingCancelPolicy.CancelRequest -> OverlayCancelPolicy.CancelRequest
    LoadingCancelPolicy.CancelRequestAndExit -> OverlayCancelPolicy.CancelRequestAndExit
}

/** chrome 取消策略映射回请求层枚举，供 Loading Dialog 使用。 */
fun OverlayCancelPolicy.toLoadingCancelPolicy(): LoadingCancelPolicy = when (this) {
    OverlayCancelPolicy.None -> LoadingCancelPolicy.None
    OverlayCancelPolicy.CancelRequest -> LoadingCancelPolicy.CancelRequest
    OverlayCancelPolicy.CancelRequestAndExit -> LoadingCancelPolicy.CancelRequestAndExit
}

/** 将 chrome 错误还原为 [AppError]，供 [RequestErrorPresenter] 使用。 */
fun UiNotice.Error.toAppError(): AppError = when (kind) {
    UiNotice.Error.Kind.NETWORK -> AppError.Network(message)
    UiNotice.Error.Kind.TIMEOUT -> AppError.Timeout(message)
    UiNotice.Error.Kind.BUSINESS -> AppError.Business(businessCode.orEmpty(), message)
    UiNotice.Error.Kind.UNKNOWN -> AppError.Unknown(message)
}
