package io.coderf.arklab.mqtt.ui

import android.content.Context
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import io.coderf.arklab.mqtt.R

/**
 * core-mqtt 本地轻量 M3 Token 解析。
 *
 * 只覆盖弹窗需要的颜色语义，对齐 core-base `ThemeAttrs` 的用法，但不依赖 core-base。
 * 宿主已套 Material3 Theme 时走 attr；否则用模块内 fallback。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:36
 */
object MqttThemeAttrs {

    /**
     * 从当前主题解析颜色 attr；失败时返回 fallback 资源色。
     */
    @ColorInt
    @JvmStatic
    fun color(context: Context, @AttrRes attr: Int, fallbackRes: Int): Int {
        val value = TypedValue()
        if (context.theme.resolveAttribute(attr, value, true)) {
            if (value.resourceId != 0) {
                return ContextCompat.getColor(context, value.resourceId)
            }
            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT &&
                value.type <= TypedValue.TYPE_LAST_COLOR_INT
            ) {
                return value.data
            }
        }
        return ContextCompat.getColor(context, fallbackRes)
    }

    /** 弹窗表面：略高于 surface 的容器色（对应 M3 surfaceContainerHigh）。 */
    @ColorInt
    @JvmStatic
    fun surfaceContainerHigh(context: Context): Int {
        return color(
            context,
            com.google.android.material.R.attr.colorSurfaceContainerHigh,
            R.color.mqtt_dialog_surface,
        )
    }

    /** 表面上的正文/标题。 */
    @ColorInt
    @JvmStatic
    fun onSurface(context: Context): Int {
        return color(
            context,
            com.google.android.material.R.attr.colorOnSurface,
            R.color.mqtt_dialog_on_surface,
        )
    }

    /** 次要文字、hint。 */
    @ColorInt
    @JvmStatic
    fun onSurfaceVariant(context: Context): Int {
        return color(
            context,
            com.google.android.material.R.attr.colorOnSurfaceVariant,
            R.color.mqtt_dialog_on_surface_variant,
        )
    }

    /** 分割线等弱描边。 */
    @ColorInt
    @JvmStatic
    fun outlineVariant(context: Context): Int {
        return color(
            context,
            com.google.android.material.R.attr.colorOutlineVariant,
            R.color.mqtt_dialog_on_surface_variant,
        )
    }

    /** 主色：进度环等强调。 */
    @ColorInt
    @JvmStatic
    fun primary(context: Context): Int {
        return color(
            context,
            androidx.appcompat.R.attr.colorPrimary,
            R.color.mqtt_dialog_primary,
        )
    }

    /** 错误/退出等警示文字。 */
    @ColorInt
    @JvmStatic
    fun error(context: Context): Int {
        return color(
            context,
            androidx.appcompat.R.attr.colorError,
            R.color.mqtt_exit_red,
        )
    }
}
