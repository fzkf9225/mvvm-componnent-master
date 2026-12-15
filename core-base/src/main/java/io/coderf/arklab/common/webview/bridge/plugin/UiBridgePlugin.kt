package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgeCodes
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import org.json.JSONObject

/**
 * 内置插件 {@code UI}：页面壳与系统能力。
 *
 * <ul>
 *   <li>{@code toast} — message / text</li>
 *   <li>{@code setTitle} — title</li>
 *   <li>{@code setToolbar} — 批量更新 Toolbar（不含返回图标 drawable）</li>
 *   <li>{@code close} / {@code copyText} / {@code openExternal} / {@code openAppSettings} / {@code share}</li>
 * </ul>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/11 14:45
 * @updated 2026/12/14 10:25
 */
class UiBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        val host = callbackContext.getHost()
        when (action) {
            "toast" -> {
                val message = when {
                    args.has("message") -> args.optString("message")
                    args.has("text") -> args.optString("text")
                    else -> ""
                }
                host.showBridgeToast(message)
                callbackContext.success()
                return true
            }
            "setTitle" -> {
                val title = if (args.has("title") && !args.isNull("title")) {
                    args.optString("title")
                } else {
                    null
                }
                host.setWebTitle(title)
                callbackContext.success()
                return true
            }
            "setToolbar" -> {
                host.applyWebToolbar(args)
                callbackContext.success()
                return true
            }
            "close" -> {
                host.closeWebView()
                callbackContext.success()
                return true
            }
            "copyText" -> {
                val text = args.optString("text")
                if (text.isEmpty()) {
                    callbackContext.error(BridgeCodes.INVALID_ARGS, "text is empty")
                    return true
                }
                host.copyTextToClipboard(text)
                callbackContext.success()
                return true
            }
            "openExternal" -> {
                val url = args.optString("url")
                if (url.isEmpty()) {
                    callbackContext.error(BridgeCodes.INVALID_ARGS, "url is empty")
                    return true
                }
                host.openExternalUrl(url)
                callbackContext.success()
                return true
            }
            "openAppSettings" -> {
                host.openAppSettings()
                callbackContext.success()
                return true
            }
            "share" -> {
                val text = args.optString("text")
                if (text.isEmpty()) {
                    callbackContext.error(BridgeCodes.INVALID_ARGS, "text is empty")
                    return true
                }
                val title = if (args.has("title") && !args.isNull("title")) {
                    args.optString("title")
                } else {
                    null
                }
                host.shareText(text, title)
                callbackContext.success()
                return true
            }
            else -> return false
        }
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "UI"
    }
}
