package io.coderf.arklab.mqtt.ui

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.ViewGroup
import androidx.annotation.StyleRes
import io.coderf.arklab.mqtt.R

/**
 * core-mqtt 极简 Dialog 基类：统一 Window 尺寸、居中、圆角背景与外部点击取消。
 *
 * 只服务本模块弹窗，不复制 core-base `BaseDialog` 的横屏 / cutout / Sheet 全套逻辑，
 * 也不依赖 core-base。默认背景对齐工程约定：
 * [MqttThemeAttrs.surfaceContainerHigh] + [DEFAULT_DIALOG_CORNER_DP]（16dp）。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:36
 */
abstract class BaseDialog @JvmOverloads constructor(
    context: Context,
    @StyleRes themeResId: Int = R.style.MqttDialogStyle,
) : Dialog(context, themeResId) {

    /** 是否允许点击外部 / 返回键取消；子类可改默认值 */
    protected var outSide: Boolean = true

    /** 自定义背景；为空时使用默认圆角表面 */
    protected var bgDrawable: Drawable? = null

    /** 居中弹窗宽度分子 */
    protected var widthNumerator: Int = DEFAULT_WIDTH_NUMERATOR

    /** 居中弹窗宽度分母 */
    protected var widthDenominator: Int = DEFAULT_WIDTH_DENOMINATOR

    /**
     * 自定义居中弹窗宽度占屏比。
     *
     * @param widthNumerator 分子，须 > 0
     * @param widthDenominator 分母，须 > 0
     */
    open fun setWidthRatio(widthNumerator: Int, widthDenominator: Int): BaseDialog {
        if (widthNumerator > 0 && widthDenominator > 0) {
            this.widthNumerator = widthNumerator
            this.widthDenominator = widthDenominator
        }
        return this
    }

    /**
     * 覆盖默认圆角背景。
     *
     * @param bgDrawable 自定义背景；`null` 时恢复默认
     */
    open fun setBgDrawable(bgDrawable: Drawable?): BaseDialog {
        this.bgDrawable = bgDrawable
        return this
    }

    /**
     * 是否允许点击外部与返回键关闭。
     *
     * @param outSide `true` 允许取消
     */
    open fun setCanOutSide(outSide: Boolean): BaseDialog {
        this.outSide = outSide
        return this
    }

    /** 应用居中弹窗 Window：宽 = 屏宽 * numerator / denominator，高 WRAP_CONTENT。 */
    protected fun applyCenterWindow() {
        var width = ViewGroup.LayoutParams.MATCH_PARENT
        if (widthNumerator > 0 && widthDenominator > 0) {
            val screenW = context.applicationContext.resources.displayMetrics.widthPixels
            width = screenW * widthNumerator / widthDenominator
        }
        applyWindow(
            Gravity.CENTER,
            width,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            resolveBackgroundDrawable(),
        )
    }

    /**
     * 设置 Window layout、gravity 与背景。
     */
    protected fun applyWindow(gravity: Int, width: Int, height: Int, background: Drawable) {
        val dialogWindow = window ?: return
        val lp = dialogWindow.attributes
        lp.gravity = gravity
        lp.x = 0
        lp.y = 0
        lp.width = width
        lp.height = height
        dialogWindow.attributes = lp
        dialogWindow.setBackgroundDrawable(background)
    }

    /**
     * 居中弹窗默认背景：surfaceContainerHigh + 16dp 圆角。
     * 子类可 [setBgDrawable] 覆盖。
     */
    protected fun resolveBackgroundDrawable(): Drawable {
        bgDrawable?.let { return it }
        val radius = MqttUiUtil.dp2px(context, DEFAULT_DIALOG_CORNER_DP).toFloat()
        return MqttUiUtil.createRectDrawable(
            MqttThemeAttrs.surfaceContainerHigh(context),
            radius,
            radius,
            radius,
            radius,
        )
    }

    /** 在 setContentView 之后调用：应用 cancelable 与默认居中 Window。 */
    protected fun applyDefaultWindowAfterContent() {
        setCancelable(outSide)
        setCanceledOnTouchOutside(outSide)
        applyCenterWindow()
    }

    override fun show() {
        if (!canShow(context)) {
            return
        }
        super.show()
    }

    companion object {
        /** 竖屏居中弹窗默认宽度占屏比：4/5（与 core-base 一致）。 */
        const val DEFAULT_WIDTH_NUMERATOR = 4

        /** 竖屏居中弹窗默认宽度分母 */
        const val DEFAULT_WIDTH_DENOMINATOR = 5

        /**
         * 居中弹窗默认圆角（dp）。
         * 与 core-base 对齐为 16dp（工程约定，非官方 28dp）。
         */
        const val DEFAULT_DIALOG_CORNER_DP = 16f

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
    }
}
