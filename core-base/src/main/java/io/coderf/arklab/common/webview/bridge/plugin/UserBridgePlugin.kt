package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgeCodes
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import io.coderf.arklab.common.webview.bridge.info.WebViewHostInfo
import org.json.JSONObject

/**
 * 内置插件 {@code User}：登录态与用户画像。
 *
 * <ul>
 *   <li>{@code getInfo} — SPI 用户 JSON</li>
 *   <li>{@code isLogin} / {@code getToken} / {@code getRefreshToken}</li>
 *   <li>{@code goLogin} — 跳转登录，无 onResult（args.reason 可选）</li>
 *   <li>{@code requestLogin} — 须传 callbackId，结束后 onResult</li>
 * </ul>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class UserBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        val host = callbackContext.getHost()
        when (action) {
            "getInfo" -> {
                callbackContext.success(WebViewHostInfo.buildUserInfo())
                return true
            }
            "isLogin" -> {
                callbackContext.success(JSONObject().put("loggedIn", host.isBridgeLoggedIn()))
                return true
            }
            "getToken" -> {
                callbackContext.success(
                    JSONObject().put("token", host.getBridgeToken().orEmpty()),
                )
                return true
            }
            "getRefreshToken" -> {
                callbackContext.success(
                    JSONObject().put("refreshToken", host.getBridgeRefreshToken().orEmpty()),
                )
                return true
            }
            "goLogin" -> {
                host.onAuthRequired(null, optReason(args))
                callbackContext.success()
                return true
            }
            "requestLogin" -> {
                if (!callbackContext.hasCallbackId()) {
                    callbackContext.error(BridgeCodes.INVALID_ARGS, "callbackId required")
                    return true
                }
                callbackContext.setPending()
                host.onAuthRequired(callbackContext.callbackId, optReason(args))
                return true
            }
            else -> return false
        }
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "User"

        private fun optReason(args: JSONObject): String? {
            if (!args.has("reason") || args.isNull("reason")) {
                return null
            }
            return args.optString("reason").takeIf { it.isNotEmpty() }
        }
    }
}
