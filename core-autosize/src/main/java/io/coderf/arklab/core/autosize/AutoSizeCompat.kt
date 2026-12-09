package io.coderf.arklab.core.autosize

import android.content.res.Resources
import android.os.Looper
import io.coderf.arklab.core.autosize.external.ExternalAdaptInfo
import io.coderf.arklab.core.autosize.internal.DensityApplier
import io.coderf.arklab.core.autosize.internal.DensityCalculator

/**
 * 当适配突然失效时，可重写 [Activity.getResources] 并调用本类对应方法。
 * 与 [AutoSize] 共用计算器，横屏 / xdpi 规则一致。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/8 19:20
 */
object AutoSizeCompat {

    @JvmStatic
    fun autoConvertDensityOfGlobal(resources: Resources) {
        if (AutoSizeConfig.getInstance().isBaseOnWidth()) {
            autoConvertDensityBaseOnWidth(
                resources,
                AutoSizeConfig.getInstance().getDesignWidthInDp().toFloat(),
            )
        } else {
            autoConvertDensityBaseOnHeight(
                resources,
                AutoSizeConfig.getInstance().getDesignHeightInDp().toFloat(),
            )
        }
    }

    @JvmStatic
    fun autoConvertDensityOfCustomAdapt(resources: Resources, customAdapt: CustomAdapt?) {
        requireNotNull(customAdapt) { "customAdapt == null" }
        var sizeInDp = customAdapt.getSizeInDp()
        if (sizeInDp <= 0) {
            sizeInDp = if (customAdapt.isBaseOnWidth()) {
                AutoSizeConfig.getInstance().getDesignWidthInDp().toFloat()
            } else {
                AutoSizeConfig.getInstance().getDesignHeightInDp().toFloat()
            }
        }
        autoConvertDensity(resources, sizeInDp, customAdapt.isBaseOnWidth())
    }

    @JvmStatic
    fun autoConvertDensityOfExternalAdaptInfo(
        resources: Resources,
        externalAdaptInfo: ExternalAdaptInfo?,
    ) {
        requireNotNull(externalAdaptInfo) { "externalAdaptInfo == null" }
        var sizeInDp = externalAdaptInfo.getSizeInDp()
        if (sizeInDp <= 0) {
            sizeInDp = if (externalAdaptInfo.isBaseOnWidth()) {
                AutoSizeConfig.getInstance().getDesignWidthInDp().toFloat()
            } else {
                AutoSizeConfig.getInstance().getDesignHeightInDp().toFloat()
            }
        }
        autoConvertDensity(resources, sizeInDp, externalAdaptInfo.isBaseOnWidth())
    }

    @JvmStatic
    fun autoConvertDensityBaseOnWidth(resources: Resources, designWidthInDp: Float) {
        autoConvertDensity(resources, designWidthInDp, true)
    }

    @JvmStatic
    fun autoConvertDensityBaseOnHeight(resources: Resources, designHeightInDp: Float) {
        autoConvertDensity(resources, designHeightInDp, false)
    }

    @JvmStatic
    fun autoConvertDensity(resources: Resources?, sizeInDp: Float, isBaseOnWidth: Boolean) {
        requireNotNull(resources) { "resources == null" }
        checkMainThread()

        val landscape = DensityCalculator.isLandscape(resources)
        val info = DensityCalculator.compute(sizeInDp, isBaseOnWidth, landscape)
        DensityApplier.applyToResources(resources, info)
    }

    @JvmStatic
    fun cancelAdapt(resources: Resources) {
        checkMainThread()
        DensityApplier.cancelAdapt(resources)
    }

    private fun checkMainThread() {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "Not in applications main thread"
        }
    }
}
