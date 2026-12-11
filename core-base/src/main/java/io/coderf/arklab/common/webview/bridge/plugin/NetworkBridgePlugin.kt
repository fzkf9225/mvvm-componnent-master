package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import io.coderf.arklab.common.webview.bridge.info.WebViewHostInfo
import org.json.JSONObject

/**
 * 内置插件 {@code Network}：网络状态。
 *
 * <p>H5：{@code execute('Network', 'getInfo', '', '{}')} →
 * data: {@code available}/{@code type}/{@code validated}</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class NetworkBridgePlugin : BridgePlugin {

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
            WebViewHostInfo.buildNetworkInfo(callbackContext.getHost().getBridgeContext()),
        )
        return true
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "Network"
    }
}
