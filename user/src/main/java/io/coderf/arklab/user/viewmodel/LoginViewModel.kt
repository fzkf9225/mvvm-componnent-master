package io.coderf.arklab.user.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.user.api.UserAccountHelper
import io.coderf.arklab.user.state.LoginUiState
import io.coderf.arklab.user.bean.RequestLoginBean
import io.coderf.arklab.user.domain.model.LoginSubmitResult
import io.coderf.arklab.user.domain.usecase.HashLoginPasswordUseCase
import io.coderf.arklab.user.domain.usecase.PersistLoginAndDecideNavigationUseCase
import io.coderf.arklab.user.domain.usecase.ValidateLoginFormUseCase
import io.coderf.arklab.user.repository.LoginRepositoryImpl
import io.coderf.arklab.userapi.bean.UserInfo
import javax.inject.Inject
import kotlin.random.Random

/**
 * 登录页 ViewModel：单一 [LoginUiState] 驱动（MVVM + UDF，不持有页面）。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/23
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginRepository: LoginRepositoryImpl,
    private val validateLoginForm: ValidateLoginFormUseCase,
    private val hashLoginPassword: HashLoginPasswordUseCase,
    private val persistLoginAndDecideNavigation: PersistLoginAndDecideNavigationUseCase
) : BaseViewModel<LoginUiState>(
    LoginUiState(userName = UserAccountHelper.getAccount().orEmpty())
) {

    private var loginRequest = RequestLoginBean(UserAccountHelper.getAccount())

    /** 更新账号。 */
    fun updateUserName(name: String?) {
        val userName = name.orEmpty()
        loginRequest = loginRequest.copy(userName = userName)
        updateState { it.copy(userName = userName) }
    }

    /** 更新验证码输入。 */
    fun updateCode(code: String?) {
        val value = code.orEmpty()
        loginRequest = loginRequest.copy(code = value)
        updateState { it.copy(code = value) }
    }

    /**
     * 校验并发起登录；由 Activity 根据 [LoginSubmitResult] 展示 Toast 或协议弹窗。
     */
    fun attemptLogin(rawPassword: String?, agreementChecked: Boolean): LoginSubmitResult {
        when (
            val v = validateLoginForm(
                loginRequest.userName,
                rawPassword,
                loginRequest.code,
                agreementChecked
            )
        ) {
            is ValidateLoginFormUseCase.Outcome.Invalid ->
                return LoginSubmitResult.Toast(v.message)
            ValidateLoginFormUseCase.Outcome.AgreementRequired ->
                return LoginSubmitResult.NeedAgreementDialog
            ValidateLoginFormUseCase.Outcome.Ok -> { /* continue */ }
        }

        val plain = rawPassword ?: return LoginSubmitResult.Toast("请填写密码")
        val hashed = hashLoginPassword(plain)
        loginRequest = loginRequest.copy(password = hashed)
        launchRequest(
            RequestOptions(
                loadingMessage = "登录中，请稍后...",
                loadingCancelPolicy = LoadingCancelPolicy.CancelRequest
            )
        ) {
            loginRepository.login(loginRequest).collectSuccess { user ->
                updateState { it.copy(loggedInUser = user) }
            }
        }
        return LoginSubmitResult.Submitted
    }

    /**
     * 登录成功后决定导航，写入 [LoginUiState.postLoginRoute]。
     */
    fun onLoginSuccess(
        userInfo: UserInfo?,
        userName: String,
        activityStackSize: Int,
        hasTarget: Boolean
    ) {
        val route = persistLoginAndDecideNavigation.execute(
            userInfo,
            userName,
            activityStackSize,
            hasTarget
        )
        updateState { it.copy(postLoginRoute = route, loggedInUser = null) }
    }

    /** 页面完成登录后导航后清空路由，避免旋转重复跳转。 */
    fun consumePostLoginRoute() {
        updateState { it.copy(postLoginRoute = null) }
    }

    /** 刷新图形验证码。 */
    fun refreshCaptchaAndLoadImage() {
        val num = Random.nextInt(10000000, 100000000).toString()
        loginRequest = loginRequest.copy(num = num)
        launchRequest(RequestOptions(showLoading = false)) {
            loginRepository.getImageCode(num).collectSuccess { bean ->
                updateState { it.copy(captchaImage = bean.imageBase64) }
            }
        }
    }
}
