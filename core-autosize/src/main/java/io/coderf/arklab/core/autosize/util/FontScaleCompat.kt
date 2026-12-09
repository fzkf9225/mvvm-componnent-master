package io.coderf.arklab.core.autosize.util

import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.util.DisplayMetrics
import io.coderf.arklab.core.autosize.AutoSizeConfig

/**
 * Android 14+ 非线性字体缩放兼容：
 * [DisplayMetrics.scaledDensity] 已不可靠，优先用 [Configuration.fontScale]。
 * 不改变 density 适配主路径，仅修正 sp / 屏蔽系统字体时的计算与 Configuration。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 */
object FontScaleCompat {

    /**
     * 目标 scaledDensity = targetDensity * 本方法返回的字体倍率。
     */
    @JvmStatic
    fun resolveTargetScaledDensity(targetDensity: Float): Float {
        val privateScale = AutoSizeConfig.getInstance().getPrivateFontScale()
        if (privateScale > 0f) {
            return targetDensity * privateScale
        }
        return targetDensity * resolveSystemFontScaleFactor()
    }

    /**
     * 相对设计 density 的字体倍率：exclude 时为 1；API 34+ 读 fontScale；否则用 initScaled/initDensity。
     */
    @JvmStatic
    fun resolveSystemFontScaleFactor(): Float {
        if (AutoSizeConfig.getInstance().isExcludeFontScale()) {
            return 1f
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val fontScale = Resources.getSystem().configuration.fontScale
            return if (fontScale > 0f) fontScale else 1f
        }
        val initDensity = AutoSizeConfig.getInstance().getInitDensity()
        if (initDensity <= 0f) {
            return 1f
        }
        return AutoSizeConfig.getInstance().getInitScaledDensity() / initDensity
    }

    /**
     * API 34+ 在屏蔽系统字体或使用私有倍率时，同步写 [Configuration.fontScale]。
     */
    @JvmStatic
    fun applyFontScaleConfiguration(resources: Resources) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return
        }
        val privateScale = AutoSizeConfig.getInstance().getPrivateFontScale()
        val desired = when {
            privateScale > 0f -> privateScale
            AutoSizeConfig.getInstance().isExcludeFontScale() -> 1f
            else -> return
        }
        setFontScaleIfNeeded(resources.configuration, desired)
        setFontScaleIfNeeded(
            AutoSizeConfig.getInstance().getApplication().resources.configuration,
            desired,
        )
    }

    private fun setFontScaleIfNeeded(configuration: Configuration, desired: Float) {
        if (kotlin.math.abs(configuration.fontScale - desired) > 0.001f) {
            configuration.fontScale = desired
        }
    }
}
