package io.coderf.arklab.common.webview.bridge

/**
 * H5↔Native Bridge 结果码。
 * <p>成功码为 {@code 200}；失败码使用 {@code 3xxxx}，避免与业务 HTTP 码混淆。
 * H5 判断：{@code response.code === '200'}。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
object BridgeCodes {

    /** 成功 */
    const val SUCCESS: String = "200"

    /** 未知 service（未注册插件） */
    const val UNKNOWN_SERVICE: String = "30001"

    /** 未知 action（插件未处理该 action） */
    const val UNKNOWN_ACTION: String = "30002"

    /** 参数非法（缺 service/action/callbackId/业务必填字段） */
    const val INVALID_ARGS: String = "30003"

    /** 未登录 / 需鉴权 */
    const val UNAUTHORIZED: String = "30004"

    /** 权限不足（如定位权限） */
    const val PERMISSION_DENIED: String = "30005"

    /** 用户取消（扫码取消、登录取消等） */
    const val CANCELLED: String = "30006"

    /** 内部错误 */
    const val INTERNAL_ERROR: String = "30099"

    /**
     * 是否成功码。
     *
     * @param code 可为 null，null 视为失败
     */
    @JvmStatic
    fun isSuccess(code: String?): Boolean = SUCCESS == code
}
