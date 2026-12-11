package io.coderf.arklab.common.webview.error

import android.webkit.WebViewClient
import java.util.Locale

/**
 * core-base 内置 WebView 错误静态页（assets）路径约定。
 *
 * <p>页面位于 `assets/arklab_webview/`，经 WebViewAssetLoader 以虚拟 https 加载。
 * 业务可用 [io.coderf.arklab.common.webview.WebViewConfig.setErrorPageNetwork] 等覆盖指向。</p>
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/12/11 8:40
 * @updated 2026/12/11 14:20
 */
object WebViewErrorPages {

    const val ASSET_DIR: String = "arklab_webview"

    /** 无网络 / DNS / 连接失败 / 超时 */
    const val NETWORK: String = "$ASSET_DIR/error_network.html"

    /** HTTP 404 */
    const val NOT_FOUND: String = "$ASSET_DIR/error_not_found.html"

    /** HTTP 5xx 等服务端错误 */
    const val SERVER: String = "$ASSET_DIR/error_server.html"

    /** 其它加载失败、SSL 等 */
    const val GENERIC: String = "$ASSET_DIR/error_generic.html"

    /** 错误页内重试：同域绝对路径（相对当前虚拟 https 源） */
    const val RETRY_HTTPS_PATH: String = "/__arklab_webview_retry__"

    /** 错误页内重试协议（兼容） */
    const val RETRY_SCHEME: String = "arklab"

    const val RETRY_HOST: String = "webview"

    const val RETRY_PATH: String = "/retry"

    @JvmStatic
    fun isRetryUri(scheme: String?, host: String?, path: String?): Boolean {
        val normalized = normalizePath(path)
        if ("http".equals(scheme, ignoreCase = true) || "https".equals(scheme, ignoreCase = true)) {
            return RETRY_HTTPS_PATH.equals(normalized, ignoreCase = true)
        }
        if (!RETRY_SCHEME.equals(scheme, ignoreCase = true)) {
            return false
        }
        if (!RETRY_HOST.equals(host, ignoreCase = true)) {
            return false
        }
        return RETRY_PATH.equals(normalized, ignoreCase = true)
    }

    private fun normalizePath(path: String?): String {
        return when {
            path.isNullOrEmpty() -> "/"
            path.startsWith("/") -> path
            else -> "/$path"
        }
    }

    @JvmStatic
    fun isBuiltinErrorAssetUrl(url: String?): Boolean {
        if (url.isNullOrEmpty()) {
            return false
        }
        return url.contains("/assets/$ASSET_DIR/error_")
    }

    @JvmStatic
    fun forWebViewError(errorCode: Int): String {
        return when (errorCode) {
            WebViewClient.ERROR_HOST_LOOKUP,
            WebViewClient.ERROR_CONNECT,
            WebViewClient.ERROR_TIMEOUT,
            WebViewClient.ERROR_IO,
            WebViewClient.ERROR_PROXY_AUTHENTICATION,
            WebViewClient.ERROR_FAILED_SSL_HANDSHAKE,
            -> NETWORK
            WebViewClient.ERROR_UNSUPPORTED_SCHEME,
            WebViewClient.ERROR_UNSUPPORTED_AUTH_SCHEME,
            WebViewClient.ERROR_AUTHENTICATION,
            WebViewClient.ERROR_FILE,
            WebViewClient.ERROR_FILE_NOT_FOUND,
            WebViewClient.ERROR_TOO_MANY_REQUESTS,
            -> GENERIC
            else -> GENERIC
        }
    }

    @JvmStatic
    fun forHttpStatus(statusCode: Int): String {
        return when {
            statusCode == 404 || statusCode == 410 -> NOT_FOUND
            statusCode in 500..599 -> SERVER
            statusCode in 400..499 -> GENERIC
            else -> GENERIC
        }
    }

    @JvmStatic
    @JvmOverloads
    fun shouldReplaceHttpError(
        statusCode: Int,
        mimeType: String?,
        replaceHtmlDocument: Boolean = false,
    ): Boolean {
        if (statusCode < 400) {
            return false
        }
        if (isRenderableHtmlMime(mimeType)) {
            return replaceHtmlDocument
        }
        if (mimeType.isNullOrBlank()) {
            return false
        }
        return true
    }

    @JvmStatic
    fun isRenderableHtmlMime(mimeType: String?): Boolean {
        if (mimeType.isNullOrBlank()) {
            return false
        }
        val mime = mimeType.lowercase(Locale.US).substringBefore(';').trim()
        return mime == "text/html" || mime == "application/xhtml+xml"
    }
}
