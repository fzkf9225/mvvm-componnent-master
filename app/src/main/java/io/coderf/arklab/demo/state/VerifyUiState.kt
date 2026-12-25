package io.coderf.arklab.demo.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.demo.bean.PersonEditModel

/**
 * 校验页屏幕状态。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class VerifyUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val editModel: PersonEditModel? = null,
    val saveSucceeded: Boolean? = null,
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): VerifyUiState = copy(chrome = chrome)
}
