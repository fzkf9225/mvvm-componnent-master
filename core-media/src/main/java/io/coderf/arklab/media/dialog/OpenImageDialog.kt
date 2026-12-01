package io.coderf.arklab.media.dialog

import android.content.Context
import android.view.View
import android.widget.Toast
import io.coderf.arklab.media.R
import io.coderf.arklab.media.databinding.CameraAlbumDialogBinding

/**
 * 选择照片和拍照弹框
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2024/10/31
 * @updated 2026/12/1
 */
class OpenImageDialog : MediaBaseDialog, View.OnClickListener {

    private var onOpenImageClickListener: OnOpenImageClickListener? = null

    private var mediaType: Int = CAMERA_ALBUM

    constructor(context: Context) : super(context, R.style.media_action_sheet_dialog_style)

    constructor(context: Context, themeResId: Int) : super(context, themeResId)

    fun setMediaType(mediaType: Int): OpenImageDialog {
        this.mediaType = mediaType
        return this
    }

    fun builder(): OpenImageDialog {
        initView()
        return this
    }

    private var binding: CameraAlbumDialogBinding? = null

    fun getBinding(): CameraAlbumDialogBinding? = binding

    private fun initView() {
        val viewBinding = inflateWithHostAdapt {
            CameraAlbumDialogBinding.inflate(layoutInflater, null, false)
        }
        binding = viewBinding
        when (mediaType) {
            CAMERA -> {
                viewBinding.choosePhoto.visibility = View.GONE
                viewBinding.vLine.visibility = View.GONE
            }
            ALBUM -> {
                viewBinding.takePhoto.visibility = View.GONE
                viewBinding.vLine.visibility = View.GONE
            }
        }
        viewBinding.buttonCancel.setOnClickListener { dismiss() }
        viewBinding.choosePhoto.setOnClickListener(this)
        viewBinding.takePhoto.setOnClickListener(this)
        setContentView(viewBinding.root)
        applyBottomWindowLayout()
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.choosePhoto -> {
                if (mediaType == CAMERA) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.media_album_not_supported),
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                dismissAfterUserAction(Runnable {
                    onOpenImageClickListener?.imageClick(ALBUM)
                })
            }
            R.id.takePhoto -> {
                if (mediaType == ALBUM) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.media_camera_not_supported),
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                dismissAfterUserAction(Runnable {
                    onOpenImageClickListener?.imageClick(CAMERA)
                })
            }
        }
    }

    fun setOnOpenImageClickListener(onOpenImageClickListener: OnOpenImageClickListener?): OpenImageDialog {
        this.onOpenImageClickListener = onOpenImageClickListener
        return this
    }

    interface OnOpenImageClickListener {
        fun imageClick(mediaType: Int)
    }

    companion object {
        /** 只显示拍照 */
        const val CAMERA = 1

        /** 只显示相册 */
        const val ALBUM = 2

        /** 相册和拍照都显示 */
        const val CAMERA_ALBUM = 3
    }
}