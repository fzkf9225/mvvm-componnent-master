package io.coderf.arklab.webview.bridge.plugin

import io.coderf.arklab.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.webview.bridge.BridgeCodes
import io.coderf.arklab.webview.bridge.BridgePlugin
import org.json.JSONObject

/**
 * 未接入扫码能力时的 Scan 占位插件。
 *
 * H5 调用 `Scan.start` 时返回明确错误，避免 unknown service。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
class UnavailableScanBridgePlugin : BridgePlugin {

    override fun serviceName(): String = ScanBridgePlugin.SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        if (action != "start") {
            return false
        }
        callbackContext.error(BridgeCodes.INTERNAL_ERROR, "scan module not installed")
        return true
    }
}
