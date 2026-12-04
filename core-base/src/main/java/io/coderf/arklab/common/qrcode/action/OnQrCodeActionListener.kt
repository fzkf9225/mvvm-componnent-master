package io.coderf.arklab.common.qrcode.action

import io.coderf.arklab.common.qrcode.model.QrCodeHit

/**
 * 识码结果点击回调。
 *
 * @return true 表示业务已消费，跳过默认处理；false 回落默认（若未关闭）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 14:14
 */
fun interface OnQrCodeActionListener {
    fun onQrCodeAction(hit: QrCodeHit): Boolean
}
