package io.coderf.arklab.common.base

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.coderf.arklab.core.request.RequestUi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 将 [NetworkRequestUiHost] 派发到页面实现的 [RequestUi]。
 *
 * 由 [BaseActivity] / [BaseFragment] 在创建 ViewModel 后自动调用。
 * Loading 收集 [NetworkRequestUiHost.loadingState]，页面回到前台时拿到当前遮罩。
 * 错误收集 [NetworkRequestUiHost.errorEvents]，逐条 [RequestUi.showError]
 *（含 Business，由页面 Presenter 处理登录 / Toast）。
 * 同一 Host 仅一名错误消费者（[NetworkRequestUiHost.tryClaimErrorBinder]）。
 *
 * @author fz
 * @version 2.4
 * @since 1.0
 * @updated 2026/12/10
 */
object NetworkRequestUiBinder {

    /**
     * 订阅 Host 并转发到页面侧 [RequestUi]。
     * 随 [owner] 销毁解除订阅。
     */
    @JvmStatic
    fun bind(
        owner: LifecycleOwner,
        host: NetworkRequestUiHost,
        ui: RequestUi,
    ) {
        owner.lifecycleScope.launch {
            owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                coroutineScope {
                    launch {
                        host.loadingState.collect { state ->
                            if (state.visible) {
                                ui.showLoading(
                                    state.message.orEmpty(),
                                    state.enableDynamicEllipsis,
                                    state.cancelPolicy,
                                )
                            } else {
                                ui.hideLoading()
                            }
                        }
                    }
                    launch {
                        if (!host.tryClaimErrorBinder()) {
                            return@launch
                        }
                        try {
                            host.errorEvents.collect { error ->
                                ui.showError(error)
                            }
                        } finally {
                            host.releaseErrorBinder()
                        }
                    }
                }
            }
        }
    }
}
