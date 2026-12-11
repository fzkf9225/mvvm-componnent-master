package io.coderf.arklab.common.webview.menu

import androidx.annotation.DrawableRes

/**
 * WebView 底部操作面板中的单项。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/11 14:45
 *
 * @property id 菜单项 id，与 [io.coderf.arklab.common.activity.WebViewActivity] 中常量对应
 * @property iconRes 图标资源
 * @property title 展示文案
 */
data class WebViewMenuAction(
    val id: Int,
    @DrawableRes val iconRes: Int,
    val title: String,
)
