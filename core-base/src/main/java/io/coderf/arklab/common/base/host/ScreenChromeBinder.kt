package io.coderf.arklab.common.base.host

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.base.RequestErrorPresenter
import io.coderf.arklab.common.base.toAppError
import io.coderf.arklab.common.base.toLoadingCancelPolicy
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.core.ui.state.UiNotice
import io.coderf.arklab.core.ui.state.UiRoute
import kotlinx.coroutines.launch

/**
 * 将 ViewModel [ScreenUiState] 派发到宿主：先渲染 chrome，再回调页面内容。
 *
 * Loading / Toast / 错误 / 登录跳转由本对象统一处理；notice / route 展示后立即 consume。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
object ScreenChromeBinder {

    /**
     * 订阅 [viewModel] 的 uiState。
     *
     * @param renderChrome 是否由本宿主渲染 Loading / Toast / 错误 / 框架路由
     * @param host 提供 Context、Loading / 错误渲染、Auth、安全判断与自定义路由
     */
    @JvmStatic
    fun bind(
        owner: LifecycleOwner,
        viewModel: BaseViewModel<*>,
        renderChrome: Boolean,
        host: ScreenChromeHost,
    ) {
        owner.lifecycleScope.launch {
            owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (renderChrome) {
                        renderChrome(viewModel, state, host)
                    }
                    host.renderScreen(state)
                }
            }
        }
    }

    /**
     * 只渲染 chrome，不回调页面 [ScreenChromeHost.renderScreen]。
     * 用于 Form 等子控件绑定独立 ViewModel。
     */
    @JvmStatic
    fun bindChromeOnly(
        owner: LifecycleOwner,
        viewModel: BaseViewModel<*>,
        host: ScreenChromeHost,
    ) {
        bind(
            owner,
            viewModel,
            renderChrome = true,
            host = object : ScreenChromeHost by host {
                override fun renderScreen(state: ScreenUiState) {}
            },
        )
    }

    private fun renderChrome(
        viewModel: BaseViewModel<*>,
        state: ScreenUiState,
        host: ScreenChromeHost,
    ) {
        val overlay = state.chrome.overlay
        if (overlay.visible) {
            host.showLoading(
                overlay.message.orEmpty(),
                overlay.enableDynamicEllipsis,
                overlay.cancelPolicy.toLoadingCancelPolicy(),
            )
        } else {
            host.hideLoading()
        }

        val notice = state.chrome.notice
        if (notice != null && host.isUiSafe()) {
            when (notice) {
                is UiNotice.Toast -> host.showToast(notice.message)
                is UiNotice.Error -> {
                    val error = notice.toAppError()
                    if (!notice.showToast) {
                        RequestErrorPresenter.show(
                            error.withMessage(""),
                            host.chromeContext(),
                            host.errorService(),
                            host.authManager(),
                        ) { }
                    } else {
                        host.showError(error)
                    }
                }
            }
            viewModel.consumeNotice(notice.id)
        }

        val route = state.chrome.route
        if (route != null && host.isUiSafe()) {
            dispatchRoute(route, host)
            viewModel.consumeRoute(route.id)
        }
    }

    private fun dispatchRoute(route: UiRoute, host: ScreenChromeHost) {
        when (route) {
            is UiRoute.Login -> host.errorService()?.toLogin(
                host.chromeContext(),
                host.authManager()?.getLoginLauncher(),
            )
            is UiRoute.NoPermission -> host.errorService()?.toNoPermission(
                host.chromeContext(),
                host.authManager()?.getPermissionLauncher(),
            )
            is UiRoute.ActivityClass -> {
                val clazz = Class.forName(route.className)
                val intent = Intent(host.chromeContext(), clazz)
                route.extras?.let(intent::putExtras)
                if (host.chromeContext() !is android.app.Activity) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                host.chromeContext().startActivity(intent)
            }
            is UiRoute.SystemAction -> {
                val intent = Intent(route.action)
                route.dataUri?.let { intent.data = Uri.parse(it) }
                route.extras?.let(intent::putExtras)
                if (host.chromeContext() !is android.app.Activity) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                host.chromeContext().startActivity(intent)
            }
            is UiRoute.NavDestination -> host.navigateNavDestination(route.destId, route.extras)
            is UiRoute.Custom -> host.handleCustomRoute(route)
        }
    }
}
