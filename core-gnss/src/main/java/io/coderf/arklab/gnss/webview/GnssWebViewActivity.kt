package io.coderf.arklab.gnss.webview

import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.activity.WebViewActivity
import io.coderf.arklab.common.helper.WebViewLocationEngine
import io.coderf.arklab.gnss.api.GpsStarter

/**
 * core-gnss 增强 WebView：在 [WebViewActivity] 上将 Location Bridge
 * 切换为 [WebViewGnssLocationEngine]（[GpsStarter]）。
 *
 * <p>H5 仍调用既有 `Location.getOnce`/`watch`/`clearWatch`，无需额外 GNSS 插件。
 * 媒体选图请用 core-media 的 `MediaWebViewActivity`（无融合壳）。</p>
 *
 * <p>启动：[io.coderf.arklab.common.webview.WebViewHelper.show]，
 * activityClass 传 `GnssWebViewActivity::class.java`。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/14 11:50
 */
@AndroidEntryPoint
open class GnssWebViewActivity : WebViewActivity() {

    override fun createLocationHelper(): WebViewLocationEngine {
        return WebViewGnssLocationEngine(this)
    }
}
