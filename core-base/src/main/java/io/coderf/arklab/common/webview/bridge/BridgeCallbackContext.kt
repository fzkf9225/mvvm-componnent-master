package io.coderf.arklab.common.webview.bridge

import org.json.JSONObject

/**
 * 单次 {@code execute} 的回调上下文。
 * <p>同步：直接 [success] / [error]；异步：先 [setPending]，稍后再 success/error，
 * 结果经 {@code window.__arkBridge.onResult} 回传。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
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

    /** 是否已写入最终结果（成功或失败） */
    var isFinished: Boolean = false
        private set

    /** 同步路径下的最终信封；异步路径可能为 null 直至完成 */
    var result: BridgeResponse? = null
        private set

    /** 是否带有有效 callbackId（异步必备） */
    fun hasCallbackId(): Boolean = !callbackId.isNullOrEmpty()

    /** 宿主能力（Activity 实现） */
    fun getHost(): BridgeHost = hub.host

    /** 成功且无 data。 */
    fun success() {
        success(null)
    }

    /**
     * 成功结束本次调用。
     *
     * @param data 写入信封 data 字段，可为 null
     */
    fun success(data: Any?) {
        send(BridgeResponse.ok(data))
    }

    /**
     * 失败结束本次调用。
     *
     * @param code    见 [BridgeCodes]
     * @param message 说明，可空
     */
    fun error(code: String, message: String?) {
        send(BridgeResponse.fail(code, message))
    }

    /**
     * 发送任意信封（会补齐 service/action/callbackId）。
     * <p>若有 callbackId，同时向 H5 派发 {@code onResult}。</p>
     */
    fun send(response: BridgeResponse) {
        if (isFinished) {
            return
        }
        isFinished = true
        val withMeta = response.withMeta(service, action, callbackId)
        result = withMeta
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
