package io.coderf.arklab.common.qrcode.model

/**
 * 一张图的识码结果（可多码）。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 14:14
 */
data class QrCodeScanResult(
    val sourceKey: String,
    val hits: List<QrCodeHit> = emptyList(),
    val fromCache: Boolean = false,
    /** 用于坐标映射的原图宽；多码画框需要 */
    val bitmapWidth: Int = 0,
    /** 用于坐标映射的原图高 */
    val bitmapHeight: Int = 0,
) {
    val hasQrCode: Boolean get() = hits.isNotEmpty()

    val isMulti: Boolean get() = hits.size > 1

    fun firstOrNull(): QrCodeHit? = hits.firstOrNull()
}
