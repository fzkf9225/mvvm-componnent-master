package io.coderf.arklab.core.autosize.internal

import android.content.res.Configuration
import android.content.res.Resources
import android.util.SparseArray
import io.coderf.arklab.core.autosize.AutoSizeConfig
import io.coderf.arklab.core.autosize.util.DisplayMetricsInfo
import io.coderf.arklab.core.autosize.util.FontScaleCompat
import kotlin.math.roundToInt

/**
 * 今日头条 density 计算与缓存（AutoSize / AutoSizeCompat 共用）。
 *
 * @author fz
 * @version 1.1
 * @since 1.1
 * @created 2026/12/9 9:50
 */
internal object DensityCalculator {
    private const val MODE_SHIFT = 30
    private const val MODE_MASK = 0x3 shl MODE_SHIFT
    private const val MODE_ON_WIDTH = 1 shl MODE_SHIFT
    private const val MODE_DEVICE_SIZE = 2 shl MODE_SHIFT

    private val cache = SparseArray<DisplayMetricsInfo>()

    @JvmStatic
    fun clearCache() {
        cache.clear()
    }

    /**
     * 横屏时宽高基准轴对调：以宽适配时用短边像素，避免横屏把「设计宽」映射到长边导致放大失控。
     */
    @JvmStatic
    fun resolveBasePixels(
        isBaseOnWidth: Boolean,
        landscape: Boolean,
        screenWidth: Int,
        screenHeight: Int,
    ): Int {
        return if (isBaseOnWidth) {
            if (landscape) screenHeight else screenWidth
        } else {
            if (landscape) screenWidth else screenHeight
        }
    }

    @JvmStatic
    fun isLandscape(resources: Resources): Boolean {
        return resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    /**
     * 计算目标 density / scaledDensity / xdpi / screenDp；带 generation 的缓存。
     */
    @JvmStatic
    fun compute(sizeInDp: Float, isBaseOnWidth: Boolean, landscape: Boolean): DisplayMetricsInfo {
        val config = AutoSizeConfig.getInstance()
        var subunitsDesignSize = if (isBaseOnWidth) {
            config.getUnitsManager().getDesignWidth()
        } else {
            config.getUnitsManager().getDesignHeight()
        }
        if (subunitsDesignSize <= 0f) {
            subunitsDesignSize = sizeInDp
        }

        val screenWidth = config.getScreenWidth()
        val screenHeight = config.getScreenHeight()
        val screenSize = if (isBaseOnWidth) screenWidth else screenHeight
        val generation = config.getMetricsGeneration()

        var key = (
            ((sizeInDp + subunitsDesignSize + screenSize + generation) *
                    config.getInitScaledDensity()).roundToInt() and MODE_MASK.inv()
            )
        key = if (isBaseOnWidth) key or MODE_ON_WIDTH else key and MODE_ON_WIDTH.inv()
        key = if (config.isUseDeviceSize()) {
            key or MODE_DEVICE_SIZE
        } else {
            key and MODE_DEVICE_SIZE.inv()
        }

        cache.get(key)?.let { return it }

        val basePixels = resolveBasePixels(isBaseOnWidth, landscape, screenWidth, screenHeight)
        val targetDensity = basePixels * 1.0f / sizeInDp
        val targetScaledDensity = FontScaleCompat.resolveTargetScaledDensity(targetDensity)
        val targetDensityDpi = (targetDensity * 160).toInt()
        val targetScreenWidthDp = (screenWidth / targetDensity).toInt()
        val targetScreenHeightDp = (screenHeight / targetDensity).toInt()
        val targetXdpi = basePixels * 1.0f / subunitsDesignSize

        val info = DisplayMetricsInfo(
            targetDensity,
            targetDensityDpi,
            targetScaledDensity,
            targetXdpi,
            targetScreenWidthDp,
            targetScreenHeightDp,
        )
        cache.put(key, info)
        return info
    }
}
