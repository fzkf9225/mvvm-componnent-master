package io.coderf.arklab.common.base.host

import io.coderf.arklab.common.helper.AuthManager
import io.coderf.arklab.common.inter.ErrorService
import io.coderf.arklab.core.request.RequestUi
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.core.ui.state.UiRoute

/**
 * 宿主提供 chrome 渲染所需的 UI 能力。
 *
 * 实现 [RequestUi] 仅用于画遮罩与错误；[ScreenChromeBinder] 按 `uiState.chrome` 调用这些方法。
 * 业务页面应通过 collect `uiState` + [renderScreen] 工作，而不是直接把本接口当请求绑定入口。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/23 11:04
 * @updated 2026/12/27
 */
interface ScreenChromeHost : RequestUi {
    /** 当前是否适合弹 Dialog / Toast / 跳转。 */
    fun isUiSafe(): Boolean

    /** Toast。 */
    fun showToast(msg: String?)

    /** 解析后的 Context。 */
    fun chromeContext(): android.content.Context

    /** 错误处理服务，可空。 */
    fun errorService(): ErrorService?

    /** 登录态管理，可空。 */
    fun authManager(): AuthManager?

    /** 渲染页面自身内容；默认空实现。 */
    fun renderScreen(state: ScreenUiState) {}

    /** 处理 [UiRoute.Custom]；默认忽略。 */
    fun handleCustomRoute(route: UiRoute.Custom) {}

    /**
     * 执行 [UiRoute.NavDestination]。
     *
     * @param destId Navigation destination 或 action id
     * @param extras 可选参数
     * @return 已交给 NavController 处理时为 true
     */
    fun navigateNavDestination(destId: Int, extras: android.os.Bundle?): Boolean = false
}
