package io.coderf.arklab.media.dialog

import android.content.Context
import android.text.TextUtils
import io.coderf.arklab.media.R
import io.coderf.arklab.media.databinding.ChooseFileDialogBinding

/**
 * 选择照片和拍照弹框
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/3/29
 * @updated 2026/12/1
 */
class OpenFileDialog : MediaBaseDialog {

    private var openFileClickListener: OnOpenFileClickListener? = null
    private var buttonMessage: String? = null

    private var chooseType: Int = FILE

    constructor(context: Context) : super(context, R.style.media_action_sheet_dialog_style)

    constructor(context: Context, themeResId: Int) : super(context, themeResId)

    fun setButtonMessage(buttonMessage: String?): OpenFileDialog {
        this.buttonMessage = buttonMessage
        return this
    }

    fun setChooseType(chooseType: Int): OpenFileDialog {
        this.chooseType = chooseType
        return this
    }

    fun builder(): OpenFileDialog {
        initView()
        return this
    }

    private var binding: ChooseFileDialogBinding? = null

    fun getBinding(): ChooseFileDialogBinding? = binding

    private fun initView() {
        val viewBinding = inflateWithHostAdapt {
            ChooseFileDialogBinding.inflate(layoutInflater, null, false)
        }
        binding = viewBinding
        if (chooseType == AUDIO) {
            viewBinding.chooseFile.text = if (!TextUtils.isEmpty(buttonMessage)) {
                buttonMessage
            } else {
                context.resources.getString(R.string.media_audio)
            }
        } else if (chooseType == FILE) {
            viewBinding.chooseFile.text = if (!TextUtils.isEmpty(buttonMessage)) {
                buttonMessage
            } else {
                context.resources.getString(R.string.media_file)
            }
        }
        viewBinding.chooseFile.setOnClickListener {
            dismissAfterUserAction(Runnable {
                openFileClickListener?.fileClick(chooseType)
            })
        }
        viewBinding.chooseFileCancel.setOnClickListener { dismiss() }
        setContentView(viewBinding.root)
        applyBottomWindowLayout()
    }

    fun setOnOpenFileClickListener(onOpenFileClickListener: OnOpenFileClickListener?): OpenFileDialog {
        openFileClickListener = onOpenFileClickListener
        return this
    }

    interface OnOpenFileClickListener {
        fun fileClick(chooseType: Int)
    }

    companion object {
        /** 只显示文件 */
        const val FILE = 1

        /** 只显示音频 */
        const val AUDIO = 2
    }
}