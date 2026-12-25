package io.coderf.arklab.user.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState

/**
 * 设置页屏幕状态。
 *
 * @property chrome 框架壳层
 * @property noticeText 通知权限状态文案
 * @property batteryText 电池优化状态文案
 * @property overlayText 悬浮窗权限状态文案
 * @property cacheSize 当前缓存大小文案
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/25 14:40
 */
data class SettingUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val noticeText: String = "",
    val batteryText: String = "",
    val overlayText: String = "",
    val cacheSize: String = "",
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): SettingUiState = copy(chrome = chrome)
}
