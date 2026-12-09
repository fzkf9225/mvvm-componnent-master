package io.coderf.arklab.core.autosize.util

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.util.TypedValue

/**
 * AndroidAutoSize 常用工具。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/25 15:24
 */
object AutoSizeUtils {

    @JvmStatic
    fun dp2px(context: Context, value: Float): Int {
        return (TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics,
        ) + 0.5f).toInt()
    }

    @JvmStatic
    fun sp2px(context: Context, value: Float): Int {
        return (TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            value,
            context.resources.displayMetrics,
        ) + 0.5f).toInt()
    }

    @JvmStatic
    fun pt2px(context: Context, value: Float): Int {
        return (TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_PT,
            value,
            context.resources.displayMetrics,
        ) + 0.5f).toInt()
    }

    @JvmStatic
    fun in2px(context: Context, value: Float): Int {
        return (TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_IN,
            value,
            context.resources.displayMetrics,
        ) + 0.5f).toInt()
    }

    @JvmStatic
    fun mm2px(context: Context, value: Float): Int {
        return (TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_MM,
            value,
            context.resources.displayMetrics,
        ) + 0.5f).toInt()
    }

    @JvmStatic
    fun getApplicationByReflect(): Application {
        try {
            @SuppressLint("PrivateApi")
            val activityThread = Class.forName("android.app.ActivityThread")
            val thread = activityThread.getMethod("currentActivityThread").invoke(null)
            val app = activityThread.getMethod("getApplication").invoke(thread)
            requireNotNull(app) { "you should init first" }
            return app as Application
        } catch (e: Exception) {
            e.printStackTrace()
        }
        throw NullPointerException("you should init first")
    }
}
