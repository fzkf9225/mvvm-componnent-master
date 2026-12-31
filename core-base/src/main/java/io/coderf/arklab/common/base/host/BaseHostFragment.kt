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
import androidx.navigation.fragment.findNavController
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.base.RequestErrorPresenter
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.core.ui.state.UiRoute
import io.coderf.arklab.common.helper.AuthManager
import io.coderf.arklab.common.helper.LoadingDelegate
import io.coderf.arklab.common.helper.ViewModelHelper
import io.coderf.arklab.common.inter.ErrorService
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.request.LoadingCancelPolicy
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
abstract class BaseHostFragment<VM : BaseViewModel<*>> : Fragment(),
    AuthManager.AuthCallback,
    ScreenChromeHost {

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

    override fun isUiSafe(): Boolean {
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
        bindScreenUiState()
    }

    /**
     * 订阅 uiState。
     * [useActivityViewModel] 为 true 时 chrome 由 Activity 渲染，本 Fragment 只 [render]。
     */
    protected open fun bindScreenUiState() {
        val owner = if (useActivityViewModel()) requireActivity() else viewLifecycleOwner
        ScreenChromeBinder.bind(
            owner,
            mViewModel,
            renderChrome = !useActivityViewModel(),
            host = this,
        )
    }

    /** chrome 弹窗、Toast、跳转使用当前 Fragment 的 Context。 */
    override fun chromeContext(): android.content.Context = requireContext()

    /** 注入的错误处理服务；未注入时为 `null`，框架路由会跳过。 */
    override fun errorService(): ErrorService? = errorService

    /** 注入的登录态管理；未注入时为 `null`。 */
    override fun authManager(): AuthManager? = authManager

    /**
     * chrome 已由 [ScreenChromeBinder] 画完后回调。
     * [useActivityViewModel] 为 true 时 chrome 由 Activity 处理，这里仍只转给 [render]。
     */
    override fun renderScreen(state: ScreenUiState) {
        render(state)
    }

    /**
     * 渲染本页业务内容。chrome（Loading / Toast / 错误 / 框架路由）已由宿主处理。
     * 无业务字段的空壳页可不重写。
     */
    protected open fun render(state: ScreenUiState) {}

    /**
     * 处理 [UiRoute.Custom]。默认忽略；业务页按 [UiRoute.Custom.key] 自行跳转或执行。
     * [useActivityViewModel] 为 true 时自定义路由由 Activity 处理，本方法不会被走到。
     */
    override fun handleCustomRoute(route: UiRoute.Custom) {}

    /**
     * 用当前 Fragment 所在 NavController 执行 destination / action 跳转。
     */
    override fun navigateNavDestination(destId: Int, extras: Bundle?): Boolean {
        return try {
            findNavController().navigate(destId, extras)
            true
        } catch (_: Exception) {
            false
        }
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
        val activityUi = activityChromeUi()
        if (activityUi != null) {
            activityUi.showLoading(message, enableDynamicEllipsis, cancelPolicy)
            return
        }
        loadingDelegate?.showLoading(message, enableDynamicEllipsis, cancelPolicy)
    }

    override fun hideLoading() {
        val activityUi = activityChromeUi()
        if (activityUi != null) {
            activityUi.hideLoading()
            return
        }
        loadingDelegate?.hideLoading()
    }

    override fun refreshLoading(message: String) {
        val activityUi = activityChromeUi()
        if (activityUi != null) {
            activityUi.refreshLoading(message)
            return
        }
        loadingDelegate?.refreshLoading(message)
    }

    override fun showToast(msg: String?) {
        val activityUi = activityChromeUi()
        if (activityUi != null) {
            activityUi.showToast(msg)
            return
        }
        msg?.let { loadingDelegate?.showToast(it) }
    }

    open fun showToast(@StringRes strRes: Int) {
        loadingDelegate?.showToast(strRes)
    }

    override fun showError(error: AppError) {
        val activityUi = activityChromeUi()
        if (activityUi != null) {
            activityUi.showError(error)
            return
        }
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

    /**
     * [useActivityViewModel] 为 true 时，Loading / 错误画在宿主 Activity 上。
     *
     * @return 宿主 Activity；本页自己渲染时为 `null`
     */
    private fun activityChromeUi(): ScreenChromeHost? {
        if (!useActivityViewModel()) {
            return null
        }
        val activity = requireActivity()
        require(activity is ScreenChromeHost) {
            "${javaClass.simpleName}.useActivityViewModel()==true 时，宿主 Activity 必须实现 ScreenChromeHost" +
                "（如 BaseHostActivity / BaseActivity / BaseVbActivity）"
        }
        return activity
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
