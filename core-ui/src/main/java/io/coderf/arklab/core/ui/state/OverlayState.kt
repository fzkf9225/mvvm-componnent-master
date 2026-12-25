package io.coderf.arklab.core.ui.state

/**
 * 屏幕遮罩 Loading 状态。宿主根据本对象显示 / 关闭 Loading Dialog。
 *
 * @property visible 是否显示遮罩
 * @property message 遮罩文案
 * @property enableDynamicEllipsis 文案尾部是否动态省略号
 * @property cancelPolicy 用户取消策略
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class OverlayState(
    val visible: Boolean = false,
    val message: String? = null,
    val enableDynamicEllipsis: Boolean = false,
    val cancelPolicy: OverlayCancelPolicy = OverlayCancelPolicy.None,
) {
    companion object {
        /** 隐藏遮罩。 */
        @JvmField
        val Hidden: OverlayState = OverlayState()

        /** 显示遮罩。 */
        @JvmStatic
        @JvmOverloads
        fun showing(
            message: String?,
            enableDynamicEllipsis: Boolean,
            cancelPolicy: OverlayCancelPolicy = OverlayCancelPolicy.None,
        ): OverlayState = OverlayState(
            visible = true,
            message = message,
            enableDynamicEllipsis = enableDynamicEllipsis,
            cancelPolicy = cancelPolicy,
        )
    }
}
