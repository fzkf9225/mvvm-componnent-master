package io.coderf.arklab.common.base.host

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.base.NetworkRequestUiBinder
import io.coderf.arklab.common.base.RequestErrorPresenter
import io.coderf.arklab.common.helper.AuthManager
import io.coderf.arklab.common.helper.LoadingDelegate
import io.coderf.arklab.common.helper.ViewModelHelper
import io.coderf.arklab.common.inter.ErrorService
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.core.request.LoadingTicket
import io.coderf.arklab.core.request.RequestUi
import io.coderf.arklab.core.ui.delegate.AlwaysInitData
import io.coderf.arklab.core.ui.delegate.InitDataPolicy
import io.coderf.arklab.core.ui.delegate.PageArguments
import io.coderf.arklab.core.ui.delegate.PageArgumentsResolver
import io.coderf.arklab.core.ui.delegate.UiSafety
import io.coderf.arklab.core.ui.delegate.UiSafetyChecker
import javax.inject.Inject

/**
 * Fragment 宿主基类：Auth / Loading / RequestUi / Policy，无 Binding 类型依赖。
 *
 * 以 Kotlin 调用为基准：[mViewModel] 在 [createViewModel] 之后可用，页面内直接 `mViewModel.xxx`。
 *
 * @param VM ViewModel 类型
 * @author fz
 * @since 1.8
 */
abstract class BaseHostFragment<VM : BaseViewModel> : Fragment(),
    RequestUi,
    AuthManager.AuthCallback {

    /** 日志 TAG，默认取当前类简单名。 */
    protected var TAG: String = this.javaClass.simpleName

    /** 页面 ViewModel。[createViewModel] 之后可用。 */
    protected lateinit var mViewModel: VM

    /** Hilt 注入的错误处理；Dagger 需要可注入字段，故保留 [JvmField]。 */
    @JvmField
    @Inject
    var errorService: ErrorService? = null

    protected var authManager: AuthManager? = null

    protected var loadingDelegate: LoadingDelegate? = null

    protected var initDataPolicy: InitDataPolicy = AlwaysInitData

    protected var pageArgumentsResolver: PageArgumentsResolver? = null

    protected var uiSafetyChecker: UiSafetyChecker? = null

    protected abstract fun getLayoutId(): Int

    /**
     * 创建正文；返回根 View。子类在此完成 DataBinding / ViewBinding inflate。
     */
    protected abstract fun inflateContent(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View

    /** 正文根 View（列表等 Host 逻辑使用）。 */
    protected abstract fun getContentRoot(): View

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        ensureDelegates()
        createAuthManager()
        createUIController()
        val root = inflateContent(inflater, container, savedInstanceState)
        createViewModel()
        initView(savedInstanceState)
        if (shouldRunInitData(savedInstanceState)) {
            initData(resolvePageArguments())
        }
        return root
    }

    protected open fun ensureDelegates() {
        if (pageArgumentsResolver == null) {
            pageArgumentsResolver = PageArguments.fromFragment(this)
        }
        if (uiSafetyChecker == null) {
            uiSafetyChecker = UiSafety.forFragment(this)
        }
    }

    protected open fun shouldRunInitData(savedInstanceState: Bundle?): Boolean {
        return initDataPolicy.shouldRunInitData(savedInstanceState)
    }

    protected open fun resolvePageArguments(): Bundle {
        ensureDelegates()
        return requireNotNull(pageArgumentsResolver) { "pageArgumentsResolver is null" }.resolve()
    }

    protected fun isFirstCreation(savedInstanceState: Bundle?): Boolean {
        return savedInstanceState == null
    }

    protected open fun isUiSafe(): Boolean {
        ensureDelegates()
        return requireNotNull(uiSafetyChecker) { "uiSafetyChecker is null" }.isUiSafe()
    }

    protected open fun createAuthManager() {
        if (authManager == null) {
            val service = errorService
            val unify = service == null || service.unifyHandling()
            authManager = AuthManager(this, unify)
        }
        requireNotNull(authManager) { "authManager is null" }.setLoginCallback(this)
    }

    protected open fun createUIController() {
        if (loadingDelegate == null) {
            loadingDelegate = LoadingDelegate.forFragment(this, viewLifecycleOwner)
        }
        requireNotNull(loadingDelegate) { "loadingDelegate is null" }
            .setOnLoadingCancelListener { policy -> onLoadingCancelled(policy) }
    }

    protected open fun onLoadingCancelled(policy: LoadingCancelPolicy) {
        if (::mViewModel.isInitialized) {
            mViewModel.cancelUiRequests()
        } else {
            loadingDelegate?.hideLoading()
        }
        if (policy.shouldExitOnCancel() && isUiSafe()) {
            finishAfterLoadingCancel()
        }
    }

    protected open fun finishAfterLoadingCancel() {
        requireActivity().onBackPressedDispatcher.onBackPressed()
    }

    @Suppress("UNCHECKED_CAST")
    open fun createViewModel() {
        if (!::mViewModel.isInitialized) {
            val modelClass = ViewModelHelper.resolveViewModelClass(javaClass)
            val owner = if (useActivityViewModel()) requireActivity() else this
            mViewModel = ViewModelProvider(owner)[modelClass] as VM
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindNetworkRequestUi()
    }

    protected open fun bindNetworkRequestUi() {
        // useActivityViewModel 时 VM 在 Activity 作用域，类型可能与 Activity 主 VM 不同，
        // 仍须 bind 本 Host；与 Activity 同实例时由 Host.tryClaimErrorBinder 保证单消费者。
        val owner = if (useActivityViewModel()) requireActivity() else viewLifecycleOwner
        NetworkRequestUiBinder.bind(owner, mViewModel.networkRequestUiHost, resolveRequestUi())
    }

    protected open fun resolveRequestUi(): RequestUi {
        if (!useActivityViewModel()) {
            return this
        }
        val activity = requireActivity()
        require(activity is RequestUi) {
            "${javaClass.simpleName}.useActivityViewModel()==true 时，宿主 Activity 必须实现 RequestUi" +
                    "（如 BaseHostActivity / BaseActivity / BaseVbActivity）"
        }
        return activity
    }

    open fun useActivityViewModel(): Boolean = false

    protected abstract fun initView(savedInstanceState: Bundle?)

    /**
     * 页面数据初始化。
     */
    protected abstract fun initData(bundle: Bundle?)

    override fun onAuthSuccess(data: Bundle?) {
        // default no-op
    }

    override fun onAuthFail(resultCode: Int, data: Bundle?) {
        // default no-op
    }

    override fun onDestroyView() {
        loadingDelegate?.hideLoading()
        super.onDestroyView()
    }

    override fun onDestroy() {
        super.onDestroy()
        authManager?.unregister()
    }

    override fun showLoading(message: String, enableDynamicEllipsis: Boolean) {
        showLoading(message, enableDynamicEllipsis, LoadingCancelPolicy.None)
    }

    override fun showLoading(
        message: String,
        enableDynamicEllipsis: Boolean,
        cancelPolicy: LoadingCancelPolicy
    ) {
        loadingDelegate?.showLoading(message, enableDynamicEllipsis, cancelPolicy)
    }

    override fun hideLoading() {
        loadingDelegate?.hideLoading()
    }

    override fun openLoading(
        message: String,
        enableDynamicEllipsis: Boolean,
        cancelPolicy: LoadingCancelPolicy
    ): LoadingTicket {
        showLoading(message, enableDynamicEllipsis, cancelPolicy)
        return LoadingTicket.NONE
    }

    override fun closeLoading(ticket: LoadingTicket) {
        hideLoading()
    }

    override fun refreshLoading(ticket: LoadingTicket, message: String) {
        refreshLoading(message)
    }

    override fun refreshLoading(message: String) {
        loadingDelegate?.refreshLoading(message)
    }

    open fun showToast(msg: String?) {
        if (msg == null) return
        loadingDelegate?.showToast(msg)
    }

    open fun showToast(@StringRes strRes: Int) {
        loadingDelegate?.showToast(strRes)
    }

    override fun showError(error: AppError) {
        if (!isUiSafe()) {
            return
        }
        RequestErrorPresenter.show(
            error,
            requireContext(),
            errorService,
            authManager
        ) { msg -> showToast(msg) }
    }

    override fun onBusinessCode(code: String, message: String) {
        showError(AppError.Business(code, message, null))
    }

    open fun startActivity(toClx: Class<*>) {
        startActivity(toClx, null)
    }

    open fun startActivity(toClx: Class<*>, bundle: Bundle?) {
        val intent = Intent(requireContext(), toClx)
        if (bundle != null) {
            intent.putExtras(bundle)
        }
        startActivity(intent)
    }

    open fun startForResult(
        activityResultLauncher: ActivityResultLauncher<Intent>,
        toClx: Class<*>
    ) {
        startForResult(activityResultLauncher, toClx, null)
    }

    open fun startForResult(
        activityResultLauncher: ActivityResultLauncher<Intent>,
        toClx: Class<*>,
        bundle: Bundle?
    ) {
        val intent = Intent(requireContext(), toClx)
        if (bundle != null) {
            intent.putExtras(bundle)
        }
        activityResultLauncher.launch(intent)
    }

    open fun startForResult(
        activityResultLauncher: ActivityResultLauncher<Intent>,
        intent: Intent
    ) {
        activityResultLauncher.launch(intent)
    }
}
