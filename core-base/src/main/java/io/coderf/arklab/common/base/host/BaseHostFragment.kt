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
    protected val TAG: String = this.javaClass.simpleName

    /** 页面 ViewModel。[createViewModel] 之后可用。 */
    protected lateinit var mViewModel: VM

    /** Hilt 注入的错误处理；Dagger 需要可注入字段，故保留 [JvmField]。 */
    @JvmField
    @Inject
    var errorService: ErrorService? = null

    /** 登录态管理；[createAuthManager] 幂等创建（构造会注册 ActivityResult，不可重复创建）。 */
    protected var authManager: AuthManager? = null

    /** 加载框委托；[createUIController] 时创建，承载 Loading / Toast 展示。 */
    protected var loadingDelegate: LoadingDelegate? = null

    /** 是否执行 [initData] 的策略；默认 [AlwaysInitData]（每次 onCreateView 都执行）。 */
    protected var initDataPolicy: InitDataPolicy = AlwaysInitData

    /** 页面入参解析器；[ensureDelegates] 时默认 [PageArguments.fromFragment]（取 arguments）。 */
    protected var pageArgumentsResolver: PageArgumentsResolver? = null

    /** UI 安全检查器；[ensureDelegates] 时默认 [UiSafety.forFragment]，弹 Dialog / Toast 前判断。 */
    protected var uiSafetyChecker: UiSafetyChecker? = null

    /** 布局资源；默认壳 [inflateContent] 用它 inflate，ViewBinding 子类可忽略并重写 [inflateContent]。 */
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
        pageArgumentsResolver = pageArgumentsResolver ?: PageArguments.fromFragment(this)
        uiSafetyChecker = uiSafetyChecker ?: UiSafety.forFragment(this)
    }

    protected open fun shouldRunInitData(savedInstanceState: Bundle?): Boolean =
        initDataPolicy.shouldRunInitData(savedInstanceState)

    protected open fun resolvePageArguments(): Bundle {
        ensureDelegates()
        return checkNotNull(pageArgumentsResolver) { "pageArgumentsResolver is null" }.resolve()
    }

    protected fun isFirstCreation(savedInstanceState: Bundle?): Boolean = savedInstanceState == null

    protected open fun isUiSafe(): Boolean {
        ensureDelegates()
        return checkNotNull(uiSafetyChecker) { "uiSafetyChecker is null" }.isUiSafe()
    }

    protected open fun createAuthManager() {
        val manager = authManager ?: AuthManager(
            this,
            errorService?.unifyHandling() != false
        ).also { authManager = it }
        manager.setLoginCallback(this)
    }

    protected open fun createUIController() {
        val delegate = loadingDelegate
            ?: LoadingDelegate.forFragment(this, viewLifecycleOwner).also { loadingDelegate = it }
        delegate.setOnLoadingCancelListener { policy -> onLoadingCancelled(policy) }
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
        msg?.let { loadingDelegate?.showToast(it) }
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

    @JvmOverloads
    open fun startActivity(toClx: Class<*>, bundle: Bundle? = null) {
        val intent = Intent(requireContext(), toClx)
        bundle?.let(intent::putExtras)
        startActivity(intent)
    }

    @JvmOverloads
    open fun startForResult(
        activityResultLauncher: ActivityResultLauncher<Intent>,
        toClx: Class<*>,
        bundle: Bundle? = null
    ) {
        val intent = Intent(requireContext(), toClx)
        bundle?.let(intent::putExtras)
        activityResultLauncher.launch(intent)
    }

    open fun startForResult(
        activityResultLauncher: ActivityResultLauncher<Intent>,
        intent: Intent
    ) {
        activityResultLauncher.launch(intent)
    }
}
