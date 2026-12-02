package io.coderf.arklab.media.crop

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.TextUtils
import androidx.core.content.FileProvider
import java.io.File
import java.lang.ref.WeakReference
import kotlin.jvm.JvmField

/**
 * 图片裁剪入口帮助类。
 * 通过 [ImageCropBuilder] 配置后调用 [start] 打开裁剪页。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/7/31 15:51
 * @updated 2026/12/1
 */
class ImageCropHelper private constructor(
    private val imageCropBuilder: ImageCropBuilder,
) {

    fun getImageCropBuilder(): ImageCropBuilder = imageCropBuilder

    fun start(context: Context) {
        requireNotNull(context) { "ImageCropHelper.start context must not be null" }
        listenerRef = WeakReference(imageCropBuilder.getOnImageCropListener())
        val intent = Intent(context, ImageCropActivity::class.java)
        val sourceUri = imageCropBuilder.getSourceUri()
        val sourceFile = imageCropBuilder.getSourceFile()
        if (sourceUri != null) {
            intent.putExtra(EXTRA_SOURCE_URI, sourceUri)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else if (sourceFile != null) {
            intent.putExtra(EXTRA_SOURCE_PATH, sourceFile.absolutePath)
        }
        intent.putExtra(EXTRA_CROP_SHAPE, imageCropBuilder.getCropShape().ordinal)
        intent.putExtra(EXTRA_OUTPUT_DIR, imageCropBuilder.resolveOutputDir())
        intent.putExtra(EXTRA_OUTPUT_FILE_NAME, imageCropBuilder.getOutputFileName())
        intent.putExtra(EXTRA_ASPECT_X, imageCropBuilder.getAspectX())
        intent.putExtra(EXTRA_ASPECT_Y, imageCropBuilder.getAspectY())
        intent.putExtra(EXTRA_MAX_OUTPUT_SIZE, imageCropBuilder.getMaxOutputSize())
        intent.putExtra(EXTRA_FILE_PROVIDER_AUTHORITY, imageCropBuilder.getFileProviderAuthority())
        intent.putExtra(EXTRA_CROP_FRAME_SCALABLE, imageCropBuilder.isCropFrameScalable())
        intent.putExtra(EXTRA_BORDER_COLOR, imageCropBuilder.getBorderColor())
        intent.putExtra(EXTRA_DIM_COLOR, imageCropBuilder.getDimColor())
        intent.putExtra(EXTRA_GRID_COLOR, imageCropBuilder.getGridColor())
        intent.putExtra(EXTRA_CONFIRM_TEXT, imageCropBuilder.getConfirmText())
        intent.putExtra(EXTRA_CONFIRM_TEXT_COLOR, imageCropBuilder.getConfirmTextColor())
        intent.putExtra(EXTRA_CONFIRM_TEXT_SIZE_SP, imageCropBuilder.getConfirmTextSizeSp())
        intent.putExtra(EXTRA_CONFIRM_BG_COLOR, imageCropBuilder.getConfirmBackgroundColor())
        intent.putExtra(EXTRA_CANCEL_TEXT, imageCropBuilder.getCancelText())
        intent.putExtra(EXTRA_CANCEL_TEXT_COLOR, imageCropBuilder.getCancelTextColor())
        intent.putExtra(EXTRA_CANCEL_TEXT_SIZE_SP, imageCropBuilder.getCancelTextSizeSp())
        intent.putExtra(EXTRA_CANCEL_BG_COLOR, imageCropBuilder.getCancelBackgroundColor())
        intent.putExtra(EXTRA_FREE_CROP, imageCropBuilder.isFreeCrop())
        intent.putExtra(EXTRA_CROP_EDGE_INSET_DP, imageCropBuilder.getCropEdgeInsetDp())
        intent.putExtra(EXTRA_INITIAL_CROP_SCALE, imageCropBuilder.getInitialCropScale())
        intent.putExtra(EXTRA_CONFIRM_BUTTON_WIDTH_DP, imageCropBuilder.getConfirmButtonWidthDp())
        intent.putExtra(EXTRA_CONFIRM_BUTTON_HEIGHT_DP, imageCropBuilder.getConfirmButtonHeightDp())
        intent.putExtra(EXTRA_CANCEL_BUTTON_WIDTH_DP, imageCropBuilder.getCancelButtonWidthDp())
        intent.putExtra(EXTRA_CANCEL_BUTTON_HEIGHT_DP, imageCropBuilder.getCancelButtonHeightDp())
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    companion object {
        val TAG: String = ImageCropHelper::class.java.simpleName

        const val EXTRA_SOURCE_URI: String = "extra_crop_source_uri"

        const val EXTRA_SOURCE_PATH: String = "extra_crop_source_path"

        const val EXTRA_CROP_SHAPE: String = "extra_crop_shape"

        const val EXTRA_OUTPUT_DIR: String = "extra_crop_output_dir"

        const val EXTRA_OUTPUT_FILE_NAME: String = "extra_crop_output_file_name"

        const val EXTRA_ASPECT_X: String = "extra_crop_aspect_x"

        const val EXTRA_ASPECT_Y: String = "extra_crop_aspect_y"

        const val EXTRA_MAX_OUTPUT_SIZE: String = "extra_crop_max_output_size"

        const val EXTRA_FILE_PROVIDER_AUTHORITY: String = "extra_crop_file_provider_authority"

        const val EXTRA_CROP_FRAME_SCALABLE: String = "extra_crop_frame_scalable"

        const val EXTRA_BORDER_COLOR: String = "extra_crop_border_color"

        const val EXTRA_DIM_COLOR: String = "extra_crop_dim_color"

        const val EXTRA_GRID_COLOR: String = "extra_crop_grid_color"

        const val EXTRA_CONFIRM_TEXT: String = "extra_crop_confirm_text"

        const val EXTRA_CONFIRM_TEXT_COLOR: String = "extra_crop_confirm_text_color"

        const val EXTRA_CONFIRM_TEXT_SIZE_SP: String = "extra_crop_confirm_text_size_sp"

        const val EXTRA_CONFIRM_BG_COLOR: String = "extra_crop_confirm_bg_color"

        const val EXTRA_CANCEL_TEXT: String = "extra_crop_cancel_text"

        const val EXTRA_CANCEL_TEXT_COLOR: String = "extra_crop_cancel_text_color"

        const val EXTRA_CANCEL_TEXT_SIZE_SP: String = "extra_crop_cancel_text_size_sp"

        const val EXTRA_CANCEL_BG_COLOR: String = "extra_crop_cancel_bg_color"

        const val EXTRA_FREE_CROP: String = "extra_crop_free_crop"

        const val EXTRA_CROP_EDGE_INSET_DP: String = "extra_crop_edge_inset_dp"

        const val EXTRA_INITIAL_CROP_SCALE: String = "extra_crop_initial_scale"

        const val EXTRA_CONFIRM_BUTTON_WIDTH_DP: String = "extra_crop_confirm_btn_width_dp"

        const val EXTRA_CONFIRM_BUTTON_HEIGHT_DP: String = "extra_crop_confirm_btn_height_dp"

        const val EXTRA_CANCEL_BUTTON_WIDTH_DP: String = "extra_crop_cancel_btn_width_dp"

        const val EXTRA_CANCEL_BUTTON_HEIGHT_DP: String = "extra_crop_cancel_btn_height_dp"

        private var listenerRef: WeakReference<OnImageCropListener>? = null

        @JvmStatic
        internal fun peekListener(): OnImageCropListener? {
            return listenerRef?.get()
        }

        @JvmStatic
        internal fun drainListener(): OnImageCropListener? {
            val listener = peekListener()
            listenerRef = null
            return listener
        }

        @JvmStatic
        fun fileToUri(context: Context, file: File): Uri {
            return fileToUri(context, file, context.packageName + ".FileProvider")
        }

        @JvmStatic
        fun fileToUri(context: Context, file: File, authority: String?): Uri {
            val resolved: String = if (TextUtils.isEmpty(authority)) {
                context.packageName + ".FileProvider"
            } else {
                authority ?: (context.packageName + ".FileProvider")
            }
            return try {
                FileProvider.getUriForFile(context, resolved, file)
            } catch (_: Exception) {
                Uri.fromFile(file)
            }
        }

        internal fun create(imageCropBuilder: ImageCropBuilder): ImageCropHelper {
            return ImageCropHelper(imageCropBuilder)
        }
    }
}