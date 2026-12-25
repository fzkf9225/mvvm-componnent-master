package io.coderf.arklab.user.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.user.repository.UserRepositoryImpl
import io.coderf.arklab.user.state.UserUiState
import javax.inject.Inject

/**
 * 用户资料 ViewModel（新版 Flow + 单一 uiState）。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/23
 */
@HiltViewModel
class UserViewModel @Inject constructor(
    private val userRepository: UserRepositoryImpl
) : BaseViewModel<UserUiState>(UserUiState()) {

    /** 刷新用户资料并写入 [UserUiState.userInfo]。 */
    fun refreshUserInfo() {
        launchRequest(RequestOptions(showLoading = false)) {
            userRepository.refreshUserInfo().collectSuccess { info ->
                updateState { it.copy(userInfo = info) }
            }
        }
    }
}
