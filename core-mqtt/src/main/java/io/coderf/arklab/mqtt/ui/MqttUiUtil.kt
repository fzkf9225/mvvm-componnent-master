package io.coderf.arklab.mqtt.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable

/**
 * 模块内 UI 绘制辅助：dp 换算、代码构建圆角矩形背景。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:36
 */
object MqttUiUtil {

    /**
     * 创建四角圆角矩形 Drawable。
     *
     * @param color 填充色
     * @param topLeftRadius 左上圆角 px
     * @param topRightRadius 右上圆角 px
     * @param bottomRightRadius 右下圆角 px
     * @param bottomLeftRadius 左下圆角 px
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

    /** 将 dp 转换为 px。 */
    @JvmStatic
    fun dp2px(context: Context, dipValue: Float): Int {
        val scale = context.resources.displayMetrics.density
        return (dipValue * scale + 0.5f).toInt()
    }
}
