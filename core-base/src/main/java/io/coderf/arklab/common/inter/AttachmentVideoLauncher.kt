package io.coderf.arklab.common.inter

import android.content.Context

/**
 * 打开视频播放页。由 video 模块注册实现。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
fun interface AttachmentVideoLauncher {

    /**
     * @param context 上下文
     * @param path    视频地址或 Uri 字符串
     * @param title   标题，可空
     */
    fun show(context: Context, path: String, title: String?)
}
