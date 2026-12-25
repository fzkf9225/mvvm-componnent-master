package io.coderf.arklab.core.ui.state

/**
 * 所有屏幕共有的壳层状态：遮罩、提示、导航。
 *
 * 由框架宿主统一渲染。页面只渲染自己的业务字段。
 * [notice] / [route] 为待消费项；宿主处理完后通知 ViewModel 清空。
 *
 * @property overlay 当前 Loading 遮罩
 * @property notice 待展示 Toast / 错误；null 表示没有
 * @property route 待执行导航；null 表示没有
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class ScreenChrome(
    val overlay: OverlayState = OverlayState.Hidden,
    val notice: UiNotice? = null,
    val route: UiRoute? = null,
)
