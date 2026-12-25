package io.coderf.arklab.webview.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.webview.WebViewConfig

/**
 * WebView 页屏幕 / 会话状态。
 *
 * 配置、错误页标记和 Bridge 异步 callbackId 都放在这里，Activity 从 `uiState` 读取。
 *
 * @property chrome 框架壳层
 * @property config 启动配置
 * @property originalLoadUrl 业务原始加载地址
 * @property showingBuiltinErrorPage 是否正在展示错误静态页
 * @property loadedErrorPageUrl 最近一次错误页实际 load 的 URL
 * @property pendingLoginCallbackId User.requestLogin 的 callbackId
 * @property pendingScanCallbackId Scan.start 的 callbackId
 * @property pendingWatchCallbackId Location.watch 的 callbackId
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/25 14:40
 */
data class WebViewUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val config: WebViewConfig = WebViewConfig.defaults(),
    val originalLoadUrl: String? = null,
    val showingBuiltinErrorPage: Boolean = false,
    val loadedErrorPageUrl: String? = null,
    val pendingLoginCallbackId: String? = null,
    val pendingScanCallbackId: String? = null,
    val pendingWatchCallbackId: String? = null,
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): WebViewUiState = copy(chrome = chrome)
}
