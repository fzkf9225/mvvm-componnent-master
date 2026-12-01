package io.coderf.arklab.media.dialog

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.text.SpannableString
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.view.View
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import io.coderf.arklab.media.R
import io.coderf.arklab.media.databinding.MediaTipDialogBinding
import io.coderf.arklab.media.listener.OnDialogInterfaceClickListener

/**
 * 确认弹框
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/1
 */
open class TipDialog(context: Context) : MediaBaseDialog(context, R.style.media_action_sheet_dialog_style) {

    private var content: String? = null
    private var spannableContent: SpannableString? = null
    private var onPositiveClickListener: OnDialogInterfaceClickListener? = null
    private var onNegativeClickListener: OnDialogInterfaceClickListener? = null
    private var positiveText: String? = null
    private var negativeText: String? = null
    private var isShowPositiveView = true
    private var isShowNegativeView = true
    private var isShowLineView = true

    private var positiveTextColor: ColorStateList? = null
    private var negativeTextColor: ColorStateList? = null
    private var textColor: ColorStateList? = null

    private var bgDrawable: Drawable? = null

    private var binding: MediaTipDialogBinding? = null

    open fun setOnPositiveClickListener(onPositiveClickListener: OnDialogInterfaceClickListener?): TipDialog {
        this.onPositiveClickListener = onPositiveClickListener
        return this
    }

    override fun setCanOutSide(outSide: Boolean): TipDialog {
        super.setCanOutSide(outSide)
        return this
    }

    open fun setOnNegativeClickListener(onNegativeClickListener: OnDialogInterfaceClickListener?): TipDialog {
        this.onNegativeClickListener = onNegativeClickListener
        return this
    }

    open fun setMessage(message: String?): TipDialog {
        content = message
        return this
    }

    open fun setSpannableContent(spannableContent: SpannableString?): TipDialog {
        this.spannableContent = spannableContent
        return this
    }

    open fun setBgDrawable(bgDrawable: Drawable?): TipDialog {
        this.bgDrawable = bgDrawable
        return this
    }

    open fun setPositiveTextColor(@ColorInt color: Int): TipDialog {
        positiveTextColor = ColorStateList.valueOf(color)
        return this
    }

    open fun setNegativeTextColor(@ColorInt color: Int): TipDialog {
        negativeTextColor = ColorStateList.valueOf(color)
        return this
    }

    open fun setTextColor(@ColorInt color: Int): TipDialog {
        textColor = ColorStateList.valueOf(color)
        return this
    }

    open fun setPositiveText(positiveText: String?): TipDialog {
        this.positiveText = positiveText
        return this
    }

    open fun setNegativeText(negativeText: String?): TipDialog {
        this.negativeText = negativeText
        return this
    }

    fun setShowPositiveView(isShowPositiveView: Boolean): TipDialog {
        this.isShowPositiveView = isShowPositiveView
        isShowLineView = this.isShowPositiveView
        return this
    }

    fun setShowNegativeView(isShowNegativeView: Boolean): TipDialog {
        this.isShowNegativeView = isShowNegativeView
        isShowLineView = this.isShowNegativeView
        return this
    }

    /**
     * 自定义居中弹窗宽度占屏比（默认 4/5；横屏驾驶舱建议 2/5）。
     */
    override fun setWidthRatio(widthNumerator: Int, widthDenominator: Int): TipDialog {
        super.setWidthRatio(widthNumerator, widthDenominator)
        return this
    }

    open fun builder(): TipDialog {
        initView()
        return this
    }

    open fun getBinding(): MediaTipDialogBinding? = binding

    private fun initView() {
        val viewBinding = inflateWithHostAdapt {
            MediaTipDialogBinding.inflate(layoutInflater, null, false)
        }
        binding = viewBinding

        if (TextUtils.isEmpty(positiveText)) {
            viewBinding.dialogConfirm.text =
                ContextCompat.getString(context, R.string.media_confirm)
        } else {
            viewBinding.dialogConfirm.text = positiveText
        }
        if (TextUtils.isEmpty(negativeText)) {
            viewBinding.dialogCancel.text =
                ContextCompat.getString(context, R.string.media_cancel)
        } else {
            viewBinding.dialogCancel.text = negativeText
        }
        positiveTextColor?.let { viewBinding.dialogConfirm.setTextColor(it) }
        bgDrawable?.let { viewBinding.clConfirm.background = it }
        negativeTextColor?.let { viewBinding.dialogCancel.setTextColor(it) }
        textColor?.let { viewBinding.dialogTextView.setTextColor(it) }

        if (!isShowLineView) {
            viewBinding.sLine.visibility = View.GONE
        }
        if (!isShowNegativeView) {
            viewBinding.dialogCancel.visibility = View.GONE
        }
        if (!isShowPositiveView) {
            viewBinding.dialogConfirm.visibility = View.GONE
        }
        viewBinding.dialogConfirm.setOnClickListener {
            dismiss()
            onPositiveClickListener?.onDialogClick(this)
        }
        viewBinding.dialogCancel.setOnClickListener {
            dismiss()
            onNegativeClickListener?.onDialogClick(this)
        }
        if (spannableContent == null) {
            viewBinding.dialogTextView.text = content
        } else {
            viewBinding.dialogTextView.text = spannableContent
            viewBinding.dialogTextView.movementMethod = LinkMovementMethod.getInstance()
        }
        setContentView(viewBinding.root)
        applyCancelableOutside(outSide)
        applyCenterWindow()
    }
}