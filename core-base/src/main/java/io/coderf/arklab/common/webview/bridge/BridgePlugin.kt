package io.coderf.arklab.common.webview.bridge

import org.json.JSONObject

/**
 * Cordova 精简版插件契约：一个 service 对应一个实现类。
 *
 * <h3>业务扩展示例</h3>
 * <pre>
 * class OrderBridgePlugin : BridgePlugin {
 *     override fun serviceName() = "Order"
 *     override fun execute(action: String, args: JSONObject, ctx: BridgeCallbackContext): Boolean {
 *         if (action == "pay") {
 *             ctx.setPending()
 *             // 拉起支付，完成后 ctx.success(data) / ctx.error(...)
 *             return true
 *         }
 *         return false
 *     }
 * }
 * // Activity: override fun registerBridgePlugins(hub) { hub.register(OrderBridgePlugin()) }
 * </pre>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
interface BridgePlugin {

    /**
     * 与 H5 {@code execute(service, ...)} 的 service 名一致，如 {@code App}、{@code User}。
     * <p>同一 Hub 内 service 名不可重复；后注册会覆盖先注册。</p>
     */
    fun serviceName(): String

    /**
     * 处理指定 action。
     *
     * @param action          动作名，如 {@code getInfo}
     * @param args            H5 传入的 JSON 参数；无参时为空对象，不会为 null
     * @param callbackContext 同步 [BridgeCallbackContext.success] / 异步 [BridgeCallbackContext.setPending]
     * @return {@code true} 已识别该 action（无论成功失败）；{@code false} 未知 action，由 Hub 返回 [BridgeCodes.UNKNOWN_ACTION]
     */
    fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean
}
