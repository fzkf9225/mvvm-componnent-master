package io.coderf.arklab.common.webview.bridge

import io.coderf.arklab.common.utils.log.LogUtil
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * 插件注册与 {@code execute} 分发中心。
 * <p>H5 只调 [WebViewJsBridge.execute]，由本类按 service 找到 [BridgePlugin] 再分发 action。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class BridgePluginHub(
    /** 宿主能力实现，通常为 WebViewActivity */
    val host: BridgeHost,
) {

    private val plugins = LinkedHashMap<String, BridgePlugin>()
    private val pending = ConcurrentHashMap<String, BridgeCallbackContext>()

    /**
     * 注册（或覆盖）一个插件。
     *
     * @param plugin serviceName 不可为空
     */
    fun register(plugin: BridgePlugin) {
        plugins[plugin.serviceName()] = plugin
    }

    /**
     * 批量注册插件。
     */
    fun registerAll(list: Collection<BridgePlugin>) {
        for (plugin in list) {
            register(plugin)
        }
    }

    /**
     * 按 service 名查找插件。
     *
     * @return 未注册时返回 null
     */
    fun find(service: String?): BridgePlugin? {
        if (service.isNullOrEmpty()) {
            return null
        }
        return plugins[service]
    }

    /**
     * 分发一次 H5 调用。
     *
     * @param service    插件名，如 {@code App}
     * @param action     动作名，如 {@code getInfo}
     * @param callbackId 异步 id；同步可读可传空串
     * @param argsJson   JSON 对象字符串；非法 JSON 时包一层 {@code _raw}
     * @return 同步完整信封，或 {@code pending} 信封
     */
    fun dispatch(
        service: String?,
        action: String?,
        callbackId: String?,
        argsJson: String?,
    ): BridgeResponse {
        val svc = service?.trim().orEmpty()
        val act = action?.trim().orEmpty()
        val cb = callbackId?.trim().orEmpty()

        if (svc.isEmpty()) {
            LogUtil.loggerW(TAG, "dispatch reject: service is empty")
            return BridgeResponse.fail(BridgeCodes.INVALID_ARGS, "service is empty")
                .withMeta(svc, act, cb)
        }
        if (act.isEmpty()) {
            LogUtil.loggerW(TAG, "dispatch reject: action is empty, service=$svc")
            return BridgeResponse.fail(BridgeCodes.INVALID_ARGS, "action is empty")
                .withMeta(svc, act, cb)
        }

        val plugin = plugins[svc]
        if (plugin == null) {
            LogUtil.loggerW(TAG, "unknown service: $svc.$act")
            return BridgeResponse.fail(BridgeCodes.UNKNOWN_SERVICE, "unknown service: $svc")
                .withMeta(svc, act, cb)
        }

        val args = parseArgs(argsJson)
        val ctx = BridgeCallbackContext(this, svc, act, cb)
        val handled: Boolean = try {
            plugin.execute(act, args, ctx)
        } catch (e: Exception) {
            LogUtil.loggerE(TAG, "plugin execute error: $svc.$act", e)
            return BridgeResponse.fail(BridgeCodes.INTERNAL_ERROR, e.message)
                .withMeta(svc, act, cb)
        }

        if (!handled) {
            LogUtil.loggerW(TAG, "unknown action: $svc.$act")
            return BridgeResponse.fail(BridgeCodes.UNKNOWN_ACTION, "unknown action: $act")
                .withMeta(svc, act, cb)
        }

        if (ctx.isFinished) {
            val done = ctx.result ?: BridgeResponse.ok().withMeta(svc, act, cb)
            LogUtil.logger(TAG, "sync $svc.$act code=${done.code}")
            return done
        }

        if (cb.isNotEmpty()) {
            trackPending(cb, ctx)
        }
        LogUtil.logger(TAG, "pending $svc.$act cb=$cb")
        return BridgeResponse.pending(svc, act, cb)
    }

    /**
     * 登记异步上下文（由 [BridgeCallbackContext.setPending] 调用）。
     */
    internal fun trackPending(callbackId: String, ctx: BridgeCallbackContext) {
        pending[callbackId] = ctx
    }

    /**
     * 向 H5 派发 {@code __arkBridge.onResult(callbackId, response)}。
     * <p>仅当 [BridgeResponse.keepCallback] 为 false 时从 pending 移除（对齐 Cordova）。</p>
     */
    internal fun notifyResult(callbackId: String, response: BridgeResponse) {
        if (!response.keepCallback) {
            pending.remove(callbackId)
        }
        LogUtil.logger(
            TAG,
            "onResult ${response.service}.${response.action} cb=$callbackId " +
                "code=${response.code} keep=${response.keepCallback}",
        )
        val escaped = escapeJsString(response.toJsonString())
        val cbEscaped = escapeJsString(callbackId)
        val script = "javascript:(function(){try{" +
            "var r=JSON.parse('$escaped');" +
            "window.__arkBridge=window.__arkBridge||{};" +
            "if(typeof window.__arkBridge.onResult==='function'){" +
            "window.__arkBridge.onResult('$cbEscaped',r);" +
            "}" +
            "}catch(e){console&&console.error&&console.error(e);}})();"
        host.evaluateJavascript(script)
    }

    /**
     * 宿主在登录/扫码/定位等结束后完成对应 callbackId。
     *
     * @param service 可空，空则沿用 pending 上下文中的 service
     * @param action  可空，空则沿用 pending 上下文中的 action
     */
    fun complete(
        callbackId: String,
        response: BridgeResponse,
        service: String?,
        action: String?,
    ) {
        val ctx = pending[callbackId]
        if (ctx != null && !ctx.isFinished) {
            ctx.send(
                response.withMeta(
                    service ?: ctx.service,
                    action ?: ctx.action,
                    callbackId,
                ),
            )
            return
        }
        if (!response.keepCallback) {
            pending.remove(callbackId)
        }
        notifyResult(callbackId, response.withMeta(service, action, callbackId))
    }

    /**
     * 成功完成异步调用（结束，keepCallback=false）。
     */
    fun completeSuccess(
        callbackId: String,
        data: Any?,
        service: String?,
        action: String?,
    ) {
        complete(callbackId, BridgeResponse.ok(data, false), service, action)
    }

    /**
     * 成功推送异步结果。
     *
     * @param keepCallback true 时保持 pending，可继续推送（watch / 进度）
     */
    fun completeSuccess(
        callbackId: String,
        data: Any?,
        service: String?,
        action: String?,
        keepCallback: Boolean,
    ) {
        complete(callbackId, BridgeResponse.ok(data, keepCallback), service, action)
    }

    /**
     * 失败完成异步调用（始终结束）。
     */
    fun completeError(
        callbackId: String,
        code: String,
        message: String?,
        service: String?,
        action: String?,
    ) {
        complete(callbackId, BridgeResponse.fail(code, message), service, action)
    }

    /** 是否仍有未结束的 pending callback。 */
    fun hasPending(callbackId: String): Boolean = pending.containsKey(callbackId)

    /**
     * Native → H5 通用事件，走 {@code __arkBridge.onEvent(event, data)}。
     *
     * @param event   事件名，如 {@code authExpired}
     * @param payload 载荷，建议 JSONObject
     */
    fun notifyEvent(event: String, payload: Any?) {
        LogUtil.logger(TAG, "onEvent $event")
        val envelope = JSONObject()
        envelope.put("event", event)
        if (payload == null) {
            envelope.put("data", JSONObject.NULL)
        } else {
            envelope.put("data", payload)
        }
        val escaped = escapeJsString(envelope.toString())
        val script = "javascript:(function(){try{" +
            "var r=JSON.parse('$escaped');" +
            "window.__arkBridge=window.__arkBridge||{};" +
            "if(typeof window.__arkBridge.onEvent==='function'){" +
            "window.__arkBridge.onEvent(r.event,r.data);" +
            "}" +
            "}catch(e){console&&console.error&&console.error(e);}})();"
        host.evaluateJavascript(script)
    }

    companion object {
        private const val TAG = "BridgePluginHub"

        private fun parseArgs(argsJson: String?): JSONObject {
            if (argsJson.isNullOrBlank()) {
                return JSONObject()
            }
            return try {
                JSONObject(argsJson)
            } catch (_: Exception) {
                JSONObject().put("_raw", argsJson)
            }
        }

        private fun escapeJsString(value: String?): String {
            if (value == null) {
                return ""
            }
            return value
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\u2028", "\\u2028")
                .replace("\u2029", "\\u2029")
        }
    }
}
