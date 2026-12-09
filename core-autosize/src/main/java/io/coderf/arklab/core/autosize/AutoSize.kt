package io.coderf.arklab.core.autosize

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Looper
import io.coderf.arklab.core.autosize.external.ExternalAdaptInfo
import io.coderf.arklab.core.autosize.internal.DensityApplier
import io.coderf.arklab.core.autosize.internal.DensityCalculator
import io.coderf.arklab.core.autosize.util.AutoSizeLog
import java.util.Locale
import androidx.core.net.toUri

/**
 * 屏幕适配核心入口。原理见今日头条密度适配方案。
 * 应用到 [Activity] 后，其下 Fragment / Dialog / 自定义 View 均生效；
 * 某页不想适配请实现 [CancelAdapt]。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/8 19:20
 */
object AutoSize {

    @JvmStatic
    fun checkInit(): Boolean = AutoSizeConfig.getInstance().getInitDensity() != -1f

    /**
     * InitProvider 异常未初始化时，可在 [Application.onCreate] 中调用。
     */
    @JvmStatic
    fun checkAndInit(application: Application) {
        if (!checkInit()) {
            AutoSizeConfig.getInstance()
                .setLog(true)
                .init(application)
                .setUseDeviceSize(false)
        }
    }

    @JvmStatic
    fun autoConvertDensityOfGlobal(activity: Activity) {
        if (AutoSizeConfig.getInstance().isBaseOnWidth()) {
            autoConvertDensityBaseOnWidth(
                activity,
                AutoSizeConfig.getInstance().getDesignWidthInDp().toFloat(),
            )
        } else {
            autoConvertDensityBaseOnHeight(
                activity,
                AutoSizeConfig.getInstance().getDesignHeightInDp().toFloat(),
            )
        }
    }

    @JvmStatic
    fun autoConvertDensityOfCustomAdapt(activity: Activity, customAdapt: CustomAdapt?) {
        requireNotNull(customAdapt) { "customAdapt == null" }
        var sizeInDp = customAdapt.getSizeInDp()
        if (sizeInDp <= 0) {
            sizeInDp = if (customAdapt.isBaseOnWidth()) {
                AutoSizeConfig.getInstance().getDesignWidthInDp().toFloat()
            } else {
                AutoSizeConfig.getInstance().getDesignHeightInDp().toFloat()
            }
        }
        autoConvertDensity(activity, sizeInDp, customAdapt.isBaseOnWidth())
    }

    @JvmStatic
    fun autoConvertDensityOfExternalAdaptInfo(
        activity: Activity,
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
        autoConvertDensity(activity, sizeInDp, externalAdaptInfo.isBaseOnWidth())
    }

    @JvmStatic
    fun autoConvertDensityBaseOnWidth(activity: Activity, designWidthInDp: Float) {
        autoConvertDensity(activity, designWidthInDp, true)
    }

    @JvmStatic
    fun autoConvertDensityBaseOnHeight(activity: Activity, designHeightInDp: Float) {
        autoConvertDensity(activity, designHeightInDp, false)
    }

    @JvmStatic
    fun autoConvertDensity(activity: Activity?, sizeInDp: Float, isBaseOnWidth: Boolean) {
        requireNotNull(activity) { "activity == null" }
        checkMainThread()

        val landscape = DensityCalculator.isLandscape(activity.resources)
        val info = DensityCalculator.compute(sizeInDp, isBaseOnWidth, landscape)
        DensityApplier.applyToActivity(activity, info)

        val subunitsDesignSize = run {
            val raw = if (isBaseOnWidth) {
                AutoSizeConfig.getInstance().getUnitsManager().getDesignWidth()
            } else {
                AutoSizeConfig.getInstance().getUnitsManager().getDesignHeight()
            }
            if (raw > 0f) raw else sizeInDp
        }
        AutoSizeLog.d(
            String.format(
                Locale.ENGLISH,
                "The %s has been adapted! \n%s Info: isBaseOnWidth = %s, %s = %f, %s = %f, " +
                    "targetDensity = %f, targetScaledDensity = %f, targetDensityDpi = %d, " +
                    "targetXdpi = %f, targetScreenWidthDp = %d, targetScreenHeightDp = %d",
                activity.javaClass.name,
                activity.javaClass.simpleName,
                isBaseOnWidth,
                if (isBaseOnWidth) "designWidthInDp" else "designHeightInDp",
                sizeInDp,
                if (isBaseOnWidth) "designWidthInSubunits" else "designHeightInSubunits",
                subunitsDesignSize,
                info.density,
                info.scaledDensity,
                info.densityDpi,
                info.xdpi,
                info.screenWidthDp,
                info.screenHeightDp,
            ),
        )
    }

    @JvmStatic
    fun isLandScape(activity: Activity): Boolean {
        val configuration: Configuration? = activity.resources.configuration
        return configuration?.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    @JvmStatic
    fun cancelAdapt(activity: Activity) {
        checkMainThread()
        DensityApplier.cancelAdapt(activity)
    }

    /**
     * 多进程适配：在自定义 [Application.onCreate] 中调用。
     */
    @JvmStatic
    fun initCompatMultiProcess(context: Context) {
        context.contentResolver.query(
            "content://${context.packageName}.autosize-init-provider".toUri(),
            null,
            null,
            null,
            null,
        )?.close()
    }

    private fun checkMainThread() {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "Not in applications main thread"
        }
    }
}
