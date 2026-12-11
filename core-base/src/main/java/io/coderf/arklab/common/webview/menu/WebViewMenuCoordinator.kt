package io.coderf.arklab.common.webview.menu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.ClipData
import android.content.ClipboardManager
import androidx.core.net.toUri
import io.coderf.arklab.common.R
import io.coderf.arklab.common.helper.WebViewLocalUrlResolver
import io.coderf.arklab.common.webview.WebViewConfig
import io.coderf.arklab.common.widget.dialog.WebViewActionSheetDialog

/**
 * WebView 底部菜单协调：构建菜单项、处理点击、打开浏览器 / 复制 / 分享文案解析。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 16:25
 */
class WebViewMenuCoordinator(
    private val context: Context,
    private val host: Host,
) {

    /**
     * 菜单宿主能力（由 Activity 实现）。
     */
    interface Host {
        /** 当前业务原地址 */
        fun resolveOriginalLoadUrl(): String?

        /** Toast */
        fun showMenuToast(message: String)

        /** 刷新页 */
        fun refreshWebPage()

        /** 系统或自定义分享 */
        fun shareCurrentPage()

        /** WebView 虚拟域名（打开本地页映射时用） */
        fun webViewDomain(): String?

        /** 当前 [WebViewConfig] */
        fun webViewConfig(): WebViewConfig

        /** 启动 Activity（浏览器 / 分享） */
        fun startActivity(intent: Intent)
    }

    /**
     * 展示底部面板；无菜单项时不显示。
     */
    fun showActionSheet() {
        val actions = buildActions()
        if (actions.isEmpty()) {
            return
        }
        val hint = context.getString(
            R.string.webview_sheet_provider,
            resolveProviderLabel(),
        )
        WebViewActionSheetDialog(context, hint, actions, ::onActionSelected).show()
    }

    /**
     * 构建内置菜单；子类可在 Activity 覆盖后再合并。
     */
    fun buildActions(): List<WebViewMenuAction> {
        val config = host.webViewConfig()
        val actions = ArrayList<WebViewMenuAction>(4)
        if (config.menuRefreshEnabled) {
            actions.add(
                WebViewMenuAction(
                    WEB_MENU_REFRESH,
                    R.drawable.ic_webview_action_refresh,
                    context.getString(R.string.webview_action_refresh),
                ),
            )
        }
        if (config.menuOpenBrowserEnabled) {
            actions.add(
                WebViewMenuAction(
                    WEB_MENU_OPEN_BROWSER,
                    R.drawable.ic_webview_action_browser,
                    context.getString(R.string.webview_action_open_browser),
                ),
            )
        }
        if (config.menuCopyLinkEnabled) {
            actions.add(
                WebViewMenuAction(
                    WEB_MENU_COPY_LINK,
                    R.drawable.ic_webview_action_copy,
                    context.getString(R.string.webview_action_copy_link),
                ),
            )
        }
        if (config.menuShareEnabled) {
            actions.add(
                WebViewMenuAction(
                    WEB_MENU_SHARE,
                    R.drawable.ic_webview_action_share,
                    context.getString(R.string.webview_action_share),
                ),
            )
        }
        return actions
    }

    /**
     * 处理菜单点击。
     *
     * @return true 表示已处理内置项
     */
    fun onActionSelected(action: WebViewMenuAction): Boolean {
        when (action.id) {
            WEB_MENU_REFRESH -> {
                host.refreshWebPage()
                return true
            }
            WEB_MENU_OPEN_BROWSER, WEB_MENU_COPY_LINK, WEB_MENU_SHARE -> {
                if (host.resolveOriginalLoadUrl().isNullOrEmpty()) {
                    host.showMenuToast("目标地址为空！")
                    return true
                }
            }
            else -> return false
        }
        when (action.id) {
            WEB_MENU_OPEN_BROWSER -> {
                openInBrowser()
                return true
            }
            WEB_MENU_COPY_LINK -> {
                copyUrlToClipboard()
                return true
            }
            WEB_MENU_SHARE -> {
                host.shareCurrentPage()
                return true
            }
        }
        return false
    }

    /** 面板顶部「此网页由 xxx 提供」。 */
    fun resolveProviderLabel(): String {
        val currentUrl = host.resolveOriginalLoadUrl()
        if (WebViewLocalUrlResolver.isNetworkUrl(currentUrl)) {
            try {
                val hostName = Uri.parse(currentUrl).host
                if (!hostName.isNullOrEmpty()) {
                    return hostName
                }
            } catch (_: Exception) {
                // fall through
            }
            return currentUrl.orEmpty()
        }
        val domainValue = host.webViewConfig().domain
        if (!domainValue.isNullOrEmpty()) {
            return domainValue
        }
        return context.getString(R.string.webview_sheet_local_provider)
    }

    private fun openInBrowser() {
        val currentUrl = host.resolveOriginalLoadUrl()
        if (currentUrl.isNullOrEmpty()) {
            host.showMenuToast("目标地址为空！")
            return
        }
        val openUrl = if (WebViewLocalUrlResolver.isNetworkUrl(currentUrl)) {
            currentUrl
        } else {
            WebViewLocalUrlResolver.resolveLoadUrl(
                context,
                host.webViewDomain().orEmpty(),
                host.webViewConfig().urlType,
                currentUrl,
            )
        }
        if (!WebViewLocalUrlResolver.isNetworkUrl(openUrl)) {
            host.showMenuToast("本地页面无法在浏览器中打开")
            return
        }
        host.startActivity(Intent(Intent.ACTION_VIEW, openUrl.toUri()))
    }

    private fun copyUrlToClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard == null) {
            host.showMenuToast("复制失败")
            return
        }
        clipboard.setPrimaryClip(
            ClipData.newPlainText("网页链接", host.resolveOriginalLoadUrl().orEmpty()),
        )
        host.showMenuToast("复制成功")
    }

    companion object {
        /** 底部菜单：刷新 */
        const val WEB_MENU_REFRESH: Int = 3

        /** 底部菜单：在系统浏览器中打开 */
        const val WEB_MENU_OPEN_BROWSER: Int = 1

        /** 底部菜单：复制链接 */
        const val WEB_MENU_COPY_LINK: Int = 2

        /** 底部菜单：分享 */
        const val WEB_MENU_SHARE: Int = 4
    }
}
