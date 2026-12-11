package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import io.coderf.arklab.common.webview.bridge.info.WebViewHostInfo
import org.json.JSONObject

/**
 * 内置插件 {@code App}：应用 / 框架信息。
 *
 * <p>H5：{@code ArkWebView.execute('App', 'getInfo', '', '{}')}</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class AppBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        if (action != "getInfo") {
            return false
        }
        callbackContext.success(
            WebViewHostInfo.buildAppInfo(callbackContext.getHost().getBridgeContext()),
        )
        return true
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "App"
    }
}
