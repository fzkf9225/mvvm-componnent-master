package io.coderf.arklab.media.dialog

import android.content.Context
import android.view.View
import android.widget.Toast
import io.coderf.arklab.media.R
import io.coderf.arklab.media.databinding.ChooseMediaDialogBinding

/**
 * 选择照片和拍照弹框
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2024/10/31
 * @updated 2026/12/1
 */
class OpenMediaDialog : MediaBaseDialog, View.OnClickListener {

    private var onOpenMediaClickListener: OnOpenMediaClickListener? = null

    private var mediaType: Int = CAMERA_SHOOT_ALBUM

    constructor(context: Context) : super(context, R.style.media_action_sheet_dialog_style)

    constructor(context: Context, themeResId: Int) : super(context, themeResId)

    fun setMediaType(mediaType: Int): OpenMediaDialog {
        this.mediaType = mediaType
        return this
    }

    fun builder(): OpenMediaDialog {
        initView()
        return this
    }

    private var binding: ChooseMediaDialogBinding? = null

    fun getBinding(): ChooseMediaDialogBinding? = binding

    private fun initView() {
        val viewBinding = inflateWithHostAdapt {
            ChooseMediaDialogBinding.inflate(layoutInflater, null, false)
        }
        binding = viewBinding
        when (mediaType) {
            CAMERA -> {
                viewBinding.takePhoto.visibility = View.VISIBLE
                viewBinding.choosePhoto.visibility = View.GONE
                viewBinding.shoot.visibility = View.GONE
                viewBinding.vShootLine.visibility = View.GONE
                viewBinding.vTakePhotoLine.visibility = View.GONE
            }
            SHOOT -> {
                viewBinding.takePhoto.visibility = View.GONE
                viewBinding.choosePhoto.visibility = View.GONE
                viewBinding.shoot.visibility = View.VISIBLE
                viewBinding.vShootLine.visibility = View.GONE
                viewBinding.vTakePhotoLine.visibility = View.GONE
            }
            ALBUM -> {
                viewBinding.takePhoto.visibility = View.GONE
                viewBinding.choosePhoto.visibility = View.VISIBLE
                viewBinding.shoot.visibility = View.GONE
                viewBinding.vShootLine.visibility = View.GONE
                viewBinding.vTakePhotoLine.visibility = View.GONE
            }
            CAMERA_SHOOT -> {
                viewBinding.takePhoto.visibility = View.VISIBLE
                viewBinding.choosePhoto.visibility = View.GONE
                viewBinding.shoot.visibility = View.VISIBLE
                viewBinding.vShootLine.visibility = View.GONE
                viewBinding.vTakePhotoLine.visibility = View.VISIBLE
            }
            CAMERA_SHOOT_ALBUM -> {
                viewBinding.takePhoto.visibility = View.VISIBLE
                viewBinding.choosePhoto.visibility = View.VISIBLE
                viewBinding.shoot.visibility = View.VISIBLE
                viewBinding.vShootLine.visibility = View.VISIBLE
                viewBinding.vTakePhotoLine.visibility = View.VISIBLE
            }
        }
        viewBinding.buttonCancel.setOnClickListener { dismiss() }
        viewBinding.choosePhoto.setOnClickListener(this)
        viewBinding.takePhoto.setOnClickListener(this)
        viewBinding.shoot.setOnClickListener(this)
        setContentView(viewBinding.root)
        applyBottomWindowLayout()
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.choosePhoto -> {
                if (mediaType == CAMERA || mediaType == SHOOT || mediaType == CAMERA_SHOOT) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.media_album_not_supported),
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                dismissAfterUserAction(Runnable {
                    onOpenMediaClickListener?.mediaClick(ALBUM)
                })
            }
            R.id.takePhoto -> {
                if (mediaType == ALBUM || mediaType == SHOOT) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.media_camera_not_supported),
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                dismissAfterUserAction(Runnable {
                    onOpenMediaClickListener?.mediaClick(CAMERA)
                })
            }
            R.id.shoot -> {
                if (mediaType == ALBUM || mediaType == CAMERA) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.media_video_record_not_supported),
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                dismissAfterUserAction(Runnable {
                    onOpenMediaClickListener?.mediaClick(SHOOT)
                })
            }
        }
    }

    fun setOnOpenMediaClickListener(onOpenMediaClickListener: OnOpenMediaClickListener?): OpenMediaDialog {
        this.onOpenMediaClickListener = onOpenMediaClickListener
        return this
    }

    interface OnOpenMediaClickListener {
        fun mediaClick(mediaType: Int)
    }

    companion object {
        /** 只显示拍照 */
        const val CAMERA = 1

        /** 只显示摄像 */
        const val SHOOT = 2

        /** 只显示相册 */
        const val ALBUM = 3

        /** 只显示拍照摄像 */
        const val CAMERA_SHOOT = 4

        /** 相册、拍照、录像都显示 */
        const val CAMERA_SHOOT_ALBUM = 5
    }
}