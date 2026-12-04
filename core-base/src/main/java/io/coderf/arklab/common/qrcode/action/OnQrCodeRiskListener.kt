package io.coderf.arklab.common.qrcode.action

import io.coderf.arklab.common.qrcode.model.QrCodeHit

/**
 * 黑名单命中后的风险处理。
 *
 * 仅在总监听器未消费、且默认处理仍开启时调用。
 * 白名单、打开前确认和普通打开不会进入这里。
 *
 * @return true 表示业务已处理，不再弹出默认风险说明；false 使用默认阻止打开。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 11:29
 * @updated 2026/12/4 14:14
 */
fun interface OnQrCodeRiskListener {
    fun onQrCodeRisk(hit: QrCodeHit): Boolean
}
