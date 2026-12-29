package io.coderf.arklab.gnss.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RoundRectShape

/**
 * 模块内 UI 绘制辅助：dp 换算、代码构建圆角矩形背景等。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2017/6/15
 * @updated 2026/12/29 10:38
 */
object UiUtil {

    /**
     * 创建支持自定义四个角的圆角矩形 Drawable。
     */
    @JvmStatic
    fun createRectDrawable(
        color: Int,
        topLeftRadius: Float,
        topRightRadius: Float,
        bottomRightRadius: Float,
        bottomLeftRadius: Float,
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadii = floatArrayOf(
                topLeftRadius, topLeftRadius,
                topRightRadius, topRightRadius,
                bottomRightRadius, bottomRightRadius,
                bottomLeftRadius, bottomLeftRadius,
            )
        }
    }

    /**
     * 创建一个圆角矩形 Drawable。
     */
    @JvmStatic
    fun createRectDrawable(
        color: Int,
        width: Int,
        height: Int,
        cornerRadius: Float,
    ): ShapeDrawable {
        val radii = floatArrayOf(
            cornerRadius, cornerRadius,
            cornerRadius, cornerRadius,
            cornerRadius, cornerRadius,
            cornerRadius, cornerRadius,
        )
        return ShapeDrawable(RoundRectShape(radii, null, null)).apply {
            paint.color = color
            paint.isAntiAlias = true
            intrinsicWidth = width
            intrinsicHeight = height
        }
    }

    /** 创建矩形 Drawable（无圆角）。 */
    @JvmStatic
    fun createRectDrawable(color: Int, width: Int, height: Int): ShapeDrawable {
        return createRectDrawable(color, width, height, 0f)
    }

    /** 将 dp 转换为 px。 */
    @JvmStatic
    fun dp2px(context: Context, dipValue: Float): Int {
        val scale = context.resources.displayMetrics.density
        return (dipValue * scale + 0.5f).toInt()
    }
}
