package io.coderf.arklab.webview

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import io.coderf.arklab.common.api.CapabilityRegistry
import io.coderf.arklab.common.api.QrCodeUrlOpenerRegistry
import io.coderf.arklab.common.inter.InternalPageOpener

/**
 * WebView 模块自动注册内置页打开与识码链接打开。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 11:20
 */
class WebViewInitProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        CapabilityRegistry.setInternalPageOpener(InternalPageOpener { context, url, title ->
            WebViewHelper.show(context, WebViewConfig.create(url).setTitle(title ?: ""))
            true
        })
        QrCodeUrlOpenerRegistry.setOpener { context, url, title ->
            WebViewHelper.show(
                context,
                WebViewConfig.create(url).setTitle(title ?: ""),
            )
            true
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
