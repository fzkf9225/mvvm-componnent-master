package io.coderf.arklab.common.webview.menu

/**
 * WebView 底部菜单「分享」自定义处理。
 * <p>设置后替换默认系统分享；未设置则走 [android.content.Intent.ACTION_SEND]。</p>
 *
 * <pre>
 * WebViewConfig.create(url)
 *     .setMenuShareAction { shareUrl, title ->
 *         // 友盟 / 微信 SDK 等
 *     }
 * </pre>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 15:35
 */
fun interface OnWebViewShareAction {

    /**
     * @param url   当前业务页地址（可能为 assets / local 路径，不一定是 http）
     * @param title 页面标题，可能为空
     */
    fun onShare(url: String, title: String?)
}
