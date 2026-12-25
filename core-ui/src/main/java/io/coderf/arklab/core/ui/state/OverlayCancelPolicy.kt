package io.coderf.arklab.core.ui.state

/**
 * 遮罩 Loading 的用户取消策略，写入 [OverlayState] 供宿主渲染 Dialog。
 *
 * 与请求层 `LoadingCancelPolicy` 一一对应；ViewModel 写入 chrome 时做映射。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
enum class OverlayCancelPolicy {
    /** 不可取消：屏蔽系统返回与手势返回。点外侧始终不关闭。 */
    None,

    /** 可取消当前请求，停留在当前页。仅系统返回 / 手势返回触发。 */
    CancelRequest,

    /** 可取消当前请求，并离开当前页。仅系统返回 / 手势返回触发。 */
    CancelRequestAndExit;

    /** 是否允许用户通过系统返回 / 手势返回关闭 Loading。 */
    fun isCancelable(): Boolean = this != None

    /** 取消后是否应离开当前页。 */
    fun shouldExitOnCancel(): Boolean = this == CancelRequestAndExit

    companion object {
        /**
         * 取更严格的策略：[None] > [CancelRequest] > [CancelRequestAndExit]。
         * 多请求并行遮罩时，只要有一个不可取消，整体不可取消。
         */
        @JvmStatic
        fun stricter(a: OverlayCancelPolicy?, b: OverlayCancelPolicy?): OverlayCancelPolicy {
            val left = a ?: None
            val right = b ?: None
            return if (left.ordinal <= right.ordinal) left else right
        }
    }
}
