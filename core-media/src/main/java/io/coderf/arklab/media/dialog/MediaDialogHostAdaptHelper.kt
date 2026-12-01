package io.coderf.arklab.media.dialog

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.util.DisplayMetrics

/**
 * Dialog 横屏 inflate 密度对齐：运行时若 classpath 存在 core-autosize 的 AutoSize / CustomAdapt，
 * 则跟随宿主密度，避免今日头条适配下字号/高度异常；否则直接 inflate。
 *
 * 本模块不编译依赖 core-autosize，通过反射可选接入。竖屏不改密度。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/9/23
 * @updated 2026/12/1
 */
object MediaDialogHostAdaptHelper {

    /** 无 CustomAdapt 时横屏回退设计宽（与全局默认一致） */
    const val DEFAULT_DIALOG_ADAPT_SIZE_DP = 360f

    private const val CUSTOM_ADAPT = "io.coderf.arklab.core.autosize.CustomAdapt"
    private const val AUTO_SIZE_COMPAT = "io.coderf.arklab.core.autosize.AutoSizeCompat"

    fun interface InflateAction<T> {
        fun inflate(): T
    }

    /**
     * 横屏时临时同步宿主密度再 inflate，结束后还原；竖屏直接 inflate。
     */
    @JvmStatic
    fun <T> inflateWithHostAdapt(context: Context, inflate: InflateAction<T>): T {
        val resources = context.resources
        val landscape =
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        var savedMetrics: DisplayMetrics? = null
        var savedConfiguration: Configuration? = null
        if (landscape) {
            savedMetrics = DisplayMetrics().also { it.setTo(resources.displayMetrics) }
            savedConfiguration = Configuration(resources.configuration)
            tryApplyHostDensity(context, resources)
        }
        try {
            return inflate.inflate()
        } finally {
            if (savedMetrics != null) {
                resources.displayMetrics.setTo(savedMetrics)
                savedConfiguration?.let { resources.configuration.setTo(it) }
            }
        }
    }

    /**
     * 可选接入 core-base AutoSize；不在 classpath 时静默跳过。
     */
    private fun tryApplyHostDensity(context: Context, resources: Resources) {
        try {
            val customAdaptClass = Class.forName(CUSTOM_ADAPT)
            val autoSizeCompatClass = Class.forName(AUTO_SIZE_COMPAT)
            val activity = activityFrom(context)
            if (activity != null && customAdaptClass.isInstance(activity)) {
                val method = autoSizeCompatClass.getMethod(
                    "autoConvertDensityOfCustomAdapt",
                    Resources::class.java,
                    customAdaptClass
                )
                method.invoke(null, resources, activity)
            } else {
                val method = autoSizeCompatClass.getMethod(
                    "autoConvertDensity",
                    Resources::class.java,
                    Float::class.javaPrimitiveType,
                    Boolean::class.javaPrimitiveType
                )
                method.invoke(null, resources, DEFAULT_DIALOG_ADAPT_SIZE_DP, false)
            }
        } catch (_: Throwable) {
            // core-media 独立使用或未集成 AutoSize 时不做密度转换
        }
    }

    @JvmStatic
    fun activityFrom(context: Context?): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) {
                return ctx
            }
            ctx = ctx.baseContext
        }
        return null
    }
}