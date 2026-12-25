package io.coderf.arklab.user.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.user.domain.model.PostLoginRoute
import io.coderf.arklab.userapi.bean.UserInfo

/**
 * 登录页屏幕状态。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class LoginUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val userName: String = "",
    val code: String = "",
    val captchaImage: String? = null,
    val loggedInUser: UserInfo? = null,
    val postLoginRoute: PostLoginRoute? = null,
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): LoginUiState = copy(chrome = chrome)
}
