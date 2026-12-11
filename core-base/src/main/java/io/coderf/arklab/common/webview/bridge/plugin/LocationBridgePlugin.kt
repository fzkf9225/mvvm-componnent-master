package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgeCodes
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import org.json.JSONObject

/**
 * 内置插件 {@code Location}：单次定位。
 *
 * <p>H5：{@code execute('Location', 'getOnce', callbackId, '{}')}，
 * 成功 data: latitude / longitude / accuracy。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class LocationBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        if (action != "getOnce") {
            return false
        }
        val callbackId = callbackContext.callbackId
        if (callbackId.isNullOrEmpty()) {
            callbackContext.error(BridgeCodes.INVALID_ARGS, "callbackId required")
            return true
        }
        callbackContext.setPending()
        callbackContext.getHost().requestSingleLocation(callbackId)
        return true
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "Location"
    }
}
