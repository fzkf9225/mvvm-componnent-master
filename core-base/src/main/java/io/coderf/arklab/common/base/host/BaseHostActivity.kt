package io.coderf.arklab.common.base.host

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.annotation.MenuRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.appcompat.widget.Toolbar
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.appbar.MaterialToolbar
import io.coderf.arklab.common.R
import io.coderf.arklab.common.api.AppManager
import io.coderf.arklab.common.api.Config
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.base.RequestErrorPresenter
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.core.ui.state.UiRoute
import io.coderf.arklab.common.bean.base.ToolbarConfig
import io.coderf.arklab.common.helper.AuthManager
import io.coderf.arklab.common.helper.LoadingDelegate
import io.coderf.arklab.common.helper.ViewModelHelper
import io.coderf.arklab.common.inter.ErrorService
import io.coderf.arklab.common.toolbar.ActivityToolbarShell
import io.coderf.arklab.common.utils.theme.EdgeToEdgeHelper
import io.coderf.arklab.common.utils.theme.ThemeUtils
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.core.request.RequestUi
import io.coderf.arklab.core.ui.delegate.AlwaysInitData
import io.coderf.arklab.core.ui.delegate.EdgeToEdgeDisabled
import io.coderf.arklab.core.ui.delegate.EdgeToEdgeEnabled
import io.coderf.arklab.core.ui.delegate.EdgeToEdgePolicy
import io.coderf.arklab.core.ui.delegate.HideKeyboardOnTouchOutsideDelegate
import io.coderf.arklab.core.ui.delegate.HideKeyboardOnTouchOutsidePolicy
import io.coderf.arklab.core.ui.delegate.ImeAdjustDisabled
import io.coderf.arklab.core.ui.delegate.ImeInsetPolicy
import io.coderf.arklab.core.ui.delegate.ImmersiveBarPolicy
import io.coderf.arklab.core.ui.delegate.ImmersiveBarsVisible
import io.coderf.arklab.core.ui.delegate.InitDataPolicy
import io.coderf.arklab.core.ui.delegate.PageArguments
import io.coderf.arklab.core.ui.delegate.PageArgumentsResolver
import io.coderf.arklab.core.ui.delegate.ToolbarDelegate
import io.coderf.arklab.core.ui.delegate.UiSafety
import io.coderf.arklab.core.ui.delegate.UiSafetyChecker
import javax.inject.Inject

/**
 * Activity 宿主基类：Auth / Loading / RequestUi / Policy / Toolbar 外壳。
 *
 * 不依赖 DataBinding / ViewBinding 类型；正文由子类 [attachContentTo] /
 * [attachContentAsRoot] 安装。
 *
 * 以 Kotlin 调用为基准：[mViewModel] 在 [createViewModel] 之后可用，页面内直接 `mViewModel.xxx`。
 *
 * @param VM ViewModel 类型
 * @author fz
 * @since 1.8
 */
abstract class BaseHostActivity<VM : BaseViewModel<*>> : AppCompatActivity(),
    AuthManager.AuthCallback,
    ScreenChromeHost {

    /** 日志 TAG，默认取当前类简单名。 */
    protected val TAG: String = this.javaClass.simpleName

    /** 页面 ViewModel。[createViewModel] 之后可用。 */
    protected lateinit var mViewModel: VM

    /**
     * Toolbar 外壳。历史字段名 `toolbarBind` 保留；类型为 [ActivityToolbarShell]
     *（仍提供 [ActivityToolbarShell.getToolbarConfig] / mainBar 等）。
     */
    protected var toolbarBind: ActivityToolbarShell? = null

    /** Hilt 注入的错误处理；Dagger 需要可注入字段，故保留 [JvmField]。 */
    @JvmField
    @Inject
    var errorService: ErrorService? = null

    /** 登录态管理；[createAuthManager] 幂等创建（构造会注册 ActivityResult，不可重复创建）。 */
    protected var authManager: AuthManager? = null

    /** 加载框委托；[createUIController] 时创建，承载 Loading / Toast 展示。 */
    protected var loadingDelegate: LoadingDelegate? = null

    /** Toolbar 委托；首次访问时创建。 */
    protected open val toolbarDelegate: ToolbarDelegate by lazy { ToolbarDelegate(this) }

    /** 是否执行 [initData] 的策略；默认 [AlwaysInitData]（每次 onCreate 都执行）。 */
    protected var initDataPolicy: InitDataPolicy = AlwaysInitData

    /** 页面入参解析器；[ensureDelegates] 时默认 [PageArguments.fromActivity]（取 Intent extras）。 */
    protected var pageArgumentsResolver: PageArgumentsResolver? = null

    /** UI 安全检查器；[ensureDelegates] 时默认 [UiSafety.forActivity]，弹 Dialog / Toast 前判断。 */
    protected var uiSafetyChecker: UiSafetyChecker? = null

    /** 点击输入框外区域是否收起软键盘；默认取 [Config.isHideKeyboardOnTouchOutside]。 */
    protected var hideKeyboardOnTouchOutsidePolicy: HideKeyboardOnTouchOutsidePolicy? = null

    /** 边到边策略；默认按 [Config.isEdgeToEdgeEnabled] 取 Enabled / Disabled。 */
    protected var edgeToEdgePolicy: EdgeToEdgePolicy? = null

    /** 软键盘弹出时是否顶起底部内容；默认 [ImeAdjustDisabled]（不随 IME 调整）。 */
    protected var imeInsetPolicy: ImeInsetPolicy = ImeAdjustDisabled

    /** 是否完全隐藏状态栏 / 导航栏（全屏等）；默认 [ImmersiveBarsVisible]（系统栏可见）。 */
    protected var immersiveBarPolicy: ImmersiveBarPolicy = ImmersiveBarsVisible

    /** 正文布局资源；ViewBinding 子类可忽略并用 inflate 回调。 */
    protected abstract fun getLayoutId(): Int

    /** 有 Toolbar 外壳时：将正文挂到 [container]（通常 attach=true inflate）。 */
    protected abstract fun attachContentTo(container: ViewGroup)

    /** 无 Toolbar 外壳时：正文作为 Activity content。 */
    protected abstract fun attachContentAsRoot()

    /** 正文根 View（Edge-to-Edge inset 等）。 */
    protected abstract fun getContentRoot(): View

    override fun onCreate(savedInstanceState: Bundle?) {
        if (shouldApplyEdgeToEdge()) {
            EdgeToEdgeHelper.enable(this)
        }
        super.onCreate(savedInstanceState)

        AppManager.getAppManager().addActivity(this)

        ensureDelegates()
        createAuthManager()
        createUIController()

        initToolbar()
        createViewModel()
        initView(savedInstanceState)
        if (shouldRunInitData(savedInstanceState)) {
            initData(resolvePageArguments())
        }
        bindScreenUiState()
        applyHideStatusBarIfNeeded()
    }

    protected open fun ensureDelegates() {
        pageArgumentsResolver = pageArgumentsResolver ?: PageArguments.fromActivity(this)
        uiSafetyChecker = uiSafetyChecker ?: UiSafety.forActivity(this)
        hideKeyboardOnTouchOutsidePolicy = hideKeyboardOnTouchOutsidePolicy
            ?: HideKeyboardOnTouchOutsidePolicy {
                Config.getInstance().isHideKeyboardOnTouchOutside
            }
        ensureEdgeToEdgePolicy()
    }

    private fun ensureEdgeToEdgePolicy() {
        edgeToEdgePolicy = edgeToEdgePolicy ?: if (Config.getInstance().isEdgeToEdgeEnabled) {
            EdgeToEdgeEnabled
        } else {
            EdgeToEdgeDisabled
        }
    }

    protected open fun shouldRunInitData(savedInstanceState: Bundle?): Boolean =
        initDataPolicy.shouldRunInitData(savedInstanceState)

    protected open fun resolvePageArguments(): Bundle {
        ensureDelegates()
        return checkNotNull(pageArgumentsResolver) { "pageArgumentsResolver is null" }.resolve()
    }

    protected fun isFirstCreation(savedInstanceState: Bundle?): Boolean = savedInstanceState == null

    protected open fun createAuthManager() {
        val manager = authManager ?: AuthManager(
            this,
            errorService?.unifyHandling() != false
        ).also { authManager = it }
        manager.setLoginCallback(this)
    }

    protected open fun createUIController() {
        val delegate = loadingDelegate ?: run {
            ensureDelegates()
            LoadingDelegate(
                this,
                lifecycle,
                checkNotNull(uiSafetyChecker) { "uiSafetyChecker is null" }
            ).also { loadingDelegate = it }
        }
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
        finish()
    }

    protected open fun hideKeyboardOnTouchOutside(): Boolean {
        ensureDelegates()
        return checkNotNull(hideKeyboardOnTouchOutsidePolicy) {
            "hideKeyboardOnTouchOutsidePolicy is null"
        }.isEnabled()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        ensureDelegates()
        if (hideKeyboardOnTouchOutside()) {
            HideKeyboardOnTouchOutsideDelegate.handleTouch(this, ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    protected open fun initToolbar() {
        if (hasToolBar()) {
            val shell = ActivityToolbarShell.install(this)
            toolbarBind = shell
            shell.setOnConfigChangedListener {
                applyToolbarHeight()
                applyContentUnderToolbarIfNeeded()
            }
            val config = createdToolbarConfig()
            shell.setToolbarConfig(config)
            attachContentTo(shell.mainContainer)
            applyToolbarHeight()
            applyContentUnderToolbarIfNeeded()
            if (shouldApplyEdgeToEdge()) {
                EdgeToEdgeHelper.applyNavigationBarInsets(
                    shell.mainContainer,
                    shouldAdjustBottomForIme()
                )
            }
            shell.mainBar.setNavigationOnClickListener {
                onBackPressedDispatcher.onBackPressed()
            }
        } else {
            createdToolbarConfig()
            attachContentAsRoot()
            if (shouldApplyEdgeToEdge()) {
                val adjustForIme = shouldAdjustBottomForIme()
                if (enableImmersionBar()) {
                    EdgeToEdgeHelper.applyNavigationBarInsets(getContentRoot(), adjustForIme)
                } else {
                    EdgeToEdgeHelper.applySystemBarInsets(getContentRoot(), adjustForIme)
                }
            }
        }
    }

    protected open fun shouldApplyEdgeToEdge(): Boolean {
        ensureEdgeToEdgePolicy()
        return edgeToEdgePolicy?.shouldApply() == true
    }

    protected open fun shouldAdjustBottomForIme(): Boolean =
        imeInsetPolicy.shouldAdjustBottomForIme()

    protected open fun applyToolbarHeight() {
        val shell = toolbarBind ?: return
        if (!hasToolBar()) {
            return
        }
        val toolbarConfig = shell.toolbarConfig ?: return
        val height = toolbarConfig.height
        val customHeight = toolbarConfig.hasCustomHeight()
        if (shouldApplyEdgeToEdge()) {
            EdgeToEdgeHelper.applyToolbarInsets(
                shell.mainBar,
                height,
                customHeight,
                toolbarConfig.isKeepStatusBarHeight
            )
        } else {
            EdgeToEdgeHelper.applyToolbarHeight(shell.mainBar, height, customHeight)
        }
    }

    protected open fun applyContentUnderToolbarIfNeeded() {
        val shell = toolbarBind ?: return
        if (!hasToolBar()) {
            return
        }
        val toolbarConfig = shell.toolbarConfig ?: return
        if (!toolbarConfig.isContentUnderToolbar) {
            return
        }
        val lp = shell.mainContainer.layoutParams
        if (lp is CoordinatorLayout.LayoutParams) {
            lp.behavior = null
            shell.mainContainer.layoutParams = lp
        }
        shell.appBar.bringToFront()
    }

    /** 当前 MaterialToolbar；无外壳时为 null。 */
    open val toolbar: MaterialToolbar?
        get() = toolbarBind?.mainBar

    /** 便捷访问当前 ToolbarConfig（无外壳时为 null）。 */
    open val toolbarConfig: ToolbarConfig?
        get() = toolbarBind?.toolbarConfig

    protected open fun inflateToolbarMenu(
        @MenuRes menuRes: Int,
        listener: Toolbar.OnMenuItemClickListener?
    ) {
        val toolbar = toolbar ?: return
        toolbar.menu.clear()
        toolbar.inflateMenu(menuRes)
        toolbar.setOnMenuItemClickListener(listener)
    }

    open fun createdToolbarConfig(): ToolbarConfig =
        ToolbarConfig(this)
            .setEnableImmersionBar(enableImmersionBar())
            .setTitle(setTitleBar())
            .setBgColor(R.color.cardSurface)
            .applyStatusBar()

    @Suppress("UNCHECKED_CAST")
    open fun createViewModel() {
        if (!::mViewModel.isInitialized) {
            val modelClass = ViewModelHelper.resolveViewModelClass(javaClass)
            mViewModel = ViewModelProvider(this)[modelClass] as VM
        }
    }

    /** 订阅 uiState：渲染 chrome，再交给 [renderScreen]。 */
    protected open fun bindScreenUiState() {
        ScreenChromeBinder.bind(this, mViewModel, renderChrome = true, host = this)
    }

    override fun isUiSafe(): Boolean {
        ensureDelegates()
        return checkNotNull(uiSafetyChecker) { "uiSafetyChecker is null" }.isUiSafe()
    }

    /** chrome 弹窗、Toast、跳转使用当前 Activity。 */
    override fun chromeContext(): android.content.Context = this

    /** 注入的错误处理服务；未注入时为 `null`，框架路由会跳过。 */
    override fun errorService(): ErrorService? = errorService

    /** 注入的登录态管理；未注入时为 `null`。 */
    override fun authManager(): AuthManager? = authManager

    /**
     * chrome 已由 [ScreenChromeBinder] 画完后回调。
     * 转给页面 [render]，只刷新本页业务字段。
     */
    override fun renderScreen(state: ScreenUiState) {
        render(state)
    }

    /**
     * 渲染本页业务内容。chrome（Loading / Toast / 错误 / 框架路由）已由基类处理。
     * 无业务字段的空壳页可不重写。
     */
    protected open fun render(state: ScreenUiState) {}

    /**
     * 处理 [UiRoute.Custom]。默认忽略；业务页按 [UiRoute.Custom.key] 自行跳转或执行。
     */
    override fun handleCustomRoute(route: UiRoute.Custom) {}

    /**
     * 用当前可见 NavHost 执行 destination / action 跳转。
     * 页面有多个 NavHost 时可重写本方法指定目标。
     */
    override fun navigateNavDestination(destId: Int, extras: Bundle?): Boolean {
        val navController = findNavControllerOrNull() ?: return false
        return try {
            navController.navigate(destId, extras)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 查找当前页可用的 NavController。
     *
     * @return 优先可见 NavHost；找不到为 null
     */
    private fun findNavControllerOrNull(): NavController? {
        val navHost = findNavHostFragment(supportFragmentManager) ?: return null
        return navHost.navController
    }

    /**
     * 在 Fragment 树中查找 NavHost。
     *
     * @param fragmentManager 起始 FragmentManager
     * @return 可见 NavHost，否则第一个 NavHost；没有则 null
     */
    private fun findNavHostFragment(fragmentManager: FragmentManager): NavHostFragment? {
        val fragments: List<Fragment> = fragmentManager.fragments
        fragments.filterIsInstance<NavHostFragment>().firstOrNull { it.isVisible }?.let { return it }
        fragments.filterIsInstance<NavHostFragment>().firstOrNull()?.let { return it }
        for (fragment in fragments) {
            findNavHostFragment(fragment.childFragmentManager)?.let { return it }
        }
        return null
    }

    override fun onAuthSuccess(data: Bundle?) {
        // default no-op
    }

    override fun onAuthFail(resultCode: Int, data: Bundle?) {
        // default no-op
    }

    protected open fun hasToolBar(): Boolean = true

    protected open fun enableImmersionBar(): Boolean = false

    protected open fun shouldHideStatusBar(): Boolean =
        immersiveBarPolicy.shouldHideSystemBars()

    protected open fun applyHideStatusBarIfNeeded() {
        if (shouldHideStatusBar()) {
            ThemeUtils.applyHideSystemBarsImmersive(this)
        }
    }

    override fun onResume() {
        super.onResume()
        applyHideStatusBarIfNeeded()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyHideStatusBarIfNeeded()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyHideStatusBarIfNeeded()
    }

    /**
     * 标题栏文案；无标题时可返回 null。
     */
    abstract fun setTitleBar(): String?

    abstract fun initView(savedInstanceState: Bundle?)

    /**
     * 页面数据初始化。
     */
    abstract fun initData(bundle: Bundle?)

    override fun onDestroy() {
        loadingDelegate?.hideLoading()
        toolbarBind?.release()
        super.onDestroy()
        AppManager.getAppManager().removeActivity(this)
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

    override fun refreshLoading(message: String) {
        loadingDelegate?.refreshLoading(message)
    }

    override fun hideLoading() {
        loadingDelegate?.hideLoading()
    }

    override fun showToast(msg: String?) {
        msg?.let { loadingDelegate?.showToast(it) }
    }

    open fun showToast(@StringRes strRes: Int) {
        loadingDelegate?.showToast(strRes)
    }

    override fun showError(error: AppError) {
        if (!isUiSafe()) {
            return
        }
        RequestErrorPresenter.show(error, this, errorService, authManager) { msg -> showToast(msg) }
    }

    @JvmOverloads
    open fun startActivity(toClx: Class<*>, bundle: Bundle? = null) {
        val intent = Intent(this, toClx)
        bundle?.let(intent::putExtras)
        startActivity(intent)
    }

    @JvmOverloads
    open fun startForResult(
        activityResultLauncher: ActivityResultLauncher<Intent>,
        toClx: Class<*>,
        bundle: Bundle? = null
    ) {
        val intent = Intent(this, toClx)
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
