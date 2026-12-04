package io.coderf.arklab.common.qrcode.decode

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.widget.ImageView

/**
 * 从 ImageView 安全取出用于识码的 Bitmap（不回收调用方持有的 bitmap）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 14:14
 */
object QrCodeBitmapUtil {

    @JvmStatic
    fun fromImageView(imageView: ImageView?): Bitmap? {
        if (imageView == null) {
            return null
        }
        val drawable = imageView.drawable ?: return null
        if (drawable is BitmapDrawable) {
            val bitmap = drawable.bitmap
            if (bitmap != null && !bitmap.isRecycled) {
                return bitmap
            }
        }
        val width = when {
            drawable.intrinsicWidth > 0 -> drawable.intrinsicWidth
            imageView.width > 0 -> imageView.width
            else -> return null
        }
        val height = when {
            drawable.intrinsicHeight > 0 -> drawable.intrinsicHeight
            imageView.height > 0 -> imageView.height
            else -> return null
        }
        return try {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, width, height)
            drawable.draw(canvas)
            bitmap
        } catch (_: Exception) {
            null
        }
    }
}
