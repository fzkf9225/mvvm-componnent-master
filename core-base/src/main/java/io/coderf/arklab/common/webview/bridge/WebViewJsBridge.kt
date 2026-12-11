package io.coderf.arklab.common.webview.bridge

import android.webkit.JavascriptInterface
import android.webkit.WebView
import io.coderf.arklab.common.utils.log.LogUtil

/**
 * H5↔Native 唯一注入入口，仅暴露 [execute] / [ping]。
 * <p>注入到 WebView 的全局对象名由 [io.coderf.arklab.common.webview.WebViewConfig.jsBridgeName] 配置，
 * 默认 [DEFAULT_BRIDGE_NAME]（{@code ArkWebView}）。</p>
 *
 * <h3>H5 调用</h3>
 * <pre>
 * // 全局名与 WebViewConfig.jsBridgeName 一致，默认 ArkWebView
 * ArkWebView.execute('App', 'getInfo', '', '{}');
 * ArkWebView.execute('User', 'requestLogin', 'cb-1', '{"reason":"token_expired"}');
 * window.__arkBridge = {
 *   onResult: function(callbackId, response) { if (response.code === '200') { ... } },
 *   onEvent: function(event, data) { ... }
 * };
 * </pre>
 *
 * <h3>扩展</h3>
 * 业务插件经 [BridgePluginHub.register] 或 Activity {@code registerBridgePlugins} 注册，
 * 勿在本类堆积扁平 {@code @JavascriptInterface}。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
open class WebViewJsBridge(
    private val webView: WebView,
    /** 插件分发中心，宿主可 [getPluginHub] 做 complete */
    private val pluginHub: BridgePluginHub,
) {

    /** 供子类 Bridge 访问 WebView。 */
    protected fun getWebView(): WebView = webView

    /** 供宿主完成异步调用、派发事件。 */
    fun getPluginHub(): BridgePluginHub = pluginHub

    /**
     * 统一入口：service + action + 可选 callbackId + argsJson。
     *
     * @param service    插件名，不可空
     * @param action     动作名，不可空
     * @param callbackId 异步配对 id；同步可传 {@code ""} 或 null
     * @param argsJson   JSON 对象字符串，无参传 {@code "{}"} 或 null
     * @return Bridge 信封 JSON（同步结果或 pending）
     */
    @JavascriptInterface
    fun execute(
        service: String?,
        action: String?,
        callbackId: String?,
        argsJson: String?,
    ): String {
        LogUtil.logger(TAG, "execute $service.$action callbackId=$callbackId args=${truncateArgs(argsJson)}")
        return pluginHub.dispatch(service, action, callbackId, argsJson).toJsonString()
    }

    /**
     * 探活，返回 {@code code=200, data="pong"}。
     */
    @JavascriptInterface
    fun ping(): String = BridgeResponse.ok("pong").toJsonString()

    /**
     * 在 onPageFinished 后调用，确保 {@code __arkBridge.onResult / onEvent} 容器存在。
     */
    fun ensureCallbacksInitialized() {
        webView.post {
            webView.evaluateJavascript(INIT_CALLBACK_SCRIPT, null)
        }
    }

    companion object {
        /**
         * 默认注入名（H5 全局对象）。实际名称以 [io.coderf.arklab.common.webview.WebViewConfig.jsBridgeName] 为准。
         */
        const val DEFAULT_BRIDGE_NAME: String = "ArkWebView"

        private const val TAG = "WebViewJsBridge"
        private const val ARGS_LOG_MAX = 200

        /** 日志用截断，避免超长/敏感 args 刷屏。 */
        private fun truncateArgs(argsJson: String?): String {
            if (argsJson.isNullOrBlank()) {
                return "{}"
            }
            return if (argsJson.length <= ARGS_LOG_MAX) {
                argsJson
            } else {
                argsJson.take(ARGS_LOG_MAX) + "…"
            }
        }

        /**
         * 页面注入脚本：初始化 {@code window.__arkBridge} 回调容器。
         */
        const val INIT_CALLBACK_SCRIPT: String =
            "window.__arkBridge=window.__arkBridge||{};" +
                "if(typeof window.__arkBridge.onResult!=='function'){" +
                "window.__arkBridge.onResult=function(){};}" +
                "if(typeof window.__arkBridge.onEvent!=='function'){" +
                "window.__arkBridge.onEvent=function(){};}"
    }
}
