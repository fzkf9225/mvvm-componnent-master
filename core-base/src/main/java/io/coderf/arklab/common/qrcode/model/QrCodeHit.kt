package io.coderf.arklab.common.qrcode.model

import android.graphics.RectF

/**
 * 单次识码命中结果。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 14:14
 */
data class QrCodeHit(
    val rawValue: String,
    val formatName: String? = null,
    /** 原图像素坐标系下的大致包围盒；可能为空（解码器未提供定位点） */
    val boundsInBitmap: RectF? = null,
    val sourceKey: String,
)
