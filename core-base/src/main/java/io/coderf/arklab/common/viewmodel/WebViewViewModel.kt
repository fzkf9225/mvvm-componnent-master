package io.coderf.arklab.common.viewmodel

import android.app.Application
import android.os.Bundle
import android.webkit.WebViewClient
import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.webview.WebViewConfig
import io.coderf.arklab.common.webview.error.WebViewErrorPages
import javax.inject.Inject

/**
 * WebView 页状态 ViewModel：配置、原地址、错误页标记、Bridge 异步 pending id。
 * <p>不持有 WebView / Dialog / ActivityResult；UI 与系统能力仍由 Activity / Coordinator 处理。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 16:25
 */
@HiltViewModel
class WebViewViewModel @Inject constructor(
    application: Application,
) : BaseViewModel(application) {

    /** Intent 解析后的启动配置 */
    var config: WebViewConfig = WebViewConfig.defaults()
        private set

    /** 业务原始加载地址（与 config 分离，避免 Toolbar 重读 Intent 覆盖） */
    var originalLoadUrl: String? = null

    /** 是否正在展示错误静态页 */
    var showingBuiltinErrorPage: Boolean = false

    /** 最近一次错误页实际 load 的 URL */
    var loadedErrorPageUrl: String? = null

    /** User.requestLogin 的 callbackId */
    var pendingLoginCallbackId: String? = null

    /** Scan.start 的 callbackId */
    var pendingScanCallbackId: String? = null

    /** Location.watch 的 callbackId（keepCallback 流） */
    var pendingWatchCallbackId: String? = null

    /**
     * 从 Bundle 解析配置并写入 [config]。
     */
    fun applyBundle(bundle: Bundle): WebViewConfig {
        config = WebViewConfig.fromBundle(bundle)
        return config
    }

    /**
     * 业务原始地址：优先 [originalLoadUrl]，其次 config，最后可用 WebView 侧 fallback。
     */
    fun resolveOriginalLoadUrl(webViewFallback: String?): String? {
        return originalLoadUrl?.takeIf { it.isNotEmpty() }
            ?: config.loadUrl?.takeIf { it.isNotEmpty() }
            ?: webViewFallback?.takeIf { it.isNotEmpty() }
    }

    /** 标记进入错误页。 */
    fun markShowingErrorPage(loadedUrl: String) {
        showingBuiltinErrorPage = true
        loadedErrorPageUrl = loadedUrl
    }

    /** 离开错误页（开始加载非错误页）。 */
    fun clearErrorPageState() {
        showingBuiltinErrorPage = false
        loadedErrorPageUrl = null
    }

    /**
     * onPageStarted：若已在错误页且新 URL 不是错误页，则清标记。
     */
    fun onPageStarted(pageUrl: String) {
        if (showingBuiltinErrorPage && !isLoadedErrorPage(pageUrl)) {
            clearErrorPageState()
        }
    }

    /** 当前 URL 是否为正在展示的（内置或自定义）错误页。 */
    fun isLoadedErrorPage(pageUrl: String?): Boolean {
        if (pageUrl.isNullOrEmpty()) {
            return false
        }
        if (WebViewErrorPages.isBuiltinErrorAssetUrl(pageUrl)) {
            return true
        }
        val loaded = loadedErrorPageUrl ?: return false
        return pageUrl == loaded || pageUrl.startsWith(loaded)
    }

    /**
     * 网络层加载失败文案（未启用静态错误页时 Toast）。
     */
    fun describeLoadError(errorCode: Int, description: String): String {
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
