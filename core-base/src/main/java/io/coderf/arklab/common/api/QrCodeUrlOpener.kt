package io.coderf.arklab.common.api

import android.content.Context

/**
 * 识码打开 http(s) 的 SPI。
 *
 * 默认由系统浏览器打开；接入 WebView 模块后可注册内置页实现。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
fun interface QrCodeUrlOpener {

    /**
     * 打开链接。
     *
     * @param context 上下文
     * @param url     http(s) 地址
     * @param title   建议标题，可空
     * @return true 表示已处理
     */
    fun open(context: Context, url: String, title: String?): Boolean
}
