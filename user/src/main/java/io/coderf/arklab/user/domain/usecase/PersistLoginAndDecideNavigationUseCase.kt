package io.coderf.arklab.user.domain.usecase

import android.text.TextUtils
import io.coderf.arklab.userapi.bean.UserInfo
import io.coderf.arklab.user.api.UserAccountHelper
import io.coderf.arklab.user.domain.model.PostLoginRoute
import javax.inject.Inject

/**
 * 登录成功后的本地持久化与导航决策（原 [LoginViewModel.loginCallback] 中的业务分支）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
class PersistLoginAndDecideNavigationUseCase @Inject constructor() {

    fun execute(
        userInfo: UserInfo?,
        userName: String,
        activityStackSize: Int,
        hasTarget: Boolean
    ): PostLoginRoute {
        // 登录成功必须有用户；禁止「已登录 + 空用户」脏状态。
        val user = requireNotNull(userInfo) { "login userInfo must not be null" }
        require(user.id.isNotBlank()) { "login userInfo.id must not be blank" }
        UserAccountHelper.saveLoginState(user, true)
        UserAccountHelper.setAgreement(true)

        if (TextUtils.isEmpty(userName) ||
            userName != UserAccountHelper.getAccount() ||
            activityStackSize == 1
        ) {
            UserAccountHelper.saveAccount(userName)
            UserAccountHelper.savePassword(user.password)
            return PostLoginRoute.OPEN_MAIN
        }

        UserAccountHelper.saveAccount(userName)
        UserAccountHelper.savePassword(user.password)

        return if (hasTarget) {
            PostLoginRoute.OPEN_TARGET
        } else {
            PostLoginRoute.FINISH_TO_LAST
        }
    }
}
