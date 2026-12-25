package io.coderf.arklab.demo.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState

/**
 * 二维码演示页屏幕状态。
 *
 * 结果文案由 [infoText] 驱动；预览 Bitmap 留在页面，不进 `StateFlow`。
 *
 * @property chrome 框架壳层
 * @property infoText 页内结果 / 提示文案
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/25 15:53
 */
data class ScanQrCodeUiState @JvmOverloads constructor(
    override val chrome: ScreenChrome = ScreenChrome(),
    val infoText: String = DEFAULT_INFO,
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): ScanQrCodeUiState = copy(chrome = chrome)

    companion object {
        /** 进入页面时的默认提示，与布局初始文案一致。 */
        const val DEFAULT_INFO = "长按预览图可识别二维码；单码直接打开，多码点框选择。"
    }
}
