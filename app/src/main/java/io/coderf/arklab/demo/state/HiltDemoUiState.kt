package io.coderf.arklab.demo.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState

/**
 * Hilt 演示页屏幕状态。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class HiltDemoUiState @JvmOverloads constructor(
    override val chrome: ScreenChrome = ScreenChrome(),
    val demoResult: String = "点击按钮查看 Hilt 注入效果",
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): HiltDemoUiState = copy(chrome = chrome)
}
