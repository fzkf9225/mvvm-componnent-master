package io.coderf.arklab.webview.bridge.plugin

import io.coderf.arklab.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.webview.bridge.BridgePlugin
import io.coderf.arklab.webview.bridge.info.WebViewHostInfo
import org.json.JSONObject

/**
 * 内置插件 {@code Env}：业务环境（SPI [io.coderf.arklab.webview.bridge.spi.WebViewHostInfoProvider]）。
 *
 * <p>H5：{@code execute('Env', 'getInfo', '', '{}')}</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class EnvBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        if (action != "getInfo") {
            return false
        }
        callbackContext.success(WebViewHostInfo.buildEnvInfo())
        return true
    }

    companion object {
        /** H5 service 名 */
        const val SERVICE: String = "Env"
    }
}
