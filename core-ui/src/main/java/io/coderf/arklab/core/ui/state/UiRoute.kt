package io.coderf.arklab.core.ui.state

import android.os.Bundle

/**
 * 待宿主执行的一次性导航。执行后必须 consume，避免旋转重复跳转。
 *
 * 框架横切（登录过期、无权限）与页面业务跳转都走本类型。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
sealed class UiRoute {
    /** 本条导航的身份，消费时回传。 */
    abstract val id: Long

    /** 登录过期，宿主打开登录页。 */
    data class Login(
        override val id: Long,
    ) : UiRoute()

    /** 无权限，宿主打开无权限页。 */
    data class NoPermission(
        override val id: Long,
    ) : UiRoute()

    /**
     * 打开应用内 Activity。
     *
     * @param className 目标 Activity 全类名
     * @param extras 可选页面参数
     */
    data class ActivityClass(
        override val id: Long,
        val className: String,
        val extras: Bundle? = null,
    ) : UiRoute()

    /**
     * 打开系统或外部 Action。
     *
     * @param action Intent action
     * @param dataUri 可选 data
     * @param extras 可选 Intent 参数
     */
    data class SystemAction(
        override val id: Long,
        val action: String,
        val dataUri: String? = null,
        val extras: Bundle? = null,
    ) : UiRoute()

    /**
     * Navigation 图内跳转（destination / action id）。
     *
     * 由宿主用当前 [androidx.navigation.NavController] 执行。
     *
     * @param destId 目标 destination 或 action 的资源 id
     * @param extras 可选页面参数
     */
    data class NavDestination(
        override val id: Long,
        val destId: Int,
        val extras: Bundle? = null,
    ) : UiRoute()

    /**
     * 页面自定义导航。宿主 [handleCustomRoute] 处理；未处理则忽略。
     *
     * @param key 业务约定的路由键
     * @param extras 可选参数
     */
    data class Custom(
        override val id: Long,
        val key: String,
        val extras: Bundle? = null,
    ) : UiRoute()
}
