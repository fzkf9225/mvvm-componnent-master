package io.coderf.arklab.webview.bridge

import android.webkit.WebView
import io.coderf.arklab.webview.bridge.plugin.BuiltinBridgePlugins
import io.coderf.arklab.webview.bridge.plugin.ScanBridgePlugin
import io.coderf.arklab.webview.bridge.plugin.UnavailableScanBridgePlugin
import io.coderf.arklab.webview.bridge.plugin.UserBridgePlugin
import org.json.JSONObject

/**
 * WebView JSBridge 接线协调：创建 Hub、注入/卸载、扫码/登录结果回传、事件派发。
 * <p>不持有 Activity UI；[BridgeHost] 由 Activity 实现。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 16:25
 */
class WebViewBridgeCoordinator(
    private val host: BridgeHost,
) {

    /** 插件中心，注入后非空 */
    var pluginHub: BridgePluginHub? = null
        private set

    /** 已注入的 Bridge 实例 */
    var jsBridge: WebViewJsBridge? = null
        private set

    /** addJavascriptInterface 使用的名称 */
    var injectedName: String? = null
        private set

    /**
     * 创建并注入 Bridge。
     *
     * @param webView        目标 WebView
     * @param bridgeName     注入全局名
     * @param registerExtras 业务追加插件（在内置插件之后）
     */
    fun attach(
        webView: WebView,
        bridgeName: String,
        registerExtras: (BridgePluginHub) -> Unit,
    ): WebViewJsBridge {
        val hub = BridgePluginHub(host)
        BuiltinBridgePlugins.registerDefaults(hub)
        registerExtras(hub)
        if (hub.find(ScanBridgePlugin.SERVICE) == null) {
            if (io.coderf.arklab.common.api.CapabilityRegistry.qrScanBridgeLauncher() != null) {
                hub.register(ScanBridgePlugin())
            } else {
                hub.register(UnavailableScanBridgePlugin())
            }
        }
        pluginHub = hub
        val bridge = WebViewJsBridge(webView, hub)
        jsBridge = bridge
        injectedName = bridgeName
        webView.addJavascriptInterface(bridge, bridgeName)
        return bridge
    }

    /**
     * 移除注入并清空引用。
     */
    fun detach(webView: WebView) {
        val name = injectedName
        if (jsBridge != null && !name.isNullOrEmpty()) {
            webView.removeJavascriptInterface(name)
        }
        jsBridge = null
        pluginHub = null
        injectedName = null
    }

    /** 页面加载完成后初始化 H5 回调容器。 */
    fun ensureCallbacksInitialized() {
        jsBridge?.ensureCallbacksInitialized()
    }

    /**
     * 扫码 ActivityResult 回传。
     *
     * @param callbackId pending Scan callbackId
     * @param text       扫码文本，空视为取消
     */
    fun dispatchScanResult(callbackId: String, text: String) {
        val hub = pluginHub ?: return
        if (text.isEmpty()) {
            hub.completeError(
                callbackId,
                BridgeCodes.CANCELLED,
                "cancelled",
                ScanBridgePlugin.SERVICE,
                "start",
            )
        } else {
            hub.completeSuccess(
                callbackId,
                JSONObject().put("text", text),
                ScanBridgePlugin.SERVICE,
                "start",
            )
        }
    }

    /** 登录成功回传。 */
    fun dispatchLoginSuccess(callbackId: String, token: String?) {
        val payload = JSONObject()
            .put("loggedIn", true)
            .put("token", token.orEmpty())
        pluginHub?.completeSuccess(
            callbackId,
            payload,
            UserBridgePlugin.SERVICE,
            "requestLogin",
        )
    }

    /** 登录失败 / 取消回传。 */
    fun dispatchLoginFail(callbackId: String) {
        pluginHub?.completeError(
            callbackId,
            BridgeCodes.CANCELLED,
            "login failed",
            UserBridgePlugin.SERVICE,
            "requestLogin",
        )
    }

    /** 原生通知 H5 登录失效。 */
    fun notifyAuthExpired(message: String?) {
        val data = JSONObject().put("message", message.orEmpty())
        pluginHub?.notifyEvent("authExpired", data)
    }
}
