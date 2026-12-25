package io.coderf.arklab.user.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.userapi.bean.UserInfo

/**
 * 用户资料页屏幕状态。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class UserUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val userInfo: UserInfo? = null,
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): UserUiState = copy(chrome = chrome)
}
