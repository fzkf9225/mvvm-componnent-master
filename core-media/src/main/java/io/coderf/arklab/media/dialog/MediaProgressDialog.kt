package io.coderf.arklab.media.dialog

import android.content.Context
import android.content.DialogInterface.OnCancelListener
import android.widget.LinearLayout
import io.coderf.arklab.media.R
import io.coderf.arklab.media.databinding.MediaLoadingDialogBinding

/**
 * 自定义加载dialog
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2024/12/20
 * @updated 2026/12/1
 */
class MediaProgressDialog : MediaBaseDialog {

    private var loadingDialogBinding: MediaLoadingDialogBinding? = null
    private var isCanCancel = false
    private var onCancelListener: OnCancelListener? = null

    /** 加载提示文字 */
    private var message: String? = null

    constructor(context: Context) : super(context, R.style.media_loading_dialog) {
        message = context.getString(R.string.media_loading_please_wait)
    }

    constructor(context: Context, theme: Int) : super(context, theme)

    fun setCanCancel(isCanCancel: Boolean): MediaProgressDialog {
        this.isCanCancel = isCanCancel
        return this
    }

    fun refreshCanCancel(isCanCancel: Boolean) {
        this.isCanCancel = isCanCancel
        setCancelable(isCanCancel)
    }

    fun setCanCelListener(onCancelListener: OnCancelListener?): MediaProgressDialog {
        this.onCancelListener = onCancelListener
        return this
    }

    fun builder(): MediaProgressDialog {
        createLoadingDialog()
        return this
    }

    private fun createLoadingDialog() {
        val viewBinding = inflateWithHostAdapt {
            MediaLoadingDialogBinding.inflate(layoutInflater, null, false)
        }
        loadingDialogBinding = viewBinding
        viewBinding.setMessage(message)
        setCanceledOnTouchOutside(false)
        setCancelable(isCanCancel)
        setOnCancelListener(onCancelListener)
        setContentView(
            viewBinding.root,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    fun setMessage(message: String?): MediaProgressDialog {
        this.message = message
        return this
    }

    fun refreshMessage(message: String?) {
        this.message = message
        loadingDialogBinding?.setMessage(message)
    }

    companion object {
        /**
         * 创建加载框（每次使用当前 Context，避免单例持有已销毁 Activity）。
         */
        @JvmStatic
        fun getInstance(context: Context): MediaProgressDialog = MediaProgressDialog(context)
    }
}