package io.coderf.arklab.common.qrcode.scan

import io.coderf.arklab.common.qrcode.action.OnQrCodeActionListener
import io.coderf.arklab.common.qrcode.action.OnQrCodeRiskListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * 扫码页短生命周期回调注册表：避免把 Listener 塞进 Intent。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 14:38
 */
object QrScanRiskRegistry {

    const val EXTRA_REQUEST_ID: String = "arklab_qr_scan_request_id"

    private val seq = AtomicLong(1L)
    private val risks = ConcurrentHashMap<Long, OnQrCodeRiskListener>()
    private val actions = ConcurrentHashMap<Long, OnQrCodeActionListener>()

    fun nextRequestId(): Long = seq.getAndIncrement()

    fun put(
        requestId: Long,
        actionListener: OnQrCodeActionListener?,
        riskListener: OnQrCodeRiskListener?,
    ) {
        if (actionListener != null) {
            actions[requestId] = actionListener
        } else {
            actions.remove(requestId)
        }
        if (riskListener != null) {
            risks[requestId] = riskListener
        } else {
            risks.remove(requestId)
        }
    }

    fun takeAction(requestId: Long): OnQrCodeActionListener? = actions.remove(requestId)

    fun peekAction(requestId: Long): OnQrCodeActionListener? = actions[requestId]

    fun takeRisk(requestId: Long): OnQrCodeRiskListener? = risks.remove(requestId)

    fun peekRisk(requestId: Long): OnQrCodeRiskListener? = risks[requestId]

    fun clear(requestId: Long) {
        actions.remove(requestId)
        risks.remove(requestId)
    }
}
