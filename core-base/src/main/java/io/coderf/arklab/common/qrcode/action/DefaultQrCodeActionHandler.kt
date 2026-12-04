package io.coderf.arklab.common.qrcode.action

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.getSystemService
import io.coderf.arklab.common.R
import io.coderf.arklab.common.qrcode.model.QrCodeConfig
import io.coderf.arklab.common.qrcode.model.QrCodeConfig.HttpOpenMode
import io.coderf.arklab.common.qrcode.model.QrCodeHit
import io.coderf.arklab.common.qrcode.model.QrCodeHostMatcher
import io.coderf.arklab.common.utils.theme.ThemeAttrs
import io.coderf.arklab.common.webview.WebViewConfig
import io.coderf.arklab.common.webview.WebViewHelper
import io.coderf.arklab.common.widget.dialog.ConfirmDialog
import io.coderf.arklab.common.widget.dialog.MessageDialog

/**
 * 识码默认处理：http(s) 默认内置 WebView（可配系统浏览器）、其余纯文本展示/复制。
 * http(s) 打开前按黑名单、白名单、[QrCodeConfig.confirmBeforeOpen] 依次判定。
 * 黑名单命中时先交给 [OnQrCodeRiskListener]，未消费再弹默认风险说明。
 *
 * @author fz
 * @version 1.5
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 14:38
 */
object DefaultQrCodeActionHandler {

    /**
     * @param closeHost true 建议关闭宿主扫码页；false 建议继续留在扫码页（取消确认、风险拦截等）
     */
    fun interface HostCloseCallback {
        fun onFinished(closeHost: Boolean)
    }

    @JvmStatic
    @JvmOverloads
    fun handle(
        context: Context,
        hit: QrCodeHit,
        config: QrCodeConfig,
        riskListener: OnQrCodeRiskListener? = null,
        hostCloseCallback: HostCloseCallback? = null,
    ) {
        val raw = hit.rawValue.trim()
        if (raw.isEmpty()) {
            hostCloseCallback?.onFinished(false)
            return
        }
        if (isHttpUrl(raw)) {
            openHttp(context, hit, raw, config, riskListener, hostCloseCallback)
        } else {
            showPlainText(context, raw, hostCloseCallback)
        }
    }

    private fun isHttpUrl(raw: String): Boolean {
        val lower = raw.lowercase()
        return lower.startsWith("http://") || lower.startsWith("https://")
    }

    private fun openHttp(
        context: Context,
        hit: QrCodeHit,
        url: String,
        config: QrCodeConfig,
        riskListener: OnQrCodeRiskListener?,
        hostCloseCallback: HostCloseCallback?,
    ) {
        if (config.denyListEnabled && QrCodeHostMatcher.matches(url, config.denyHosts)) {
            if (riskListener?.onQrCodeRisk(hit) == true) {
                hostCloseCallback?.onFinished(true)
                return
            }
            showBlocked(context, url, hostCloseCallback)
            return
        }
        val open = {
            when (config.httpOpenMode) {
                HttpOpenMode.INTERNAL_WEBVIEW -> openInternalWebView(context, url)
                HttpOpenMode.SYSTEM_BROWSER -> openSystemBrowser(context, url)
            }
            hostCloseCallback?.onFinished(true)
        }
        if (!needsConfirm(url, config)) {
            open()
            return
        }
        val messageRes = if (config.httpOpenMode == HttpOpenMode.SYSTEM_BROWSER) {
            R.string.preview_qr_open_link_confirm_external
        } else {
            R.string.preview_qr_open_link_confirm
        }
        ConfirmDialog(context)
            .setMessage(context.getString(messageRes, url))
            .setPositiveText(context.getString(R.string.confirm))
            .setNegativeText(context.getString(R.string.cancel))
            .setOnPositiveClickListener {
                open()
            }
            .setOnNegativeClickListener {
                hostCloseCallback?.onFinished(false)
            }
            .builder()
            .show()
    }

    /**
     * 白名单开启且命中：直接打开。
     * 白名单开启但未命中：先确认。
     * 白名单关闭：只看 [QrCodeConfig.confirmBeforeOpen]。
     */
    private fun needsConfirm(url: String, config: QrCodeConfig): Boolean {
        if (!config.allowListEnabled) {
            return config.confirmBeforeOpen
        }
        if (QrCodeHostMatcher.matches(url, config.allowHosts)) {
            return false
        }
        return true
    }

    /** 黑名单命中：只说明风险，不提供打开。 */
    private fun showBlocked(
        context: Context,
        url: String,
        hostCloseCallback: HostCloseCallback?,
    ) {
        MessageDialog(context)
            .setMessageType(context.getString(R.string.preview_qr_link_blocked_title))
            .setMessageTypeTextColor(ThemeAttrs.error(context))
            .setMessage(context.getString(R.string.preview_qr_link_blocked, url))
            .setPositiveText(context.getString(R.string.ok))
            .setOnPositiveClickListener {
                hostCloseCallback?.onFinished(false)
            }
            .builder()
            .show()
    }

    private fun openInternalWebView(context: Context, url: String) {
        try {
            WebViewHelper.show(
                context,
                WebViewConfig.create(url)
                    .setTitle(context.getString(R.string.preview_qr_webview_title)),
            )
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.preview_qr_open_failed, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            // 内置页失败时回落系统浏览器
            openSystemBrowser(context, url)
        }
    }

    private fun openSystemBrowser(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            if (unwrapActivity(context) == null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.preview_qr_open_failed, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, R.string.preview_qr_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun unwrapActivity(context: Context): Activity? {
        var ctx: Context? = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) {
                return ctx
            }
            ctx = ctx.baseContext
        }
        return ctx as? Activity
    }

    private fun showPlainText(
        context: Context,
        text: String,
        hostCloseCallback: HostCloseCallback?,
    ) {
        MessageDialog(context)
            .setMessageType(context.getString(R.string.preview_qr_content_title))
            .setMessage(text)
            .setPositiveText(context.getString(R.string.preview_qr_copy))
            .setOnPositiveClickListener {
                copyText(context, text)
                hostCloseCallback?.onFinished(true)
            }
            .builder()
            .show()
    }

    private fun copyText(context: Context, text: String) {
        val clipboard = context.getSystemService<ClipboardManager>()
        clipboard?.setPrimaryClip(ClipData.newPlainText("qrcode", text))
        Toast.makeText(context, R.string.preview_qr_copied, Toast.LENGTH_SHORT).show()
    }
}
