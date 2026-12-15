package io.coderf.arklab.common.webview

import android.app.Activity
import android.content.Context
import android.content.Intent
import io.coderf.arklab.common.activity.WebViewActivity

/**
 * WebView 一键启动工具：统一拼装 Intent，并在非 Activity Context 时补 [Intent.FLAG_ACTIVITY_NEW_TASK]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:20
 */
object WebViewHelper {

    /**
     * 启动默认 [WebViewActivity]。
     */
    @JvmStatic
    fun show(context: Context, config: WebViewConfig) {
        show(context, config, WebViewActivity::class.java)
    }

    /**
     * 启动指定 WebView 容器（如 MediaWebViewActivity / GnssWebViewActivity）。
     */
    @JvmStatic
    fun show(
        context: Context,
        config: WebViewConfig,
        activityClass: Class<out Activity>,
    ) {
        context.startActivity(createIntent(context, config, activityClass))
    }

    @JvmStatic
    @JvmOverloads
    fun createIntent(
        context: Context,
        config: WebViewConfig,
        activityClass: Class<out Activity> = WebViewActivity::class.java,
    ): Intent {
        return Intent(context, activityClass).apply {
            config.writeToIntent(this)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
