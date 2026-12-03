package io.coderf.arklab.user.repository

import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.bean.RetryPolicy
import io.coderf.arklab.core.network.BaseNetworkRepository
import io.coderf.arklab.user.api.UserAccountHelper
import io.coderf.arklab.user.api.UserApiService
import io.coderf.arklab.user.bean.GraphicVerificationCodeBean
import io.coderf.arklab.user.bean.RequestLoginBean
import io.coderf.arklab.userapi.bean.UserInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * 登录仓库（[BaseNetworkRepository]）。
 * 登录 / 验证码关闭鉴权刷新，避免与 refresh-token 递归。
 * Loading / 错误 UI 由 ViewModel [io.coderf.arklab.common.base.BaseViewModel.launchRequest] 处理。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @updated 2026/12/3
 */
class LoginRepositoryImpl @Inject constructor(
    private val api: UserApiService
) : BaseNetworkRepository(api) {

    fun getImageCode(randomNumber: String): Flow<RequestResult<GraphicVerificationCodeBean>> {
        return request(enableAuthRetry = false, retryPolicy = RetryPolicy.None) {
            api.getImageCodeSuspend(randomNumber)
        }
    }

    fun login(requestLoginBean: RequestLoginBean): Flow<RequestResult<UserInfo>> {
        return request(enableAuthRetry = false, retryPolicy = RetryPolicy.None) {
            try {
                val tokenBean = api.getTokenSuspend(requestLoginBean)
                // 登录只保证拿到访问令牌；refresh_token 视服务端而定，有则存、无则跳过
                val token = tokenBean.tokenId ?: tokenBean.access_token
                require(!token.isNullOrBlank()) { "login token missing" }
                UserAccountHelper.setToken(token)
                tokenBean.refresh_token?.takeIf { it.isNotBlank() }?.let {
                    UserAccountHelper.setRefreshToken(it)
                }
                api.getUserInfoSuspend()
            } catch (e: CancellationException) {
                // 用户取消 Loading 时可能已写入 token，清掉避免「未跳转却已登录」
                UserAccountHelper.clearToken()
                throw e
            }
        }
    }

    fun logout(): Flow<RequestResult<Any?>> {
        return request {
            api.logoutSuspend()
        }
    }
}
