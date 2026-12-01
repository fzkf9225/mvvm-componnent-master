package io.coderf.arklab.gnss.utils

import android.content.Context

/**
 * 宿主应用信息工具：图标、名称等，用于通知栏等需要展示宿主 App 信息的场景
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:18
 */
object AppUtil {

    @JvmField
    val TAG: String = AppUtil::class.java.simpleName

    /**
     * 获取app的桌面图标
     * @param context 上下文
     * @return 桌面图标资源id，获取失败返回 0
     */
    @JvmStatic
    fun getAppIcon(context: Context): Int {
        val info = context.applicationInfo
        return info?.icon ?: 0
    }

    /**
     * 获取app的应用名称，也就是app模块的那个名字
     * @param context 上下文
     * @return app的桌面名称，获取失败返回 null
     */
    @JvmStatic
    fun getAppName(context: Context): String? {
        val info = context.applicationInfo ?: return null
        return context.packageManager.getApplicationLabel(info).toString()
    }
}