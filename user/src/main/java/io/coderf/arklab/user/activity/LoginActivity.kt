package io.coderf.arklab.user.activity

import io.coderf.arklab.common.utils.theme.ThemeAttrs
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.text.method.LinkMovementMethod
import android.view.KeyEvent
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.api.AppManager
import io.coderf.arklab.common.api.Config
import io.coderf.arklab.common.api.ConstantsHelper
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.base.BaseResponse
import io.coderf.arklab.common.utils.common.KeyBoardUtil
import io.coderf.arklab.common.utils.common.ClickView
import io.coderf.arklab.common.widget.dialog.ConfirmDialog
import io.coderf.arklab.common.widget.dialog.MessageDialog
import io.coderf.arklab.userapi.bean.UserInfo
import io.coderf.arklab.user.R
import io.coderf.arklab.user.api.UserAccountHelper
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.user.state.LoginUiState
import io.coderf.arklab.user.databinding.ActivityLoginBinding
import io.coderf.arklab.user.domain.model.LoginSubmitResult
import io.coderf.arklab.user.domain.model.PostLoginRoute
import io.coderf.arklab.user.ui.LoginAgreementMarkup
import io.coderf.arklab.user.viewmodel.LoginViewModel

/**
 * 登录，登录方式：账号密码登录
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2024/10/9 15:56
 * @updated 2026/9/12
 */
@AndroidEntryPoint
class LoginActivity : BaseVbActivity<LoginViewModel, ActivityLoginBinding>() {
private var bundle: Bundle? = null

    companion object {
        const val NOT_SUPPORT_LOGIN = "notSupportLogin"
    }

    override fun setTitleBar(): String {
        return "登录"
    }

    override fun hasToolBar(): Boolean {
        return false
    }

    override fun initView(savedInstanceState: Bundle?) {
        binding.cbAgreement.isChecked = UserAccountHelper.isAgree()
        binding.cbAgreement.text = LoginAgreementMarkup.build(
            ThemeAttrs.primary(this)
        )
        binding.cbAgreement.movementMethod = LinkMovementMethod.getInstance()
        ClickView.setOnClickListener(binding.loginSubmit) {
            submitLogin(binding.editPassword.text?.toString(), binding.cbAgreement.isChecked)
        }
        binding.editAccount.doAfterTextChanged { text ->
            mViewModel.updateUserName(text.toString())
        }
        binding.editVerificationCode.doAfterTextChanged { text ->
            mViewModel.updateCode(text.toString())
        }
        binding.imageVerificationCode.setOnClickListener {
            mViewModel.refreshCaptchaAndLoadImage()
        }
    }

    private fun syncEditTextIfChanged(edit: EditText, newText: String) {
        if (edit.text?.toString() == newText) return
        edit.setText(newText)
        edit.setSelection(newText.length)
    }

    private fun submitLogin(rawPassword: String?, agreementChecked: Boolean) {
        when (val result = mViewModel.attemptLogin(rawPassword, agreementChecked)) {
            is LoginSubmitResult.Toast -> showToast(result.message)
            LoginSubmitResult.NeedAgreementDialog -> showAgreementConsentDialog(rawPassword)
            LoginSubmitResult.Submitted -> { /* 网络结果写入 LoginUiState */ }
        }
    }

    private fun showAgreementConsentDialog(rawPassword: String?) {
        val themeColor = ThemeAttrs.primary(this)
        ConfirmDialog(this)
            .setSpannableContent(LoginAgreementMarkup.build(themeColor))
            .setNegativeText("拒绝")
            .setPositiveText("同意")
            .setCanOutSide(false)
            .setPositiveTextColor(themeColor)
            .setOnPositiveClickListener {
                binding.cbAgreement.isChecked = true
                submitLogin(rawPassword, agreementChecked = true)
            }
            .builder()
            .show()
    }

    @SuppressLint("SetTextI18n")
    override fun initData(bundle: Bundle?) {
        this.bundle = bundle
        binding.tvAppVersion.text =
            "版本 ${AppManager.getAppManager().getVersion(this@LoginActivity)}"
        mViewModel.refreshCaptchaAndLoadImage()
    }

    override fun render(state: ScreenUiState) {
        val login = state as? LoginUiState ?: return
        syncEditTextIfChanged(binding.editAccount, login.userName)
        syncEditTextIfChanged(binding.editVerificationCode, login.code)
        val image = login.captchaImage
        if (!image.isNullOrBlank()) {
            Glide.with(this).load(image).apply(
                RequestOptions()
                    .error(Config.getInstance().defaultErrorImageRes)
                    .placeholder(Config.getInstance().defaultPlaceholderRes)
            ).into(binding.imageVerificationCode)
        }
        login.loggedInUser?.let { userInfo: UserInfo? ->
            hideKeyboard()
            mViewModel.onLoginSuccess(
                userInfo,
                binding.editAccount.text.toString(),
                AppManager.getAppManager().activityStack.size,
                hasTarget()
            )
        }
        when (login.postLoginRoute) {
            PostLoginRoute.OPEN_MAIN -> {
                mViewModel.consumePostLoginRoute()
                navigateToMain()
            }
            PostLoginRoute.OPEN_TARGET -> {
                mViewModel.consumePostLoginRoute()
                navigateToTarget()
            }
            PostLoginRoute.FINISH_TO_LAST -> {
                mViewModel.consumePostLoginRoute()
                navigateToLast()
            }
            null -> Unit
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Loading 可取消时先交给 Dialog / OnBackPressed（取消请求），不要直接回桌面
            if (loadingDelegate?.isLoading == true) {
                return super.onKeyDown(keyCode, event)
            }
            val mIntent = Intent(Intent.ACTION_MAIN)
            mIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            mIntent.addCategory(Intent.CATEGORY_HOME)
            startActivity(mIntent)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun hideKeyboard() {
        try {
            KeyBoardUtil.closeKeyboard(binding.editAccount, this)
            KeyBoardUtil.closeKeyboard(binding.editPassword, this)
            KeyBoardUtil.closeKeyboard(binding.editVerificationCode, this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun hasTarget(): Boolean {
        return continuationIntent() != null
    }

    @SuppressLint("UnsafeIntentLaunch")
    private fun navigateToLast() {
        showToast("登录成功！")
        // 普通 toLogin(context) 无 extras；有 bundle 再回传，禁止 bundle!!。
        val result = Intent().also { out ->
            bundle?.let { out.putExtras(it) }
        }
        setResult(RESULT_OK, result)
        finish()
    }

    private fun navigateToTarget() {
        val extras = bundle
        val targetIntent = continuationIntent()
        if (targetIntent == null || extras == null) {
            navigateToLast()
            return
        }
        startActivity(targetIntent)
        finish()
    }

    @Suppress("DEPRECATION")
    private fun continuationIntent(): Intent? =
        bundle?.getParcelable(ConstantsHelper.LOGIN_CONTINUATION_INTENT)

    private fun navigateToMain() {
        showToast("登录成功！")
        errorService?.toMain(this, null)
    }

    override fun showError(error: io.coderf.arklab.core.request.AppError) {
        super.showError(error)
        if (error is io.coderf.arklab.core.request.AppError.Business
            && NOT_SUPPORT_LOGIN == error.code
        ) {
            MessageDialog(this)
                .setMessage(error.message)
                .setOnPositiveClickListener {
                    it.dismiss()
                }
                .builder()
                .show()
        }
    }
}
