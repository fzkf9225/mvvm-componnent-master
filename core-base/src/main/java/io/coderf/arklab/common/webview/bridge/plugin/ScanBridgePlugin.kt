package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgeCodes
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import org.json.JSONObject

/**
 * 内置插件 {@code Scan}：扫码。
 *
 * <p>H5：{@code execute('Scan', 'start', callbackId, '{}')}，
 * 结果 {@code onResult} → data.text；取消为 code [BridgeCodes.CANCELLED]。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class ScanBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        if (action != "start") {
            return false
        }
        if (!callbackContext.hasCallbackId()) {
            callbackContext.error(BridgeCodes.INVALID_ARGS, "callbackId required")
            return true
        }
        val callbackId = callbackContext.callbackId
        if (callbackId.isNullOrEmpty()) {
            callbackContext.error(BridgeCodes.INVALID_ARGS, "callbackId required")
            return true
        }
        callbackContext.setPending()
        callbackContext.getHost().startQrScan(callbackId)
        return true
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "Scan"
    }
}
