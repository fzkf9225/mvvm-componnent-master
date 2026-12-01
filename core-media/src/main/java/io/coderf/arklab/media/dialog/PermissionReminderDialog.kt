package io.coderf.arklab.media.dialog

import android.content.Context
import android.graphics.drawable.Drawable
import android.text.SpannableString
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import io.coderf.arklab.media.R
import io.coderf.arklab.media.databinding.MediaTipDialogBinding
import io.coderf.arklab.media.listener.OnDialogInterfaceClickListener

/**
 * 请求权限提示弹框。复用 [TipDialog] 布局与 [MediaBaseDialog] 横屏/刘海补偿，
 * 仅默认确认文案为「去授权」。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @updated 2026/12/1
 */
class PermissionReminderDialog(context: Context) : TipDialog(context) {

    init {
        setPositiveText(ContextCompat.getString(context, R.string.media_go_to_authorization))
    }

    override fun setOnPositiveClickListener(
        onPositiveClickListener: OnDialogInterfaceClickListener?
    ): PermissionReminderDialog {
        super.setOnPositiveClickListener(onPositiveClickListener)
        return this
    }

    override fun setCanOutSide(outSide: Boolean): PermissionReminderDialog {
        super.setCanOutSide(outSide)
        return this
    }

    override fun setOnNegativeClickListener(
        onNegativeClickListener: OnDialogInterfaceClickListener?
    ): PermissionReminderDialog {
        super.setOnNegativeClickListener(onNegativeClickListener)
        return this
    }

    override fun setMessage(message: String?): PermissionReminderDialog {
        super.setMessage(message)
        return this
    }

    override fun setSpannableContent(spannableContent: SpannableString?): PermissionReminderDialog {
        super.setSpannableContent(spannableContent)
        return this
    }

    override fun setBgDrawable(bgDrawable: Drawable?): PermissionReminderDialog {
        super.setBgDrawable(bgDrawable)
        return this
    }

    override fun setPositiveTextColor(@ColorInt color: Int): PermissionReminderDialog {
        super.setPositiveTextColor(color)
        return this
    }

    override fun setNegativeTextColor(@ColorInt color: Int): PermissionReminderDialog {
        super.setNegativeTextColor(color)
        return this
    }

    override fun setTextColor(@ColorInt color: Int): PermissionReminderDialog {
        super.setTextColor(color)
        return this
    }

    override fun setPositiveText(positiveText: String?): PermissionReminderDialog {
        super.setPositiveText(positiveText)
        return this
    }

    override fun setNegativeText(negativeText: String?): PermissionReminderDialog {
        super.setNegativeText(negativeText)
        return this
    }

    override fun setWidthRatio(widthNumerator: Int, widthDenominator: Int): PermissionReminderDialog {
        super.setWidthRatio(widthNumerator, widthDenominator)
        return this
    }

    override fun builder(): PermissionReminderDialog {
        super.builder()
        return this
    }

    /**
     * 与 [TipDialog.getBinding] 相同布局（原 dialog_permission_reminder 已合并）。
     */
    override fun getBinding(): MediaTipDialogBinding? = super.getBinding()
}