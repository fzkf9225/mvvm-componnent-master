package io.coderf.arklab.core.ui.state

/**
 * 待宿主展示的一次性提示。展示后必须 [consume]，避免旋转重放。
 *
 * [id] 用于消费时核对，防止清掉后到的下一条。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
sealed class UiNotice {
    /** 本条提示的身份，消费时回传。 */
    abstract val id: Long

    /**
     * 普通 Toast。
     *
     * @param message 展示文案
     */
    data class Toast(
        override val id: Long,
        val message: String,
    ) : UiNotice()

    /**
     * 请求 / 业务错误。宿主按 [kind] 与 [businessCode] 决定 Toast、登录跳转或无权限跳转。
     *
     * @param message 面向用户的文案；[showToast] 为 false 时可为空
     * @param businessCode 业务码；登录过期 / 无权限判断用
     * @param kind 错误分类
     * @param showToast 是否允许 Toast（登录 / 无权限跳转仍优先于 Toast）
     */
    data class Error(
        override val id: Long,
        val message: String,
        val businessCode: String? = null,
        val kind: Kind = Kind.UNKNOWN,
        val showToast: Boolean = true,
    ) : UiNotice() {

        /** 错误分类，对应请求层 AppError。 */
        enum class Kind {
            NETWORK,
            BUSINESS,
            TIMEOUT,
            UNKNOWN,
        }
    }
}
