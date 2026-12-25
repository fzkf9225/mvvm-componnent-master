package io.coderf.arklab.demo.state

import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState

/**
 * 上传页屏幕状态。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class UploadUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val resultMessage: String? = null,
    val progress: RequestResult.Progress? = null,
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): UploadUiState = copy(chrome = chrome)
}
