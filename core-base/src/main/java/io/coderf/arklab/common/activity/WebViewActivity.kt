package io.coderf.arklab.common.activity

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.view.KeyEvent
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import com.google.android.material.appbar.MaterialToolbar
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.BaseActivity
import io.coderf.arklab.common.bean.base.ToolbarConfig
import io.coderf.arklab.common.databinding.WebViewBinding
import io.coderf.arklab.common.helper.CordovaDialogsHelper
import io.coderf.arklab.common.helper.WebViewLocalUrlResolver
import io.coderf.arklab.common.helper.WebViewNativeLocationHelper
import io.coderf.arklab.common.qrcode.scan.QrScanConfig
import io.coderf.arklab.common.qrcode.scan.QrScanHelper
import io.coderf.arklab.common.utils.common.ConfigurableWebViewClient
import io.coderf.arklab.common.utils.common.NativeWebChromeClient
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import io.coderf.arklab.common.webview.WebViewBridgeCallback
import io.coderf.arklab.common.webview.WebViewConfig
import io.coderf.arklab.common.webview.WebViewJsBridge
import io.coderf.arklab.common.webview.WebViewMenuAction
import io.coderf.arklab.common.widget.dialog.WebViewActionSheetDialog

/**
 * 通用 WebView 容器（仅依赖 common 模块，无 core-media / core-gnss）。
 *
 * <p>能力：网络 / assets / 沙盒 / 下载目录；JS 对话框；原生文件选择与拍照；
 * 原生单次定位与扫码 JSBridge。</p>
 *
 * <p>需要 MediaHelper 增强请使用 core-form 的 UiWebViewActivity。
 * 启动请用 [io.coderf.arklab.common.webview.WebViewHelper] + [WebViewConfig]。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/9/1 22:51
 * @updated 2026/12/4 15:20
 */
@AndroidEntryPoint
open class WebViewActivity : BaseActivity<EmptyViewModel, WebViewBinding>(), WebViewBridgeCallback {

    protected var url: String? = null
    protected var urlType: Int = 0
    protected var hasToolbar: Boolean = true
    protected var hasMenu: Boolean = true
    protected var domain: String? = null
    protected var enableJsBridge: Boolean = true

    protected lateinit var dialogsHelper: CordovaDialogsHelper
    protected var nativeWebChromeClient: NativeWebChromeClient? = null
    protected var nativeLocationHelper: WebViewNativeLocationHelper? = null
    protected var jsBridge: WebViewJsBridge? = null
    private var scanLauncher: ActivityResultLauncher<ScanOptions>? = null

    override fun getLayoutId(): Int = R.layout.web_view

    override fun hasToolBar(): Boolean {
        hasToolbar = WebViewConfig.fromIntent(intent).hasToolbar
        return hasToolbar
    }

    override fun setTitleBar(): String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun initView(savedInstanceState: Bundle?) {
        dialogsHelper = CordovaDialogsHelper(this)
        nativeLocationHelper = createLocationHelper()
        nativeWebChromeClient = createWebChromeClient()
        binding.webView.webChromeClient = nativeWebChromeClient

        scanLauncher = registerForActivityResult(ScanContract()) { result ->
            val bridge = jsBridge ?: return@registerForActivityResult
            bridge.dispatchScanResult(result.contents.orEmpty())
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
        val toolbar: MaterialToolbar = getToolbar() ?: return null
        val titleView = ToolbarConfig.findToolbarTitleView(toolbar)
        if (titleView != null) {
            return titleView
        }
        val current = toolbar.title
        toolbar.title = current ?: ""
        return ToolbarConfig.findToolbarTitleView(toolbar)
    }

    override fun initData(bundle: Bundle) {
        val config = WebViewConfig.fromBundle(bundle)
        urlType = config.urlType
        url = config.loadUrl
        hasMenu = config.hasMenu
        domain = config.domain
        enableJsBridge = config.enableJsBridge

        if (hasToolbar) {
            toolbarBind?.toolbarConfig?.setTitle(config.title)
        }
        if (hasToolbar && hasMenu) {
            inflateToolbarMenu(R.menu.menu_browser) { item ->
                if (item.itemId == R.id.toolbar_web_menu) {
                    showWebViewActionSheet()
                    true
                } else {
                    false
                }
            }
        }

        val loadUrl = url
        if (loadUrl.isNullOrEmpty()) {
            showToast("目标地址不存在！")
            return
        }

        binding.webView.setUrlType(urlType)
        val domainValue = domain
        if (!domainValue.isNullOrEmpty()) {
            binding.webView.setDomain(domainValue)
        }

        binding.webView.setOnPageLoadListener(object : ConfigurableWebViewClient.OnPageLoadListener {
            override fun onPageStarted(pageUrl: String) = Unit

            override fun onPageFinished(pageUrl: String) {
                jsBridge?.ensureCallbacksInitialized()
            }

            override fun onMainFrameError(errorCode: Int, description: String) {
                showToast(describeLoadError(errorCode, description))
            }

            override fun onSslError(error: SslError) {
                showToast("SSL 证书校验失败")
            }
        })

        if (enableJsBridge) {
            val bridge = WebViewJsBridge(binding.webView, this)
            jsBridge = bridge
            binding.webView.addJavascriptInterface(bridge, WebViewJsBridge.BRIDGE_NAME)
        }

        binding.webView.loadConfiguredUrl(loadUrl)
    }

    /**
     * 展示微信风格底部操作面板。子类可覆盖 [buildWebViewMenuActions] 增删菜单项。
     */
    protected open fun showWebViewActionSheet() {
        val actions = buildWebViewMenuActions()
        if (actions.isEmpty()) {
            return
        }
        val hint = getString(R.string.webview_sheet_provider, resolveWebViewProviderLabel())
        WebViewActionSheetDialog(this, hint, actions, ::onWebViewMenuActionSelected).show()
    }

    /**
     * 构建底部菜单项，子类可 super 后追加或完全重写。
     */
    protected open fun buildWebViewMenuActions(): List<WebViewMenuAction> {
        return listOf(
            WebViewMenuAction(
                WEB_MENU_OPEN_BROWSER,
                R.drawable.ic_webview_action_browser,
                getString(R.string.webview_action_open_browser),
            ),
            WebViewMenuAction(
                WEB_MENU_COPY_LINK,
                R.drawable.ic_webview_action_copy,
                getString(R.string.webview_action_copy_link),
            ),
        )
    }

    /**
     * 底部菜单点击，默认处理内置项；子类可先处理自定义 id 再 super。
     */
    protected open fun onWebViewMenuActionSelected(action: WebViewMenuAction) {
        if (url.isNullOrEmpty()) {
            showToast("目标地址为空！")
            return
        }
        when (action.id) {
            WEB_MENU_OPEN_BROWSER -> openInBrowser()
            WEB_MENU_COPY_LINK -> copyUrlToClipboard()
        }
    }

    /**
     * 面板顶部「此网页由 xxx 提供」中的 xxx。
     */
    protected open fun resolveWebViewProviderLabel(): String {
        val currentUrl = url
        if (WebViewLocalUrlResolver.isNetworkUrl(currentUrl)) {
            try {
                val host = Uri.parse(currentUrl).host
                if (!host.isNullOrEmpty()) {
                    return host
                }
            } catch (_: Exception) {
                // fall through
            }
            return currentUrl.orEmpty()
        }
        val domainValue = domain
        if (!domainValue.isNullOrEmpty()) {
            return domainValue
        }
        return getString(R.string.webview_sheet_local_provider)
    }

    private fun openInBrowser() {
        val currentUrl = url
        if (currentUrl.isNullOrEmpty()) {
            showToast("目标地址为空！")
            return
        }
        val openUrl = if (WebViewLocalUrlResolver.isNetworkUrl(currentUrl)) {
            currentUrl
        } else {
            WebViewLocalUrlResolver.resolveLoadUrl(
                this,
                binding.webView.domain,
                urlType,
                currentUrl,
            )
        }
        if (!WebViewLocalUrlResolver.isNetworkUrl(openUrl)) {
            showToast("本地页面无法在浏览器中打开")
            return
        }
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openUrl)))
    }

    private fun copyUrlToClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard == null) {
            showToast("复制失败")
            return
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("网页链接", url.orEmpty()))
        showToast("复制成功")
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
        if (jsBridge != null) {
            binding.webView.removeJavascriptInterface(WebViewJsBridge.BRIDGE_NAME)
        }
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

    // region WebViewBridgeCallback

    override fun startQrScan() {
        val launcher = scanLauncher ?: return
        // H5 只要扫码文本，页内勿再开 WebView，避免嵌套
        launcher.launch(
            QrScanHelper.buildScanOptions(
                QrScanConfig.defaults().setHandleResultInPage(false),
            ),
        )
    }

    override fun requestSingleLocation(requestId: String) {
        val helper = nativeLocationHelper
        if (helper == null) {
            dispatchLocationToJs(requestId, null)
            return
        }
        helper.requestSingleLocation { location ->
            dispatchLocationToJs(requestId, location)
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

    protected open fun dispatchLocationToJs(requestId: String, location: Location?) {
        val bridge = jsBridge ?: return
        val json = if (location == null) {
            null
        } else {
            WebViewJsBridge.buildLocationJson(
                location.latitude,
                location.longitude,
                location.accuracy,
            )
        }
        bridge.dispatchLocationResult(requestId, json)
    }

    // endregion

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (binding.webView.canGoBack()) {
                binding.webView.goBack()
                return true
            }
            finish()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    companion object {
        /** 底部菜单：在系统浏览器中打开 */
        const val WEB_MENU_OPEN_BROWSER: Int = 1

        /** 底部菜单：复制链接 */
        const val WEB_MENU_COPY_LINK: Int = 2

        private fun describeLoadError(errorCode: Int, description: String): String {
            return when (errorCode) {
                WebViewClient.ERROR_HOST_LOOKUP ->
                    "无法解析域名，请检查网络连接或更换访问地址"
                WebViewClient.ERROR_CONNECT ->
                    "无法连接服务器，请检查网络"
                WebViewClient.ERROR_TIMEOUT ->
                    "连接超时，请稍后重试"
                else -> "页面加载失败：$description"
            }
        }
    }
}
