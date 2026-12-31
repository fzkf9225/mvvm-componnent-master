package io.coderf.arklab.common.api

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import io.coderf.arklab.common.R
import androidx.core.net.toUri

/**
 * 识码链接打开注册表。未注册时回落系统浏览器。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
object QrCodeUrlOpenerRegistry {

    @Volatile
    private var opener: QrCodeUrlOpener? = null

    /** 注册内置打开实现；传 null 恢复系统浏览器。 */
    @JvmStatic
    fun setOpener(opener: QrCodeUrlOpener?) {
        this.opener = opener
    }

    /**
     * 打开 http(s)。优先已注册 opener，失败或未注册时走系统浏览器。
     */
    @JvmStatic
    fun open(context: Context, url: String, title: String?) {
        val current = opener
        if (current != null) {
            try {
                if (current.open(context, url, title)) {
                    return
                }
            } catch (_: Exception) {
                // 内置页失败时回落系统浏览器
            }
        }
        openSystemBrowser(context, url)
    }

    private fun openSystemBrowser(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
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
}
