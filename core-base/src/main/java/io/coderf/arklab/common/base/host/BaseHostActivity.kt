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
import androidx.appcompat.widget.Toolbar
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.appbar.MaterialToolbar
import io.coderf.arklab.common.R
import io.coderf.arklab.common.api.AppManager
import io.coderf.arklab.common.api.Config
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.base.NetworkRequestUiBinder
import io.coderf.arklab.common.base.RequestErrorPresenter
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
import io.coderf.arklab.core.request.LoadingTicket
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
abstract class BaseHostActivity<VM : BaseViewModel> : AppCompatActivity(),
    RequestUi,
    AuthManager.AuthCallback {

    /** 日志 TAG，默认取当前类简单名。 */
    protected var TAG: String = this.javaClass.simpleName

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

    protected var authManager: AuthManager? = null

    protected var loadingDelegate: LoadingDelegate? = null

    private var toolbarDelegate: ToolbarDelegate? = null

    protected var initDataPolicy: InitDataPolicy = AlwaysInitData

    protected var pageArgumentsResolver: PageArgumentsResolver? = null

    protected var uiSafetyChecker: UiSafetyChecker? = null

    protected var hideKeyboardOnTouchOutsidePolicy: HideKeyboardOnTouchOutsidePolicy? = null

    protected var edgeToEdgePolicy: EdgeToEdgePolicy? = null

    protected var imeInsetPolicy: ImeInsetPolicy = ImeAdjustDisabled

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
        applyHideStatusBarIfNeeded()
    }

    protected open fun ensureDelegates() {
        if (pageArgumentsResolver == null) {
            pageArgumentsResolver = PageArguments.fromActivity(this)
        }
        if (uiSafetyChecker == null) {
            uiSafetyChecker = UiSafety.forActivity(this)
        }
        if (hideKeyboardOnTouchOutsidePolicy == null) {
            hideKeyboardOnTouchOutsidePolicy = HideKeyboardOnTouchOutsidePolicy {
                Config.getInstance().isHideKeyboardOnTouchOutside
            }
        }
        ensureEdgeToEdgePolicy()
    }

    private fun ensureEdgeToEdgePolicy() {
        if (edgeToEdgePolicy == null) {
            edgeToEdgePolicy = if (Config.getInstance().isEdgeToEdgeEnabled) {
                EdgeToEdgeEnabled
            } else {
                EdgeToEdgeDisabled
            }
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
            ensureDelegates()
            loadingDelegate = LoadingDelegate(
                this,
                lifecycle,
                requireNotNull(uiSafetyChecker) { "uiSafetyChecker is null" }
            )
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
        finish()
    }

    protected open fun getToolbarDelegate(): ToolbarDelegate {
        if (toolbarDelegate == null) {
            toolbarDelegate = ToolbarDelegate(this)
        }
        return requireNotNull(toolbarDelegate) { "toolbarDelegate is null" }
    }

    protected open fun hideKeyboardOnTouchOutside(): Boolean {
        ensureDelegates()
        return requireNotNull(hideKeyboardOnTouchOutsidePolicy) {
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
        val policy = edgeToEdgePolicy
        return policy != null && policy.shouldApply()
    }

    protected open fun shouldAdjustBottomForIme(): Boolean {
        return imeInsetPolicy.shouldAdjustBottomForIme()
    }

    protected open fun applyToolbarHeight() {
        val shell = toolbarBind
        if (!hasToolBar() || shell == null || shell.toolbarConfig == null) {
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
        val shell = toolbarBind
        if (!hasToolBar() || shell == null) {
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

    open fun createdToolbarConfig(): ToolbarConfig {
        return ToolbarConfig(this)
            .setEnableImmersionBar(enableImmersionBar())
            .setTitle(setTitleBar())
            .setBgColor(R.color.cardSurface)
            .applyStatusBar()
    }

    @Suppress("UNCHECKED_CAST")
    open fun createViewModel() {
        if (!::mViewModel.isInitialized) {
            val modelClass = ViewModelHelper.resolveViewModelClass(javaClass)
            mViewModel = ViewModelProvider(this)[modelClass] as VM
        }
        bindNetworkRequestUi()
    }

    protected open fun bindNetworkRequestUi() {
        NetworkRequestUiBinder.bind(this, mViewModel.networkRequestUiHost, this)
    }

    override fun onAuthSuccess(data: Bundle?) {
        // default no-op
    }

    override fun onAuthFail(resultCode: Int, data: Bundle?) {
        // default no-op
    }

    protected open fun hasToolBar(): Boolean = true

    protected open fun enableImmersionBar(): Boolean = false

    protected open fun shouldHideStatusBar(): Boolean {
        return immersiveBarPolicy.shouldHideSystemBars()
    }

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
        RequestErrorPresenter.show(error, this, errorService, authManager) { msg -> showToast(msg) }
    }

    override fun onBusinessCode(code: String, message: String) {
        showError(AppError.Business(code, message, null))
    }

    open fun startActivity(toClx: Class<*>) {
        startActivity(toClx, null)
    }

    open fun startActivity(toClx: Class<*>, bundle: Bundle?) {
        val intent = Intent(this, toClx)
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
        val intent = Intent(this, toClx)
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
