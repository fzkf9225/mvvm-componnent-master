package io.coderf.arklab.common.activity

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.core.net.toUri
import com.google.android.material.appbar.MaterialToolbar
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.BuildConfig
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.BaseActivity
import io.coderf.arklab.common.bean.base.ToolbarConfig
import io.coderf.arklab.common.databinding.WebViewBinding
import io.coderf.arklab.common.enums.WebViewUrlTypeEnum
import io.coderf.arklab.common.helper.CordovaDialogsHelper
import io.coderf.arklab.common.helper.WebViewLocalUrlResolver
import io.coderf.arklab.common.helper.WebViewNativeLocationHelper
import io.coderf.arklab.common.qrcode.scan.QrScanConfig
import io.coderf.arklab.common.qrcode.scan.QrScanHelper
import io.coderf.arklab.common.utils.common.ConfigurableWebViewClient
import io.coderf.arklab.common.utils.common.NativeWebChromeClient
import io.coderf.arklab.common.viewmodel.WebViewViewModel
import io.coderf.arklab.common.webview.WebViewConfig
import io.coderf.arklab.common.webview.bridge.BridgeCodes
import io.coderf.arklab.common.webview.bridge.BridgeHost
import io.coderf.arklab.common.webview.bridge.BridgePluginHub
import io.coderf.arklab.common.webview.bridge.WebViewBridgeCoordinator
import io.coderf.arklab.common.webview.bridge.WebViewJsBridge
import io.coderf.arklab.common.webview.bridge.info.WebViewHostInfo
import io.coderf.arklab.common.webview.bridge.plugin.LocationBridgePlugin
import io.coderf.arklab.common.webview.bridge.plugin.ScanBridgePlugin
import io.coderf.arklab.common.webview.bridge.plugin.UserBridgePlugin
import io.coderf.arklab.common.widget.dialog.WebViewActionSheetDialog
import io.coderf.arklab.common.webview.error.WebViewErrorPages
import io.coderf.arklab.common.webview.menu.WebViewMenuAction
import io.coderf.arklab.common.webview.menu.WebViewMenuCoordinator
import org.json.JSONObject

/**
 * 通用 WebView 容器（仅依赖 common 模块，无 core-media / core-gnss）。
 *
 * <p>能力：网络 / assets / 沙盒 / 下载目录；JS 对话框；原生文件选择与拍照；
 * Cordova 精简 Bridge；主文档失败时内置静态错误页。</p>
 *
 * <p>状态见 [WebViewViewModel]；Bridge / 菜单见
 * [WebViewBridgeCoordinator] / [WebViewMenuCoordinator]。</p>
 *
 * <p>需要 MediaHelper 增强请使用 core-form 的 UiWebViewActivity。
 * 启动请用 [io.coderf.arklab.common.webview.WebViewHelper] + [WebViewConfig]。</p>
 *
 * @author fz
 * @version 2.1
 * @since 1.0
 * @created 2026/9/1 22:51
 * @updated 2026/12/11 16:25
 */
@AndroidEntryPoint
open class WebViewActivity :
    BaseActivity<WebViewViewModel, WebViewBinding>(),
    BridgeHost,
    WebViewMenuCoordinator.Host {

    /** 与 [mViewModel.config] 同步，供子类读取 */
    protected val webViewConfig: WebViewConfig
        get() = mViewModel.config

    protected lateinit var dialogsHelper: CordovaDialogsHelper
    protected var nativeWebChromeClient: NativeWebChromeClient? = null
    protected var nativeLocationHelper: WebViewNativeLocationHelper? = null

    protected var bridgeCoordinator: WebViewBridgeCoordinator? = null
    protected var menuCoordinator: WebViewMenuCoordinator? = null

    /** 兼容旧访问：当前 Bridge */
    protected val jsBridge: WebViewJsBridge?
        get() = bridgeCoordinator?.jsBridge

    /** 兼容旧访问：插件 Hub */
    protected val bridgePluginHub: BridgePluginHub?
        get() = bridgeCoordinator?.pluginHub

    private var scanLauncher: ActivityResultLauncher<ScanOptions>? = null

    override fun getLayoutId(): Int = R.layout.web_view

    override fun hasToolBar(): Boolean {
        // 仅读取开关；勿在此赋值 config（applyToolbarHeight 会反复调用）。
        return WebViewConfig.fromIntent(intent).hasToolbar
    }

    override fun setTitleBar(): String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun initView(savedInstanceState: Bundle?) {
        dialogsHelper = CordovaDialogsHelper(this)
        nativeLocationHelper = createLocationHelper()
        nativeWebChromeClient = createWebChromeClient()
        binding.webView.webChromeClient = nativeWebChromeClient
        menuCoordinator = WebViewMenuCoordinator(this, this)

        scanLauncher = registerForActivityResult(ScanContract()) { result ->
            val callbackId = mViewModel.pendingScanCallbackId
            mViewModel.pendingScanCallbackId = null
            if (callbackId.isNullOrEmpty()) {
                return@registerForActivityResult
            }
            bridgeCoordinator?.dispatchScanResult(callbackId, result.contents.orEmpty())
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (binding.webView.canGoBack()) {
                        binding.webView.goBack()
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            },
        )
    }

    /**
     * 创建 WebChromeClient，默认 [NativeWebChromeClient]。子类可覆盖以接入 core-form 增强实现。
     */
    protected open fun createWebChromeClient(): NativeWebChromeClient {
        return NativeWebChromeClient(
            this,
            dialogsHelper,
            binding.progressBar,
            getWebTitleTextView(),
        )
    }

    /**
     * 创建定位助手，默认 [WebViewNativeLocationHelper]。
     * 返回 null 表示由子类自行实现定位（如 GpsStarter）。
     */
    protected open fun createLocationHelper(): WebViewNativeLocationHelper? {
        return WebViewNativeLocationHelper(this)
    }

    protected open fun getWebTitleTextView(): TextView? {
        val toolbar: MaterialToolbar = toolbar ?: return null
        val titleView = ToolbarConfig.findToolbarTitleView(toolbar)
        if (titleView != null) {
            return titleView
        }
        val current = toolbar.title
        toolbar.title = current ?: ""
        return ToolbarConfig.findToolbarTitleView(toolbar)
    }

    override fun initData(bundle: Bundle) {
        val config = mViewModel.applyBundle(bundle)

        if (config.hasToolbar) {
            toolbarBind?.toolbarConfig?.setTitle(config.title)
        }
        if (config.hasToolbar && config.hasMenu) {
            inflateToolbarMenu(R.menu.menu_browser) { item ->
                if (item.itemId == R.id.toolbar_web_menu) {
                    showWebViewActionSheet()
                    true
                } else {
                    false
                }
            }
        }

        val loadUrl = config.loadUrl
        if (loadUrl.isNullOrEmpty()) {
            showToast("目标地址不存在！")
            return
        }
        mViewModel.originalLoadUrl = loadUrl

        binding.webView.urlType = config.urlType
        val domainValue = config.domain
        if (!domainValue.isNullOrEmpty()) {
            binding.webView.setDomain(domainValue)
        }

        binding.webView.setOnPageLoadListener(object : ConfigurableWebViewClient.OnPageLoadListener {
            override fun onPageStarted(pageUrl: String) {
                mViewModel.onPageStarted(pageUrl)
            }

            override fun onPageFinished(pageUrl: String) {
                bridgeCoordinator?.ensureCallbacksInitialized()
            }

            override fun onMainFrameError(errorCode: Int, description: String) {
                if (mViewModel.showingBuiltinErrorPage) {
                    return
                }
                if (config.enableErrorPages) {
                    showBuiltinErrorPage(config.resolveErrorPageForWebViewError(errorCode))
                } else {
                    showToast(mViewModel.describeLoadError(errorCode, description))
                }
            }

            override fun onMainFrameHttpError(
                statusCode: Int,
                reasonPhrase: String,
                mimeType: String?,
            ) {
                if (mViewModel.showingBuiltinErrorPage || !config.enableHttpErrorPages) {
                    return
                }
                if (!WebViewErrorPages.shouldReplaceHttpError(
                        statusCode,
                        mimeType,
                        config.httpErrorReplaceHtml,
                    )
                ) {
                    return
                }
                showBuiltinErrorPage(config.resolveErrorPageForHttpStatus(statusCode))
            }

            override fun onSslError(error: SslError) {
                if (BuildConfig.DEBUG || mViewModel.showingBuiltinErrorPage) {
                    return
                }
                if (config.enableErrorPages) {
                    showBuiltinErrorPage(config.resolveErrorPageGeneric())
                } else {
                    showToast("SSL 证书校验失败")
                }
            }

            override fun onRetryRequested() {
                refreshWebPage()
            }
        })

        if (config.enableJsBridge) {
            attachJsBridge(config.resolveJsBridgeName())
        }

        binding.webView.loadConfiguredUrl(loadUrl)
    }

    /**
     * 注入 Bridge；先内置插件，再 [registerBridgePlugins]。
     */
    protected open fun attachJsBridge(bridgeName: String) {
        val coordinator = WebViewBridgeCoordinator(this)
        bridgeCoordinator = coordinator
        coordinator.attach(binding.webView, bridgeName) { hub ->
            registerBridgePlugins(hub)
        }
    }

    /**
     * 注册业务 Bridge 插件（在内置 App/User/UI… 之后）。
     */
    protected open fun registerBridgePlugins(hub: BridgePluginHub) {
        // 默认无业务插件；子类按需追加
    }

    /**
     * 展示微信风格底部操作面板。子类可覆盖 [buildWebViewMenuActions] 增删菜单项。
     */
    protected open fun showWebViewActionSheet() {
        val coordinator = menuCoordinator ?: return
        val actions = buildWebViewMenuActions()
        if (actions.isEmpty()) {
            return
        }
        val hint = getString(
            R.string.webview_sheet_provider,
            coordinator.resolveProviderLabel(),
        )
        WebViewActionSheetDialog(
            this,
            hint,
            actions,
            ::onWebViewMenuActionSelected,
        ).show()
    }

    /**
     * 构建底部菜单项，默认委托 [WebViewMenuCoordinator]；子类可 super 后追加。
     */
    protected open fun buildWebViewMenuActions(): List<WebViewMenuAction> {
        return menuCoordinator?.buildActions().orEmpty()
    }

    /**
     * 底部菜单点击；默认委托 Coordinator，未处理的 id 可留给子类。
     */
    protected open fun onWebViewMenuActionSelected(action: WebViewMenuAction) {
        menuCoordinator?.onActionSelected(action)
    }

    /**
     * 刷新当前页；若正在展示错误页，则重新加载业务原始地址。
     */
    override fun refreshWebPage() {
        val originalUrl = resolveOriginalLoadUrl()
        if (mViewModel.showingBuiltinErrorPage ||
            mViewModel.isLoadedErrorPage(binding.webView.url)
        ) {
            if (originalUrl.isNullOrEmpty()) {
                return
            }
            mViewModel.clearErrorPageState()
            binding.webView.loadConfiguredUrl(originalUrl)
            return
        }
        if (!originalUrl.isNullOrEmpty()) {
            binding.webView.loadConfiguredUrl(originalUrl)
        } else {
            binding.webView.reload()
        }
    }

    override fun resolveOriginalLoadUrl(): String? {
        return mViewModel.resolveOriginalLoadUrl(binding.webView.getLoadUrl())
    }

    override fun showMenuToast(message: String) {
        showToast(message)
    }

    override fun webViewDomain(): String? = binding.webView.domain

    override fun webViewConfig(): WebViewConfig = mViewModel.config

    /**
     * 加载错误静态页。
     */
    protected open fun showBuiltinErrorPage(pageRef: String) {
        val domain = binding.webView.domain
        val target = WebViewLocalUrlResolver.resolveLoadUrl(
            this,
            domain,
            WebViewUrlTypeEnum.AUTO.type,
            pageRef,
        )
        mViewModel.markShowingErrorPage(target)
        binding.webView.stopLoading()
        binding.webView.loadUrl(target)
    }

    /**
     * 分享当前页：自定义 [WebViewConfig.menuShareAction] 优先，否则系统分享。
     */
    override fun shareCurrentPage() {
        val url = resolveOriginalLoadUrl()
        if (url.isNullOrEmpty()) {
            showToast("目标地址为空！")
            return
        }
        val title = webViewConfig.title?.takeIf { it.isNotBlank() }
        val custom = webViewConfig.menuShareAction
        if (custom != null) {
            custom.onShare(url, title)
            return
        }
        shareText(url, title ?: getString(R.string.webview_share_chooser))
    }

    override fun onPause() {
        binding.webView.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        binding.webView.onResume()
    }

    override fun onDestroy() {
        if (::dialogsHelper.isInitialized) {
            dialogsHelper.destroyLastDialog()
        }
        nativeWebChromeClient?.cancelPendingFileChooser()
        releaseLocationHelper()
        bridgeCoordinator?.detach(binding.webView)
        bridgeCoordinator = null
        menuCoordinator = null
        binding.webView.release()
        super.onDestroy()
    }

    /**
     * 释放定位资源，子类若使用 GpsStarter 需覆盖此方法。
     */
    protected open fun releaseLocationHelper() {
        nativeLocationHelper?.cancel()
        nativeLocationHelper = null
    }

    // region BridgeHost

    override fun getBridgeContext(): Context = this

    override fun startQrScan(callbackId: String) {
        runOnUiThread {
            mViewModel.pendingScanCallbackId = callbackId
            val launcher = scanLauncher ?: run {
                bridgePluginHub?.completeError(
                    callbackId,
                    BridgeCodes.INTERNAL_ERROR,
                    "scan launcher unavailable",
                    ScanBridgePlugin.SERVICE,
                    "start",
                )
                return@runOnUiThread
            }
            launcher.launch(
                QrScanHelper.buildScanOptions(
                    QrScanConfig.defaults().setHandleResultInPage(false),
                ),
            )
        }
    }

    override fun requestSingleLocation(callbackId: String) {
        runOnUiThread {
            val hub = bridgePluginHub
            val helper = nativeLocationHelper
            if (hub == null) {
                return@runOnUiThread
            }
            if (helper == null) {
                hub.completeError(
                    callbackId,
                    BridgeCodes.INTERNAL_ERROR,
                    "location helper unavailable",
                    LocationBridgePlugin.SERVICE,
                    "getOnce",
                )
                return@runOnUiThread
            }
            helper.requestSingleLocation { location ->
                if (location == null) {
                    hub.completeError(
                        callbackId,
                        BridgeCodes.PERMISSION_DENIED,
                        "location failed",
                        LocationBridgePlugin.SERVICE,
                        "getOnce",
                    )
                } else {
                    hub.completeSuccess(
                        callbackId,
                        WebViewHostInfo.buildLocation(
                            location.latitude,
                            location.longitude,
                            location.accuracy,
                        ),
                        LocationBridgePlugin.SERVICE,
                        "getOnce",
                    )
                }
            }
        }
    }

    override fun evaluateJavascript(script: String) {
        val js = if (script.startsWith("javascript:")) {
            script.substring("javascript:".length)
        } else {
            script
        }
        binding.webView.post {
            binding.webView.evaluateJavascript(js, null)
        }
    }

    override fun closeWebView() {
        runOnUiThread { finish() }
    }

    override fun showBridgeToast(message: String?) {
        if (message.isNullOrEmpty()) {
            return
        }
        runOnUiThread { showToast(message) }
    }

    override fun setWebTitle(title: String?) {
        runOnUiThread {
            if (!webViewConfig.hasToolbar) {
                return@runOnUiThread
            }
            toolbarBind?.toolbarConfig?.setTitle(title)
        }
    }

    /**
     * H5 {@code User.goLogin} / {@code User.requestLogin}。
     */
    override fun onAuthRequired(callbackId: String?, reason: String?) {
        runOnUiThread {
            val service = errorService
            val hub = bridgePluginHub
            if (service == null) {
                showToast("未配置 ErrorService，无法跳转登录")
                if (!callbackId.isNullOrEmpty() && hub != null) {
                    hub.completeError(
                        callbackId,
                        BridgeCodes.INTERNAL_ERROR,
                        "ErrorService missing",
                        UserBridgePlugin.SERVICE,
                        "requestLogin",
                    )
                }
                return@runOnUiThread
            }
            if (service.isLogin) {
                if (!callbackId.isNullOrEmpty()) {
                    bridgeCoordinator?.dispatchLoginSuccess(callbackId, service.token)
                }
                return@runOnUiThread
            }
            mViewModel.pendingLoginCallbackId = callbackId?.takeIf { it.isNotEmpty() }
            val loginBundle = if (reason.isNullOrEmpty()) {
                null
            } else {
                Bundle().apply { putString(EXTRA_LOGIN_REASON, reason) }
            }
            val launcher = authManager?.loginLauncher
            if (launcher != null) {
                if (loginBundle == null) {
                    service.toLogin(this, launcher)
                } else {
                    service.toLogin(this, loginBundle, launcher)
                }
            } else if (loginBundle == null) {
                service.toLogin(this)
            } else {
                service.toLogin(this, loginBundle)
            }
        }
    }

    override fun isBridgeLoggedIn(): Boolean = errorService?.isLogin == true

    override fun getBridgeToken(): String? = errorService?.token

    override fun getBridgeRefreshToken(): String? {
        return WebViewHostInfo.resolveRefreshToken()
            ?: errorService?.refreshToken
    }

    override fun onAuthSuccess(data: Bundle?) {
        super.onAuthSuccess(data)
        val callbackId = mViewModel.pendingLoginCallbackId
        mViewModel.pendingLoginCallbackId = null
        if (!callbackId.isNullOrEmpty()) {
            bridgeCoordinator?.dispatchLoginSuccess(callbackId, errorService?.token)
        }
    }

    override fun onAuthFail(resultCode: Int, data: Bundle?) {
        super.onAuthFail(resultCode, data)
        val callbackId = mViewModel.pendingLoginCallbackId
        mViewModel.pendingLoginCallbackId = null
        if (!callbackId.isNullOrEmpty()) {
            bridgeCoordinator?.dispatchLoginFail(callbackId)
        }
    }

    override fun copyTextToClipboard(text: String?) {
        if (text.isNullOrEmpty()) {
            return
        }
        runOnUiThread {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard == null) {
                showToast("复制失败")
                return@runOnUiThread
            }
            clipboard.setPrimaryClip(ClipData.newPlainText("webview", text))
            showToast("复制成功")
        }
    }

    override fun openExternalUrl(url: String?) {
        runOnUiThread {
            if (url.isNullOrEmpty() || !WebViewLocalUrlResolver.isNetworkUrl(url)) {
                showToast("无效的外链地址")
                return@runOnUiThread
            }
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }
    }

    override fun vibrateDevice(durationMs: Long) {
        runOnUiThread {
            val ms = durationMs.coerceIn(1L, 1000L)
            val vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
                    as? android.os.VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) {
                return@runOnUiThread
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    android.os.VibrationEffect.createOneShot(
                        ms,
                        android.os.VibrationEffect.DEFAULT_AMPLITUDE,
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        }
    }

    override fun openAppSettings() {
        runOnUiThread {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        }
    }

    override fun shareText(text: String?, title: String?) {
        runOnUiThread {
            if (text.isNullOrEmpty()) {
                showToast("分享内容为空")
                return@runOnUiThread
            }
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                if (!title.isNullOrEmpty()) {
                    putExtra(Intent.EXTRA_SUBJECT, title)
                }
            }
            startActivity(Intent.createChooser(send, title ?: "分享"))
        }
    }

    /**
     * 原生侧发现登录失效时调用，通知 H5。
     */
    protected open fun notifyAuthExpiredToJs(message: String?) {
        bridgeCoordinator?.notifyAuthExpired(message)
    }

    // endregion

    companion object {
        /** @see WebViewMenuCoordinator.WEB_MENU_REFRESH */
        const val WEB_MENU_REFRESH: Int = WebViewMenuCoordinator.WEB_MENU_REFRESH

        /** @see WebViewMenuCoordinator.WEB_MENU_OPEN_BROWSER */
        const val WEB_MENU_OPEN_BROWSER: Int = WebViewMenuCoordinator.WEB_MENU_OPEN_BROWSER

        /** @see WebViewMenuCoordinator.WEB_MENU_COPY_LINK */
        const val WEB_MENU_COPY_LINK: Int = WebViewMenuCoordinator.WEB_MENU_COPY_LINK

        /** @see WebViewMenuCoordinator.WEB_MENU_SHARE */
        const val WEB_MENU_SHARE: Int = WebViewMenuCoordinator.WEB_MENU_SHARE

        /** 传给 ErrorService.toLogin 的 Bundle：登录原因（来自 H5） */
        const val EXTRA_LOGIN_REASON: String = "webview_login_reason"
    }
}
