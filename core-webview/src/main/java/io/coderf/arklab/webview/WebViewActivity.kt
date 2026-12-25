package io.coderf.arklab.webview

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
import androidx.core.net.toUri
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.BaseActivity
import io.coderf.arklab.common.bean.base.ToolbarConfig
import io.coderf.arklab.webview.databinding.WebViewBinding
import io.coderf.arklab.webview.helper.CordovaDialogsHelper
import io.coderf.arklab.webview.helper.WebViewLocalUrlResolver
import io.coderf.arklab.webview.helper.WebViewLocationEngine
import io.coderf.arklab.webview.helper.WebViewNativeLocationHelper
import io.coderf.arklab.common.api.CapabilityRegistry
import io.coderf.arklab.common.inter.QrScanBridgeLauncher
import io.coderf.arklab.webview.chrome.ConfigurableWebViewClient
import io.coderf.arklab.webview.chrome.NativeWebChromeClient
import io.coderf.arklab.common.utils.theme.ThemeUtils
import io.coderf.arklab.webview.bridge.BridgeCodes
import io.coderf.arklab.webview.bridge.BridgeHost
import io.coderf.arklab.webview.bridge.BridgePluginHub
import io.coderf.arklab.webview.bridge.WebViewBridgeCoordinator
import io.coderf.arklab.webview.bridge.info.WebViewHostInfo
import io.coderf.arklab.webview.bridge.plugin.LocationBridgePlugin
import io.coderf.arklab.webview.bridge.plugin.ScanBridgePlugin
import io.coderf.arklab.webview.bridge.plugin.UserBridgePlugin
import io.coderf.arklab.webview.dialog.WebViewActionSheetDialog
import io.coderf.arklab.webview.error.WebViewErrorPages
import io.coderf.arklab.webview.menu.WebViewMenuAction
import io.coderf.arklab.webview.menu.WebViewMenuCoordinator
import io.coderf.arklab.core.utils.DensityUtil
import org.json.JSONObject
import androidx.core.graphics.toColorInt
import io.coderf.arklab.common.toolbar.ToolbarConfigApplier

/**
 * 通用 WebView 容器（仅依赖 common 模块，无 core-media / core-gnss）。
 *
 * <p>能力：网络 / assets / 沙盒 / 下载目录；JS 对话框；原生文件选择与拍照；
 * Cordova 精简 Bridge；主文档失败时内置静态错误页。</p>
 *
 * <p>会话状态见 [WebViewViewModel] 的 `uiState`（配置、错误页、Bridge pending id）。
 * 页面内容由 WebView 自己绘制，因此本页不重写 `render`。Bridge / 菜单见
 * [WebViewBridgeCoordinator] / [WebViewMenuCoordinator]。</p>
 *
 * <p>文件选择走系统选择器；定位走系统定位。子类可覆盖
 * [createWebChromeClient] / [createLocationHelper] / [registerBridgePlugins]。
 * 启动请用 [io.coderf.arklab.webview.WebViewHelper] + [WebViewConfig]。</p>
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

    /** 与 [WebViewUiState.config] 同步，供子类读取 */
    protected val webViewConfig: WebViewConfig
        get() = mViewModel.pageState.config

    /** JS `alert` / `confirm` / `prompt` 原生对话框 */
    protected lateinit var dialogsHelper: CordovaDialogsHelper

    /** 文件选择、拍照、进度等 Chrome 能力；子类可 [createWebChromeClient] 替换 */
    protected var nativeWebChromeClient: NativeWebChromeClient? = null

    /** Bridge Location 引擎；默认 [WebViewNativeLocationHelper]，子类可 [createLocationHelper] 替换 */
    protected var nativeLocationHelper: WebViewLocationEngine? = null

    /** JSBridge Hub 注入、扫码/登录回传、`authExpired` 等；destroy 时 detach */
    protected var bridgeCoordinator: WebViewBridgeCoordinator? = null

    /** 底部菜单（刷新 / 浏览器 / 复制 / 分享）构建与点击 */
    protected var menuCoordinator: WebViewMenuCoordinator? = null

    /** 扫码 Bridge 会话；未接入扫码模块时为空 */
    private var scanSession: QrScanBridgeLauncher.Session? = null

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
        scanSession = CapabilityRegistry.qrScanBridgeLauncher()?.create(this)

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
     * 创建 WebChromeClient，默认 [NativeWebChromeClient]。子类可覆盖以接入 media 选图增强。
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
     * 创建定位引擎，默认 [WebViewNativeLocationHelper]。
     * 返回 null 表示不可用；GNSS 增强请返回 GpsStarter 封装实现。
     */
    protected open fun createLocationHelper(): WebViewLocationEngine? {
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

    override fun initData(bundle: Bundle?) {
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
            // inflate 后按当前 ToolbarConfig 标题色着色 more 图标（兼容后续 setToolbar）
            tintWebToolbarMenuFromConfig()
        }

        val loadUrl = config.loadUrl
        if (loadUrl.isNullOrEmpty()) {
            showToast("目标地址不存在！")
            return
        }
        mViewModel.setOriginalLoadUrl(loadUrl)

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
                if (mViewModel.pageState.showingBuiltinErrorPage) {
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
                if (mViewModel.pageState.showingBuiltinErrorPage || !config.enableHttpErrorPages) {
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
                if (BuildConfig.DEBUG || mViewModel.pageState.showingBuiltinErrorPage) {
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
        if (mViewModel.pageState.showingBuiltinErrorPage ||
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

    override fun webViewConfig(): WebViewConfig = mViewModel.pageState.config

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
        val watchId = mViewModel.pageState.pendingWatchCallbackId
        mViewModel.setPendingWatchCallbackId(null)
        if (!watchId.isNullOrEmpty()) {
            bridgeCoordinator?.pluginHub?.completeError(
                watchId,
                BridgeCodes.CANCELLED,
                "webview destroyed",
                LocationBridgePlugin.SERVICE,
                "watch",
            )
        }
        nativeLocationHelper?.cancel()
        nativeLocationHelper = null
    }

    // region BridgeHost

    override fun getBridgeContext(): Context = this

    override fun startQrScan(callbackId: String) {
        runOnUiThread {
            val session = scanSession
            if (session == null) {
                bridgeCoordinator?.pluginHub?.completeError(
                    callbackId,
                    BridgeCodes.INTERNAL_ERROR,
                    "scan module not installed",
                    ScanBridgePlugin.SERVICE,
                    "start",
                )
                return@runOnUiThread
            }
            mViewModel.setPendingScanCallbackId(callbackId)
            session.launch(
                object : QrScanBridgeLauncher.Callback {
                    override fun onSuccess(content: String) {
                        val pending = mViewModel.pageState.pendingScanCallbackId
                        mViewModel.setPendingScanCallbackId(null)
                        if (!pending.isNullOrEmpty()) {
                            bridgeCoordinator?.dispatchScanResult(pending, content)
                        }
                    }

                    override fun onCancel() {
                        val pending = mViewModel.pageState.pendingScanCallbackId
                        mViewModel.setPendingScanCallbackId(null)
                        if (!pending.isNullOrEmpty()) {
                            bridgeCoordinator?.dispatchScanResult(pending, "")
                        }
                    }

                    override fun onError(message: String) {
                        val pending = mViewModel.pageState.pendingScanCallbackId
                        mViewModel.setPendingScanCallbackId(null)
                        if (!pending.isNullOrEmpty()) {
                            bridgeCoordinator?.pluginHub?.completeError(
                                pending,
                                BridgeCodes.INTERNAL_ERROR,
                                message,
                                ScanBridgePlugin.SERVICE,
                                "start",
                            )
                        }
                    }
                },
            )
        }
    }

    override fun requestSingleLocation(callbackId: String) {
        runOnUiThread {
            val hub = bridgeCoordinator?.pluginHub ?: return@runOnUiThread
            val helper = nativeLocationHelper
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

    override fun requestLocationWatch(callbackId: String, minTimeMs: Long, minDistanceM: Float) {
        runOnUiThread {
            val hub = bridgeCoordinator?.pluginHub ?: return@runOnUiThread
            val helper = nativeLocationHelper
            if (helper == null) {
                hub.completeError(
                    callbackId,
                    BridgeCodes.INTERNAL_ERROR,
                    "location helper unavailable",
                    LocationBridgePlugin.SERVICE,
                    "watch",
                )
                return@runOnUiThread
            }
            // 新 watch 前结束旧流
            val previous = mViewModel.pageState.pendingWatchCallbackId
            if (!previous.isNullOrEmpty() && previous != callbackId) {
                helper.stopWatch()
                hub.completeError(
                    previous,
                    BridgeCodes.CANCELLED,
                    "replaced by new watch",
                    LocationBridgePlugin.SERVICE,
                    "watch",
                )
            }
            mViewModel.setPendingWatchCallbackId(callbackId)
            helper.startWatch(minTimeMs, minDistanceM, object : WebViewLocationEngine.WatchCallback {
                override fun onLocation(location: android.location.Location) {
                    if (mViewModel.pageState.pendingWatchCallbackId != callbackId) {
                        return
                    }
                    hub.completeSuccess(
                        callbackId,
                        WebViewHostInfo.buildLocation(
                            location.latitude,
                            location.longitude,
                            location.accuracy,
                        ),
                        LocationBridgePlugin.SERVICE,
                        "watch",
                        true,
                    )
                }

                override fun onFailed() {
                    if (mViewModel.pageState.pendingWatchCallbackId != callbackId) {
                        return
                    }
                    mViewModel.setPendingWatchCallbackId(null)
                    hub.completeError(
                        callbackId,
                        BridgeCodes.PERMISSION_DENIED,
                        "location watch failed",
                        LocationBridgePlugin.SERVICE,
                        "watch",
                    )
                }
            })
        }
    }

    override fun clearLocationWatch(callbackId: String?) {
        runOnUiThread {
            val hub = bridgeCoordinator?.pluginHub
            val activeId = callbackId?.takeIf { it.isNotEmpty() }
                ?: mViewModel.pageState.pendingWatchCallbackId
            nativeLocationHelper?.stopWatch()
            mViewModel.setPendingWatchCallbackId(null)
            if (!activeId.isNullOrEmpty() && hub != null && hub.hasPending(activeId)) {
                hub.completeSuccess(
                    activeId,
                    org.json.JSONObject().put("stopped", true),
                    LocationBridgePlugin.SERVICE,
                    "watch",
                    false,
                )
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
     * H5 [UiBridgePlugin] {@code setToolbar}：写入 [ToolbarConfig]，由
     * [io.coderf.arklab.common.toolbar.ToolbarConfigApplier] 动态刷新（与 ToolbarPreview Demo 同路径）。
     * <p>不支持 {@code backIconRes} / 字体资源 id；颜色支持语义 token（theme/surface/…）或 hex。</p>
     */
    override fun applyWebToolbar(options: JSONObject) {
        runOnUiThread {
            if (!webViewConfig.hasToolbar) {
                return@runOnUiThread
            }
            val config = toolbarBind?.toolbarConfig ?: return@runOnUiThread

            if (options.has("title") && !options.isNull("title")) {
                config.setTitle(options.optString("title"))
            }
            if (options.has("showBackButton")) {
                config.setShowBackButton(options.optBoolean("showBackButton", true))
            }
            if (options.has("defaultTheme")) {
                config.setDefaultTheme(options.optBoolean("defaultTheme", true))
            }
            if (options.has("titleTextSizeSp")) {
                val sp = options.optDouble("titleTextSizeSp", 0.0).toFloat()
                if (sp > 0f) {
                    config.setTitleTextSizeSp(sp)
                }
            }
            if (options.has("titleBold")) {
                config.setTitleBold(options.optBoolean("titleBold", false))
            }
            if (options.has("titleMaxLines")) {
                config.setTitleMaxLines(options.optInt("titleMaxLines", 1))
            }
            if (options.has("titleGravity")) {
                when (options.optString("titleGravity").trim().lowercase()) {
                    "start", "left" -> config.setTitleGravityStart()
                    "end", "right" -> config.setTitleGravityEnd()
                    else -> config.setTitleGravityCenter()
                }
            }
            if (options.has("titleFontFamily") && !options.isNull("titleFontFamily")) {
                config.setTitleFontFamily(options.optString("titleFontFamily"))
            }
            if (options.has("titleLetterSpacing")) {
                config.setTitleLetterSpacing(options.optDouble("titleLetterSpacing", 0.0).toFloat())
            }
            if (options.has("titleAllCaps")) {
                config.setTitleAllCaps(options.optBoolean("titleAllCaps", false))
            }
            if (options.has("elevationDp")) {
                config.setElevationDp(options.optDouble("elevationDp", -1.0).toFloat())
            }
            if (options.has("enableImmersionBar")) {
                config.setEnableImmersionBar(options.optBoolean("enableImmersionBar", false))
            }
            if (options.has("contentUnderToolbar")) {
                config.setContentUnderToolbar(options.optBoolean("contentUnderToolbar", false))
            }
            if (options.has("keepStatusBarHeight")) {
                config.setKeepStatusBarHeight(options.optBoolean("keepStatusBarHeight", false))
            }
            if (options.has("statusBarIconsLight") && !options.isNull("statusBarIconsLight")) {
                config.setStatusBarIconsLight(options.optBoolean("statusBarIconsLight"))
            }
            if (options.has("heightDp")) {
                val dp = options.optDouble("heightDp", 0.0)
                if (dp > 0) {
                    config.setHeight(DensityUtil.dp2px(this, dp.toFloat()))
                }
            }

            applyBridgeColorToConfig(options, "bgColor", useRes = { config.setBgColor(it) }, useInt = { config.setBgColorInt(it) })
            applyBridgeColorToConfig(options, "textColor", useRes = { config.setTextColor(it) }, useInt = { config.setTextColorInt(it) })
            applyBridgeColorToConfig(
                options,
                "backIconColor",
                useRes = { config.setBackIconColor(it) },
                useInt = { config.setBackIconColorInt(it) },
            )
            applyBridgeColorToConfig(
                options,
                "statusBarColor",
                useRes = { config.setStatusBarColor(it) },
                useInt = { config.setStatusBarColorInt(it) },
            )

            // 只改了背景、未给标题色：按亮度自动选 onPrimary / cardOnSurface（对齐 Preview Demo）
            if (options.has("bgColor") && !options.has("textColor")) {
                if (ThemeUtils.isColorLight(config.resolveBgColor(this))) {
                    config.setTextColor(io.coderf.arklab.common.R.color.cardOnSurface).setBackIconColor(0)
                } else {
                    config.setTextColor(io.coderf.arklab.common.R.color.onPrimary).setBackIconColor(0)
                }
            }

            applyToolbarHeight()
            applyContentUnderToolbarIfNeeded()
            // notifyChange 已触发 Applier（含菜单着色）；再 applyStatusBar
            config.applyStatusBar()
            // 若本次未触发 notify（仅状态栏等），仍确保菜单色与标题一致
            tintWebToolbarMenuFromConfig()
        }
    }

    /** 按当前 [ToolbarConfig] 标题色着色 WebView more 菜单。 */
    private fun tintWebToolbarMenuFromConfig() {
        val toolbar = toolbar ?: return
        val config = toolbarBind?.toolbarConfig ?: return
        ToolbarConfigApplier.applyMenuIconTint(
            toolbar,
            config.resolveTextColor(this),
        )
    }

    /**
     * 颜色：语义 token（theme/surface/onPrimary/onSurface）走 ColorRes；其余按 hex ColorInt。
     */
    private fun applyBridgeColorToConfig(
        options: JSONObject,
        key: String,
        useRes: (Int) -> Unit,
        useInt: (Int) -> Unit,
    ) {
        if (!options.has(key) || options.isNull(key)) {
            return
        }
        val raw = options.optString(key).trim()
        if (raw.isEmpty()) {
            return
        }
        when (raw.lowercase()) {
            "theme", "themecolor", "primary" -> useRes(io.coderf.arklab.common.R.color.themeColor)
            "surface", "cardsurface" -> useRes(io.coderf.arklab.common.R.color.cardSurface)
            "onprimary" -> useRes(io.coderf.arklab.common.R.color.onPrimary)
            "onsurface", "cardonsurface" -> useRes(io.coderf.arklab.common.R.color.cardOnSurface)
            else -> parseCssColor(raw)?.let(useInt)
        }
    }

    /**
     * H5 {@code User.goLogin} / {@code User.requestLogin}。
     */
    override fun onAuthRequired(callbackId: String?, reason: String?) {
        runOnUiThread {
            val service = errorService
            val hub = bridgeCoordinator?.pluginHub?:return@runOnUiThread
            if (service == null) {
                showToast("未配置 ErrorService，无法跳转登录")
                if (!callbackId.isNullOrEmpty()) {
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
            mViewModel.setPendingLoginCallbackId(callbackId?.takeIf { it.isNotEmpty() })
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
        val callbackId = mViewModel.pageState.pendingLoginCallbackId
        mViewModel.setPendingLoginCallbackId(null)
        if (!callbackId.isNullOrEmpty()) {
            bridgeCoordinator?.dispatchLoginSuccess(callbackId, errorService?.token)
        }
    }

    override fun onAuthFail(resultCode: Int, data: Bundle?) {
        super.onAuthFail(resultCode, data)
        val callbackId = mViewModel.pageState.pendingLoginCallbackId
        mViewModel.setPendingLoginCallbackId(null)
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
            vibrator.vibrate(
                android.os.VibrationEffect.createOneShot(
                    ms,
                    android.os.VibrationEffect.DEFAULT_AMPLITUDE,
                ),
            )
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
        /** 传给 ErrorService.toLogin 的 Bundle：登录原因（来自 H5） */
        const val EXTRA_LOGIN_REASON: String = "webview_login_reason"

        /** 解析 `#RGB` / `#RRGGBB` / `#AARRGGBB`；非法返回 null。 */
        @JvmStatic
        fun parseCssColor(raw: String?): Int? {
            if (raw.isNullOrBlank()) {
                return null
            }
            var s = raw.trim()
            if (!s.startsWith("#")) {
                s = "#$s"
            }
            return try {
                when (s.length) {
                    4 -> {
                        // #RGB -> #RRGGBB
                        val r = s[1]
                        val g = s[2]
                        val b = s[3]
                        "#$r$r$g$g$b$b".toColorInt()
                    }
                    7, 9 -> s.toColorInt()
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
