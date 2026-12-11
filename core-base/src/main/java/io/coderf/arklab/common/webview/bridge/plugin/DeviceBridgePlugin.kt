package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgeCodes
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import io.coderf.arklab.common.webview.bridge.info.WebViewHostInfo
import org.json.JSONObject

/**
 * 内置插件 {@code Device}：设备信息、安全区、震动。
 *
 * <ul>
 *   <li>{@code getInfo} — 机型 / sdk / 屏幕</li>
 *   <li>{@code getSafeArea} — 状态栏 / 导航栏高度等</li>
 *   <li>{@code vibrate} — args: {@code durationMs} 或 {@code ms}</li>
 * </ul>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class DeviceBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        val host = callbackContext.getHost()
        when (action) {
            "getInfo" -> {
                callbackContext.success(WebViewHostInfo.buildDeviceInfo(host.getBridgeContext()))
                return true
            }
            "getSafeArea" -> {
                callbackContext.success(WebViewHostInfo.buildSafeArea(host.getBridgeContext()))
                return true
            }
            "vibrate" -> {
                val ms = when {
                    args.has("durationMs") -> args.optLong("durationMs", 40L)
                    args.has("ms") -> args.optLong("ms", 40L)
                    else -> 40L
                }
                if (ms <= 0L) {
                    callbackContext.error(BridgeCodes.INVALID_ARGS, "durationMs must be > 0")
                    return true
                }
                host.vibrateDevice(ms)
                callbackContext.success()
                return true
            }
            else -> return false
        }
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "Device"
    }
}
