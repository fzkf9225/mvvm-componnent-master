package io.coderf.arklab.core.autosize.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.graphics.Point
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowInsets
import android.view.WindowManager
import androidx.annotation.NonNull
import androidx.annotation.Nullable

/**
 * 屏幕尺寸工具：API 30+ 优先 WindowMetrics，低版本回退 Display。
 * 传入 Activity 时取当前窗口（利于分屏）；非可视 Context 取默认显示区域。
 * `useDeviceSize=false` 时可通过 [getContentHeight] 用 Insets 估算可用高度。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 */
object ScreenUtils {

    /**
     * 状态栏高度。优先当前窗口 insets，回退系统 dimen。
     */
    @JvmStatic
    @JvmOverloads
    fun getStatusBarHeight(context: Context? = null): Int {
        if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val wm = context.getSystemService(WindowManager::class.java)
                if (wm != null) {
                    val top = wm.currentWindowMetrics.windowInsets
                        .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
                        .top
                    if (top > 0) {
                        return top
                    }
                }
            } catch (_: Exception) {
            }
        }
        return statusBarHeightFromSystem()
    }

    /**
     * 导航栏高度（px）。手势导航时多为底部细条。
     */
    @JvmStatic
    fun getNavigationBarHeight(context: Context): Int {
        if (Settings.Global.getInt(context.contentResolver, "force_fsg_nav_bar", 0) != 0) {
            return 0
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val wm = context.getSystemService(WindowManager::class.java)
                if (wm != null) {
                    val nav = wm.currentWindowMetrics.windowInsets
                        .getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
                        .bottom
                    if (nav >= 0) {
                        return nav
                    }
                }
            } catch (_: Exception) {
            }
        }
        val realHeight = getRawScreenSize(context)[1]
        val displayHeight = getScreenSize(context)[1]
        return (realHeight - displayHeight).coerceAtLeast(0)
    }

    /**
     * 当前窗口可用于适配的内容区高度（px）：bounds 高减去状态栏（及可选导航栏占用）。
     * Insets 不可用时回退 `screenHeight - statusBarHeight`。
     */
    @JvmStatic
    fun getContentHeight(context: Context, excludeNavigationBar: Boolean = false): Int {
        val size = getScreenSize(context)
        val fullHeight = size[1]
        if (fullHeight <= 0) {
            return 0
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val wm = context.getSystemService(WindowManager::class.java)
                if (wm != null) {
                    val metrics = wm.currentWindowMetrics
                    val bounds = metrics.bounds
                    val insets = metrics.windowInsets
                    var top = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
                    if (top <= 0) {
                        top = insets.getInsetsIgnoringVisibility(
                            WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout(),
                        ).top
                    }
                    var bottom = 0
                    if (excludeNavigationBar) {
                        bottom = insets.getInsetsIgnoringVisibility(
                            WindowInsets.Type.navigationBars(),
                        ).bottom
                    }
                    val content = bounds.height() - top - bottom
                    if (content > 0) {
                        return content
                    }
                }
            } catch (_: Exception) {
            }
        }
        val status = getStatusBarHeight(context)
        return (fullHeight - status).coerceAtLeast(0)
    }

    /**
     * 当前可用于适配的屏幕尺寸（px）。
     */
    @JvmStatic
    fun getScreenSize(context: Context): IntArray {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val wm = context.getSystemService(WindowManager::class.java)
                if (wm != null) {
                    val bounds = wm.currentWindowMetrics.bounds
                    val size = intArrayOf(bounds.width(), bounds.height())
                    if (size[0] > 0 && size[1] > 0) {
                        return size
                    }
                }
            } catch (_: Exception) {
            }
        }
        return getScreenSizeLegacy(context)
    }

    /**
     * 设备物理全屏尺寸（含系统栏区域）。
     */
    @JvmStatic
    fun getRawScreenSize(context: Context): IntArray {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val wm = context.getSystemService(WindowManager::class.java)
                if (wm != null) {
                    val bounds = wm.maximumWindowMetrics.bounds
                    val size = intArrayOf(bounds.width(), bounds.height())
                    if (size[0] > 0 && size[1] > 0) {
                        return size
                    }
                }
            } catch (_: Exception) {
            }
        }
        return getRawScreenSizeLegacy(context)
    }

    @JvmStatic
    fun getHeightOfNavigationBar(context: Context): Int {
        return getNavigationBarHeight(context)
    }

    @SuppressLint("InternalInsetResource")
    private fun statusBarHeightFromSystem(): Int {
        try {
            val resourceId = Resources.getSystem()
                .getIdentifier("status_bar_height", "dimen", "android")
            if (resourceId > 0) {
                return Resources.getSystem().getDimensionPixelSize(resourceId)
            }
        } catch (e: Resources.NotFoundException) {
            e.printStackTrace()
        }
        return 0
    }

    @Suppress("DEPRECATION")
    private fun getScreenSizeLegacy(context: Context): IntArray {
        val w = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d: Display = w.defaultDisplay
        val metrics = DisplayMetrics()
        d.getMetrics(metrics)
        return intArrayOf(metrics.widthPixels, metrics.heightPixels)
    }

    @Suppress("DEPRECATION")
    private fun getRawScreenSizeLegacy(context: Context): IntArray {
        val w = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d: Display = w.defaultDisplay
        val metrics = DisplayMetrics()
        d.getMetrics(metrics)
        var widthPixels = metrics.widthPixels
        var heightPixels = metrics.heightPixels
        try {
            val realSize = Point()
            Display::class.java.getMethod("getRealSize", Point::class.java).invoke(d, realSize)
            widthPixels = realSize.x
            heightPixels = realSize.y
        } catch (_: Exception) {
        }
        return intArrayOf(widthPixels, heightPixels)
    }
}
