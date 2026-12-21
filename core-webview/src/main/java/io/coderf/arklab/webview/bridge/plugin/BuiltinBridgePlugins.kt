package io.coderf.arklab.webview.bridge.plugin

import io.coderf.arklab.webview.bridge.BridgePlugin
import io.coderf.arklab.webview.bridge.BridgePluginHub

/**
 * 框架内置 Bridge 插件清单。
 * <p>[io.coderf.arklab.webview.WebViewActivity] 创建 Hub 时调用 [registerDefaults]；
 * 业务追加插件请覆盖 {@code registerBridgePlugins}，勿改本类。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
object BuiltinBridgePlugins {

    /**
     * 创建全部内置插件实例（App/Device/Network/User/Env/UI/Location/Storage）。
     *
     * 扫码插件由宿主或扫码模块接入后注册；未注册时 [io.coderf.arklab.webview.bridge.WebViewBridgeCoordinator]
     * 会补一个明确失败的 Scan 占位。
     */
    @JvmStatic
    fun createAll(): List<BridgePlugin> = listOf(
        AppBridgePlugin(),
        DeviceBridgePlugin(),
        NetworkBridgePlugin(),
        UserBridgePlugin(),
        EnvBridgePlugin(),
        UiBridgePlugin(),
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
