package io.coderf.arklab.common.webview.bridge

import org.json.JSONObject

/**
 * Bridge 统一响应信封。
 * <p>字段对齐 [io.coderf.arklab.common.base.BaseResponse]：{@code code} / {@code message} / {@code data}，
 * 并附加 {@code service} / {@code action} / {@code callbackId}；
 * {@code keepCallback} 对齐 Cordova [PluginResult.setKeepCallback]：为 true 时同一 callbackId 可继续收结果。</p>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/11 14:45
 * @updated 2026/12/14 09:50
 */
class BridgeResponse private constructor(
    /** 结果码，成功为 [BridgeCodes.SUCCESS] */
    val code: String,
    /** 说明文案 */
    val message: String,
    /** 业务数据：JSONObject / 基本类型 / null */
    val data: Any?,
    /** 对应 service，可空 */
    val service: String?,
    /** 对应 action，可空 */
    val action: String?,
    /** 异步回调 id，可空 */
    val callbackId: String?,
    /**
     * 是否保持 callback 存活（Cordova keepCallback）。
     * <p>true：继续挂起，可再次 [BridgePluginHub.notifyResult]；false：本次调用结束。</p>
     */
    val keepCallback: Boolean = false,
) {

    /** 是否成功（{@code code == 200}） */
    fun isSuccess(): Boolean = BridgeCodes.isSuccess(code)

    /**
     * 附加 service / action / callbackId 元数据（保留 code/message/data/keepCallback）。
     */
    fun withMeta(
        service: String?,
        action: String?,
        callbackId: String?,
    ): BridgeResponse {
        return BridgeResponse(code, message, data, service, action, callbackId, keepCallback)
    }

    /**
     * 覆盖 keepCallback 标志。
     */
    fun withKeepCallback(keep: Boolean): BridgeResponse {
        return BridgeResponse(code, message, data, service, action, callbackId, keep)
    }

    /** 转为 JSON 对象（供序列化或嵌套）。 */
    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("code", code)
        json.put("message", message)
        if (data == null) {
            json.put("data", JSONObject.NULL)
        } else {
            json.put("data", data)
        }
        if (service != null) {
            json.put("service", service)
        }
        if (action != null) {
            json.put("action", action)
        }
        if (!callbackId.isNullOrEmpty()) {
            json.put("callbackId", callbackId)
        }
        if (keepCallback) {
            json.put("keepCallback", true)
        }
        return json
    }

    /** 转为 JSON 字符串，供 {@code execute} 返回值或注入 JS。 */
    fun toJsonString(): String = toJson().toString()

    override fun toString(): String = toJsonString()

    companion object {

        /** 成功且无 data。 */
        @JvmStatic
        fun ok(): BridgeResponse = ok(null, false)

        /**
         * 成功（结束本次调用，keepCallback=false）。
         *
         * @param data 可为 JSONObject、字符串、数字等；null 则 JSON 中 data 为 null
         */
        @JvmStatic
        fun ok(data: Any?): BridgeResponse = ok(data, false)

        /**
         * 成功。
         *
         * @param data          业务数据
         * @param keepCallback  true 时同一 callbackId 可继续接收结果（流式 / watch）
         */
        @JvmStatic
        fun ok(data: Any?, keepCallback: Boolean): BridgeResponse {
            return BridgeResponse(BridgeCodes.SUCCESS, "ok", data, null, null, null, keepCallback)
        }

        /**
         * 失败（默认结束调用）。
         *
         * @param code    见 [BridgeCodes]
         * @param message 空则用 code 作为 message
         */
        @JvmStatic
        fun fail(code: String, message: String?): BridgeResponse {
            val msg = if (message.isNullOrEmpty()) code else message
            return BridgeResponse(code, msg, null, null, null, null, false)
        }

        /**
         * 异步挂起信封：{@code code=200} 且 {@code data.pending=true}，后续结果走 {@code onResult}。
         */
        @JvmStatic
        fun pending(
            service: String?,
            action: String?,
            callbackId: String?,
        ): BridgeResponse {
            val data = JSONObject().put("pending", true)
            return BridgeResponse(
                BridgeCodes.SUCCESS,
                "pending",
                data,
                service,
                action,
                callbackId,
                false,
            )
        }
    }
}
