package io.coderf.arklab.core.autosize.internal

import android.app.Activity
import android.content.res.Configuration
import android.content.res.Resources
import android.util.DisplayMetrics
import io.coderf.arklab.core.autosize.AutoSizeConfig
import io.coderf.arklab.core.autosize.unit.Subunits
import io.coderf.arklab.core.autosize.util.DisplayMetricsInfo
import io.coderf.arklab.core.autosize.util.FontScaleCompat

/**
 * 将 [DisplayMetricsInfo] 写入 Resources / DisplayMetrics。
 *
 * @author fz
 * @version 1.1
 * @since 1.1
 * @created 2026/12/9 9:50
 */
internal object DensityApplier {

    @JvmStatic
    fun applyToActivity(activity: Activity, info: DisplayMetricsInfo) {
        val config = AutoSizeConfig.getInstance()
        setDensity(
            activity.resources,
            info.density,
            info.densityDpi,
            info.scaledDensity,
            info.xdpi,
            alsoApplication = !config.isUsePerActivityConfiguration(),
        )
        setScreenSizeDp(
            activity.resources,
            info.screenWidthDp,
            info.screenHeightDp,
            alsoApplication = !config.isUsePerActivityConfiguration(),
        )
        FontScaleCompat.applyFontScaleConfiguration(activity.resources)
    }

    @JvmStatic
    fun applyToResources(resources: Resources, info: DisplayMetricsInfo) {
        val config = AutoSizeConfig.getInstance()
        setDensity(
            resources,
            info.density,
            info.densityDpi,
            info.scaledDensity,
            info.xdpi,
            alsoApplication = !config.isUsePerActivityConfiguration(),
        )
        setScreenSizeDp(
            resources,
            info.screenWidthDp,
            info.screenHeightDp,
            alsoApplication = !config.isUsePerActivityConfiguration(),
        )
        FontScaleCompat.applyFontScaleConfiguration(resources)
    }

    @JvmStatic
    fun cancelAdapt(resources: Resources) {
        val config = AutoSizeConfig.getInstance()
        var initXdpi = config.getInitXdpi()
        when (config.getUnitsManager().getSupportSubunits()) {
            Subunits.PT -> initXdpi /= 72f
            Subunits.MM -> initXdpi /= 25.4f
            else -> Unit
        }
        setDensity(
            resources,
            config.getInitDensity(),
            config.getInitDensityDpi(),
            config.getInitScaledDensity(),
            initXdpi,
            alsoApplication = !config.isUsePerActivityConfiguration(),
        )
        setScreenSizeDp(
            resources,
            config.getInitScreenWidthDp(),
            config.getInitScreenHeightDp(),
            alsoApplication = !config.isUsePerActivityConfiguration(),
        )
    }

    @JvmStatic
    fun cancelAdapt(activity: Activity) {
        cancelAdapt(activity.resources)
    }

    private fun setDensity(
        resources: Resources,
        density: Float,
        densityDpi: Int,
        scaledDensity: Float,
        xdpi: Float,
        alsoApplication: Boolean,
    ) {
        setDensity(resources.displayMetrics, density, densityDpi, scaledDensity, xdpi)
        getMetricsOnMiui(resources)?.let {
            setDensity(it, density, densityDpi, scaledDensity, xdpi)
        }
        if (alsoApplication) {
            val appResources = AutoSizeConfig.getInstance().getApplication().resources
            setDensity(appResources.displayMetrics, density, densityDpi, scaledDensity, xdpi)
            getMetricsOnMiui(appResources)?.let {
                setDensity(it, density, densityDpi, scaledDensity, xdpi)
            }
        }
    }

    private fun setDensity(
        displayMetrics: DisplayMetrics,
        density: Float,
        densityDpi: Int,
        scaledDensity: Float,
        xdpi: Float,
    ) {
        val units = AutoSizeConfig.getInstance().getUnitsManager()
        if (units.isSupportDP()) {
            displayMetrics.density = density
            displayMetrics.densityDpi = densityDpi
        }
        if (units.isSupportSP()) {
            displayMetrics.scaledDensity = scaledDensity
        }
        when (units.getSupportSubunits()) {
            Subunits.NONE -> Unit
            Subunits.PT -> displayMetrics.xdpi = xdpi * 72f
            Subunits.IN -> displayMetrics.xdpi = xdpi
            Subunits.MM -> displayMetrics.xdpi = xdpi * 25.4f
        }
    }

    private fun setScreenSizeDp(
        resources: Resources,
        screenWidthDp: Int,
        screenHeightDp: Int,
        alsoApplication: Boolean,
    ) {
        val units = AutoSizeConfig.getInstance().getUnitsManager()
        if (!units.isSupportDP() || !units.isSupportScreenSizeDP()) {
            return
        }
        applyScreenSize(resources.configuration, screenWidthDp, screenHeightDp)
        if (alsoApplication) {
            applyScreenSize(
                AutoSizeConfig.getInstance().getApplication().resources.configuration,
                screenWidthDp,
                screenHeightDp,
            )
        }
    }

    private fun applyScreenSize(configuration: Configuration, widthDp: Int, heightDp: Int) {
        configuration.screenWidthDp = widthDp
        configuration.screenHeightDp = heightDp
    }

    /**
     * MIUI 等改写 Resources 时的临时 metrics；非 Miui 或字段不可用时返回 null（不反射乱探）。
     */
    private fun getMetricsOnMiui(resources: Resources): DisplayMetrics? {
        val config = AutoSizeConfig.getInstance()
        if (!config.isMiui()) {
            return null
        }
        val field = config.getTmpMetricsField() ?: return null
        return try {
            field.get(resources) as? DisplayMetrics
        } catch (_: Exception) {
            null
        }
    }
}
