package io.coderf.arklab.webview

import android.os.Bundle
import android.webkit.WebViewClient
import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.webview.error.WebViewErrorPages
import io.coderf.arklab.webview.state.WebViewUiState
import javax.inject.Inject

/**
 * WebView 页 ViewModel：配置、错误页标记、Bridge pending id 都写入 [WebViewUiState]。
 *
 * 不持有 WebView / Dialog / ActivityResult；UI 与系统能力仍由 Activity / Coordinator 处理。
 *
 * @author fz
 * @version 2.1
 * @since 1.0
 * @created 2026/12/11 16:25
 * @updated 2026/12/25
 */
@HiltViewModel
class WebViewViewModel @Inject constructor() : BaseViewModel<WebViewUiState>(WebViewUiState()) {

    /** 当前屏幕状态快照，供 Activity / Coordinator 读取。 */
    val pageState: WebViewUiState
        get() = uiState.value

    /**
     * 从 Bundle 解析配置并写入 uiState。
     *
     * @return 解析后的配置
     */
    fun applyBundle(bundle: Bundle?): WebViewConfig {
        val config = WebViewConfig.fromBundle(bundle)
        updateState { it.copy(config = config) }
        return config
    }

    /** 写入业务原始加载地址。 */
    fun setOriginalLoadUrl(url: String?) {
        updateState { it.copy(originalLoadUrl = url) }
    }

    /**
     * 业务原始地址：优先 originalLoadUrl，其次 config，最后可用 WebView 侧 fallback。
     */
    fun resolveOriginalLoadUrl(webViewFallback: String?): String? {
        val state = pageState
        return state.originalLoadUrl?.takeIf { it.isNotEmpty() }
            ?: state.config.loadUrl?.takeIf { it.isNotEmpty() }
            ?: webViewFallback?.takeIf { it.isNotEmpty() }
    }

    /** 标记进入错误页。 */
    fun markShowingErrorPage(loadedUrl: String) {
        updateState { it.copy(showingBuiltinErrorPage = true, loadedErrorPageUrl = loadedUrl) }
    }

    /** 离开错误页（开始加载非错误页）。 */
    fun clearErrorPageState() {
        updateState { it.copy(showingBuiltinErrorPage = false, loadedErrorPageUrl = null) }
    }

    /**
     * onPageStarted：若已在错误页且新 URL 不是错误页，则清标记。
     */
    fun onPageStarted(pageUrl: String) {
        if (pageState.showingBuiltinErrorPage && !isLoadedErrorPage(pageUrl)) {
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
        val loaded = pageState.loadedErrorPageUrl ?: return false
        return pageUrl == loaded || pageUrl.startsWith(loaded)
    }

    /** 写入登录 Bridge pending callbackId。 */
    fun setPendingLoginCallbackId(callbackId: String?) {
        updateState { it.copy(pendingLoginCallbackId = callbackId) }
    }

    /** 写入扫码 Bridge pending callbackId。 */
    fun setPendingScanCallbackId(callbackId: String?) {
        updateState { it.copy(pendingScanCallbackId = callbackId) }
    }

    /** 写入定位 watch pending callbackId。 */
    fun setPendingWatchCallbackId(callbackId: String?) {
        updateState { it.copy(pendingWatchCallbackId = callbackId) }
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
