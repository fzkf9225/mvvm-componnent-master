package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgeCodes
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import org.json.JSONObject

/**
 * 内置插件 {@code Location}：单次定位与持续 watch（keepCallback）。
 *
 * <ul>
 *   <li>{@code getOnce}：一次性结果，keepCallback=false</li>
 *   <li>{@code watch}：持续推送，每次 keepCallback=true；须 [clearWatch] 结束</li>
 *   <li>{@code clearWatch}：停止硬件并结束对应 callback</li>
 * </ul>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/11 14:45
 * @updated 2026/12/14 09:50
 */
class LocationBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        return when (action) {
            "getOnce" -> {
                val callbackId = callbackContext.callbackId
                if (callbackId.isNullOrEmpty()) {
                    callbackContext.error(BridgeCodes.INVALID_ARGS, "callbackId required")
                    return true
                }
                callbackContext.setPending()
                callbackContext.getHost().requestSingleLocation(callbackId)
                true
            }
            "watch" -> {
                val callbackId = callbackContext.callbackId
                if (callbackId.isNullOrEmpty()) {
                    callbackContext.error(BridgeCodes.INVALID_ARGS, "callbackId required")
                    return true
                }
                val minTimeMs = args.optLong("minTimeMs", 0L)
                val minDistanceM = args.optDouble("minDistanceM", -1.0).toFloat()
                callbackContext.setPending()
                callbackContext.getHost().requestLocationWatch(callbackId, minTimeMs, minDistanceM)
                true
            }
            "clearWatch" -> {
                val watchId = args.optString("callbackId", "").takeIf { it.isNotEmpty() }
                callbackContext.getHost().clearLocationWatch(watchId)
                if (!callbackContext.isFinished) {
                    callbackContext.success(JSONObject().put("cleared", true))
                }
                true
            }
            else -> false
        }
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "Location"
    }
}
