package io.coderf.arklab.media.dialog

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.view.WindowInsets
import android.view.WindowManager
import androidx.annotation.StyleRes

/**
 * core-media Dialog 基类：统一横屏 Window 尺寸，与 core-base `BaseDialog` 行为对齐，
 * 但不依赖其他模块。
 *
 * 横屏适配：
 * - inflate 经 [inflateWithHostAdapt] 可选同步宿主 AutoSize 密度
 * - 居中弹窗未 [setWidthRatio] 时默认宽 2/5（竖屏仍 4/5）
 * - 底部 Sheet：横屏约 1/2 宽，垂直位置不变（BOTTOM 仍贴底），并补水平居中
 * - 横屏左侧 DisplayCutout 会使水平居中落在安全区中心而偏右，
 *   在 [applyWindowLayout] 与 [show] 中用 `lp.x = -(left-right)/2` 拉回全屏几何中心
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/9/23
 * @updated 2026/12/1
 */
abstract class MediaBaseDialog(
    context: Context,
    @StyleRes themeResId: Int
) : Dialog(context, themeResId) {

  /** 竖屏居中弹窗默认宽度占屏幕比例：4/5 */
    protected companion object {
        const val DEFAULT_WIDTH_NUMERATOR = 4
        const val DEFAULT_WIDTH_DENOMINATOR = 5

        /** 横屏居中弹窗默认宽度占屏幕比例：2/5（未 setWidthRatio 时） */
        const val LANDSCAPE_WIDTH_NUMERATOR = 2
        const val LANDSCAPE_WIDTH_DENOMINATOR = 5

        /** 横屏底部/选择类弹窗默认宽度占屏幕比例：1/2 */
        const val LANDSCAPE_SHEET_WIDTH_NUMERATOR = 1
        const val LANDSCAPE_SHEET_WIDTH_DENOMINATOR = 2

        /**
         * 当前 Context 对应的 Activity 是否仍可用于展示 Dialog。
         */
        @JvmStatic
        fun canShow(context: Context?): Boolean {
            if (context == null) {
                return false
            }
            if (context is Activity) {
                return !context.isFinishing && !context.isDestroyed
            }
            return true
        }

        private fun needsHorizontalCutoutCompensation(gravity: Int): Boolean {
            val horizontal = gravity and Gravity.HORIZONTAL_GRAVITY_MASK
            return horizontal == 0 || horizontal == Gravity.CENTER_HORIZONTAL
        }
    }

    @JvmField
    protected val layoutInflater: LayoutInflater = LayoutInflater.from(context)
    protected var outSide: Boolean = true

    /** 居中弹窗宽度分子/分母；未自定义时竖屏 4/5、横屏 2/5 */
    protected var widthNumerator: Int = DEFAULT_WIDTH_NUMERATOR
    protected var widthDenominator: Int = DEFAULT_WIDTH_DENOMINATOR

    /** 是否调用过 [setWidthRatio]，为 true 时不再自动套横屏默认宽 */
    private var widthRatioCustomized = false

    /**
     * 横屏 inflate 前可选同步宿主密度；竖屏不改密度。
     * 子类请用本方法替代直接 `XxxBinding.inflate(...)`。
     */
    protected fun <T> inflateWithHostAdapt(
        inflate: MediaDialogHostAdaptHelper.InflateAction<T>
    ): T = MediaDialogHostAdaptHelper.inflateWithHostAdapt(context, inflate)

    /** 当前是否横屏。 */
    protected fun isLandscape(): Boolean =
        context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    /**
     * 读取当前 Activity 窗口的左右 systemBars / displayCutout inset（px）。
     * API < 30 或拿不到 Activity 时返回 {0, 0}。
     *
     * @return int[2]：{leftInset, rightInset}
     */
    protected fun resolveHorizontalSystemInsets(): IntArray {
        var left = 0
        var right = 0
        val activity = MediaDialogHostAdaptHelper.activityFrom(context)
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = activity.windowManager.currentWindowMetrics
            val sys = wm.windowInsets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            left = sys.left
            right = sys.right
        }
        return intArrayOf(left, right)
    }

    /**
     * 当前用于算弹窗宽度的全屏宽（优先 WindowMetrics.bounds，否则 DisplayMetrics.widthPixels）。
     */
    protected fun resolveScreenWidthPx(): Int {
        val activity = MediaDialogHostAdaptHelper.activityFrom(context)
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return activity.windowManager.currentWindowMetrics.bounds.width()
        }
        return context.applicationContext.resources.displayMetrics.widthPixels
    }

    /**
     * 自定义居中弹窗宽度占屏比。设置后不再自动套用横屏默认 2/5。
     * 竖屏默认 4/5；未调用时横屏自动 2/5。
     */
    open fun setWidthRatio(widthNumerator: Int, widthDenominator: Int): MediaBaseDialog {
        if (widthNumerator > 0 && widthDenominator > 0) {
            this.widthNumerator = widthNumerator
            this.widthDenominator = widthDenominator
            widthRatioCustomized = true
        }
        return this
    }

    /**
     * 应用居中弹窗 Window：未自定义时竖屏 4/5、横屏 2/5。
     */
    protected fun applyCenterWindow() {
        var num = widthNumerator
        var den = widthDenominator
        if (!widthRatioCustomized && isLandscape()) {
            num = LANDSCAPE_WIDTH_NUMERATOR
            den = LANDSCAPE_WIDTH_DENOMINATOR
        }
        applyCenterWindow(num, den)
    }

    /**
     * 应用居中弹窗 Window，自定义宽度比例（numerator / denominator）。
     * 宽度按全屏宽；水平 cutout 补偿由 [applyWindowLayout] 统一处理。
     */
    protected fun applyCenterWindow(widthNumerator: Int, widthDenominator: Int) {
        var width = ViewGroup.LayoutParams.MATCH_PARENT
        if (widthNumerator > 0 && widthDenominator > 0) {
            width = resolveScreenWidthPx() * widthNumerator / widthDenominator
        }
        applyWindowLayout(Gravity.CENTER, width, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    /** 底部全宽弹窗 layout。横屏自动收窄宽度，仍从底部弹出。 */
    protected fun applyBottomWindowLayout() {
        applyBottomWindowLayout(Gravity.BOTTOM)
    }

    /**
     * 底部弹窗 layout，可指定 gravity。
     * 横屏自动收窄宽度（约 1/2），垂直位置保持原 gravity（BOTTOM 仍贴底）。
     */
    protected fun applyBottomWindowLayout(gravity: Int) {
        if (isLandscape()) {
            applyWindowLayout(
                resolveLandscapeSheetGravity(gravity),
                resolveLandscapeSheetWidthPx(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            return
        }
        applyWindowLayout(
            gravity,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    /** 横屏 Sheet / 选择类弹窗宽度（约屏宽 1/2）。 */
    protected fun resolveLandscapeSheetWidthPx(): Int =
        resolveScreenWidthPx() * LANDSCAPE_SHEET_WIDTH_NUMERATOR / LANDSCAPE_SHEET_WIDTH_DENOMINATOR

    /** 横屏收窄宽度后的有效 gravity。 */
    protected fun resolveLandscapeSheetGravity(gravity: Int): Int {
        val horizontal = gravity and Gravity.HORIZONTAL_GRAVITY_MASK
        if (horizontal == 0 || horizontal == Gravity.FILL_HORIZONTAL) {
            return gravity or Gravity.CENTER_HORIZONTAL
        }
        return gravity
    }

    /**
     * 横屏左侧 cutout 会让水平居中相对全屏几何中心右偏 `(left-right)/2`。
     * 用 `lp.x` 拉回，不改变垂直弹出位置。
     */
    protected fun applyHorizontalCutoutOffset(lp: WindowManager.LayoutParams) {
        if (!needsHorizontalCutoutCompensation(lp.gravity)) {
            return
        }
        val insets = resolveHorizontalSystemInsets()
        lp.x = -(insets[0] - insets[1]) / 2
    }

    /**
     * 仅设置 Window 的 layout 与 gravity，不改动背景。
     */
    protected fun applyWindowLayout(gravity: Int, width: Int, height: Int) {
        val dialogWindow = window ?: return
        val lp = dialogWindow.attributes
        lp.gravity = gravity
        lp.x = 0
        lp.y = 0
        lp.width = width
        lp.height = height
        applyHorizontalCutoutOffset(lp)
        dialogWindow.attributes = lp
    }

    /** 设置是否允许点击外部 / 返回键取消。 */
    protected fun applyCancelableOutside(cancelable: Boolean) {
        outSide = cancelable
        setCancelable(cancelable)
        setCanceledOnTouchOutside(cancelable)
    }

    open fun setCanOutSide(outSide: Boolean): MediaBaseDialog {
        this.outSide = outSide
        return this
    }

    /**
     * ActionSheet 用户点了业务项：标记「非空白关闭」、关闭弹窗后再执行回调。
     */
    protected fun dismissAfterUserAction(action: Runnable?) {
        ActionSheetDismissTracker.markUserChoseAction(this)
        if (isShowing) {
            dismiss()
        }
        action?.run()
    }

    override fun show() {
        if (!canShow(context)) {
            return
        }
        window?.let { dialogWindow ->
            val lp = dialogWindow.attributes
            applyHorizontalCutoutOffset(lp)
            dialogWindow.attributes = lp
        }
        super.show()
    }
}