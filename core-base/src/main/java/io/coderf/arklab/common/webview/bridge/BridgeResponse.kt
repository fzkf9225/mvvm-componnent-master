package io.coderf.arklab.common.webview.bridge

import org.json.JSONObject

/**
 * Bridge 统一响应信封。
 * <p>字段对齐 [io.coderf.arklab.common.base.BaseResponse]：{@code code} / {@code message} / {@code data}，
 * 并附加 {@code service} / {@code action} / {@code callbackId} 便于 H5 定位。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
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
) {

    /** 是否成功（{@code code == 200}） */
    fun isSuccess(): Boolean = BridgeCodes.isSuccess(code)

    /**
     * 附加 service / action / callbackId 元数据（不改 code/message/data）。
     */
    fun withMeta(
        service: String?,
        action: String?,
        callbackId: String?,
    ): BridgeResponse {
        return BridgeResponse(code, message, data, service, action, callbackId)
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
        return json
    }

    /** 转为 JSON 字符串，供 {@code execute} 返回值或注入 JS。 */
    fun toJsonString(): String = toJson().toString()

    override fun toString(): String = toJsonString()

    companion object {

        /** 成功且无 data。 */
        @JvmStatic
        fun ok(): BridgeResponse = ok(null)

        /**
         * 成功。
         *
         * @param data 可为 JSONObject、字符串、数字等；null 则 JSON 中 data 为 null
         */
        @JvmStatic
        fun ok(data: Any?): BridgeResponse {
            return BridgeResponse(BridgeCodes.SUCCESS, "ok", data, null, null, null)
        }

        /**
         * 失败。
         *
         * @param code    见 [BridgeCodes]
         * @param message 空则用 code 作为 message
         */
        @JvmStatic
        fun fail(code: String, message: String?): BridgeResponse {
            val msg = if (message.isNullOrEmpty()) code else message
            return BridgeResponse(code, msg, null, null, null, null)
        }

        /**
         * 异步挂起信封：{@code code=200} 且 {@code data.pending=true}，最终结果走 {@code onResult}。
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
            )
        }
    }
}
