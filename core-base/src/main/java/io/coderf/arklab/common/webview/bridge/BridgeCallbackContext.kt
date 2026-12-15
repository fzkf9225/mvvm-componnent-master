package io.coderf.arklab.common.webview.bridge

import org.json.JSONObject

/**
 * 单次 {@code execute} 的回调上下文。
 * <p>同步：直接 [success] / [error]；异步：先 [setPending]，稍后再 success/error，
 * 结果经 {@code window.__arkBridge.onResult} 回传。</p>
 * <p>流式：使用 [success] 的 {@code keepCallback=true}（对齐 Cordova），同一 callbackId 可多次推送，
 * 直至 keep=false 或 [error] 结束。</p>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/11 14:45
 * @updated 2026/12/14 09:50
 */
class BridgeCallbackContext internal constructor(
    private val hub: BridgePluginHub,
    /** 当前 service */
    val service: String,
    /** 当前 action */
    val action: String,
    /** H5 传入的 callbackId；空表示仅同步返回 */
    val callbackId: String?,
) {

    /** 是否已写入最终结果（成功或失败且 keepCallback=false） */
    var isFinished: Boolean = false
        private set

    /** 同步路径下的最终信封；异步路径可能为 null 直至完成 */
    var result: BridgeResponse? = null
        private set

    /** 是否带有有效 callbackId（异步必备） */
    fun hasCallbackId(): Boolean = !callbackId.isNullOrEmpty()

    /** 宿主能力（Activity 实现） */
    fun getHost(): BridgeHost = hub.host

    /** 成功且无 data（结束调用）。 */
    fun success() {
        success(null, false)
    }

    /**
     * 成功结束本次调用（keepCallback=false）。
     *
     * @param data 写入信封 data 字段，可为 null
     */
    fun success(data: Any?) {
        success(data, false)
    }

    /**
     * 成功推送结果。
     *
     * @param data         写入信封 data
     * @param keepCallback true 时保持 pending，可继续推送；false 结束
     */
    fun success(data: Any?, keepCallback: Boolean) {
        send(BridgeResponse.ok(data, keepCallback))
    }

    /**
     * 失败结束本次调用（始终 keepCallback=false）。
     *
     * @param code    见 [BridgeCodes]
     * @param message 说明，可空
     */
    fun error(code: String, message: String?) {
        send(BridgeResponse.fail(code, message))
    }

    /**
     * 发送任意信封（会补齐 service/action/callbackId）。
     * <p>若有 callbackId，向 H5 派发 {@code onResult}；
     * {@code keepCallback=true} 时不结束上下文。</p>
     */
    fun send(response: BridgeResponse) {
        if (isFinished) {
            return
        }
        val withMeta = response.withMeta(service, action, callbackId)
        result = withMeta
        if (!withMeta.keepCallback) {
            isFinished = true
        }
        val id = callbackId
        if (!id.isNullOrEmpty()) {
            hub.notifyResult(id, withMeta)
        }
    }

    /**
     * 标记为异步挂起：不写最终结果，由后续 [success]/[error] 经 {@code onResult} 回传。
     * <p>调用前须保证 [hasCallbackId] 为 true。</p>
     */
    fun setPending() {
        if (isFinished) {
            return
        }
        val id = callbackId
        if (!id.isNullOrEmpty()) {
            hub.trackPending(id, this)
        }
    }

    companion object {
        /** 空参数对象，供测试或无参场景复用。 */
        @JvmStatic
        fun emptyArgs(): JSONObject = JSONObject()
    }
}
