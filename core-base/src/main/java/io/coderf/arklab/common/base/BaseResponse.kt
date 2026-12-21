package io.coderf.arklab.common.base

import com.google.gson.annotations.SerializedName

/**
 * 通用接口响应包装。
 *
 * @param T data 类型
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
class BaseResponse<T> {

    constructor()

    /**
     * @param code 错误标识
     * @param msg 错误信息
     */
    constructor(code: String?, msg: String?) {
        this.code = code
        this.message = msg
    }

    /**
     * @param code 错误标识
     * @param message 错误信息
     * @param data 业务数据
     */
    constructor(code: String?, message: String?, data: T?) {
        this.code = code
        this.message = message
        this.data = data
    }

    /**
     * 类型：Number  必有字段  备注：错误标识,根据该字段判断服务器操作是否成功
     */
    @SerializedName(value = "code", alternate = ["error"])
    var code: String? = null

    /**
     * 类型：String  必有字段  备注：错误信息
     */
    @SerializedName(value = "message", alternate = ["msg", "error_description"])
    var message: String? = null

    /** 业务数据。 */
    @SerializedName("data")
    var data: T? = null

    override fun toString(): String {
        return "BaseResponse{" +
                "code='" + code + '\'' +
                ", message='" + message + '\'' +
                ", data=" + data +
                '}'
    }
}
