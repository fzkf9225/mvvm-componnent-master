package io.coderf.arklab.common.inter

import android.content.Context

/**
 * 应用内打开页面（如 Banner 内链）。未注册时由调用方自行回落系统浏览器。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
fun interface InternalPageOpener {

    /**
     * @return true 表示已打开
     */
    fun open(context: Context, url: String, title: String?): Boolean
}
