package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.webview.bridge.BridgePlugin
import io.coderf.arklab.common.webview.bridge.BridgePluginHub

/**
 * 框架内置 Bridge 插件清单。
 * <p>[io.coderf.arklab.common.activity.WebViewActivity] 创建 Hub 时调用 [registerDefaults]；
 * 业务追加插件请覆盖 {@code registerBridgePlugins}，勿改本类。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
object BuiltinBridgePlugins {

    /**
     * 创建全部内置插件实例（App/Device/Network/User/Env/UI/Scan/Location/Storage）。
     */
    @JvmStatic
    fun createAll(): List<BridgePlugin> = listOf(
        AppBridgePlugin(),
        DeviceBridgePlugin(),
        NetworkBridgePlugin(),
        UserBridgePlugin(),
        EnvBridgePlugin(),
        UiBridgePlugin(),
        ScanBridgePlugin(),
        LocationBridgePlugin(),
        StorageBridgePlugin(),
    )

    /**
     * 将内置插件注册到指定 Hub。
     */
    @JvmStatic
    fun registerDefaults(hub: BridgePluginHub) {
        hub.registerAll(createAll())
    }
}
