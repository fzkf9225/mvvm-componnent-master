package io.coderf.arklab.media.crop

import android.content.Context
import android.net.Uri
import android.text.TextUtils
import androidx.annotation.ColorInt
import java.io.File
import kotlin.jvm.JvmField
import kotlin.math.max
import kotlin.math.min

/**
 * 图片裁剪配置构建器。
 * 支持输入 File / Uri，可配置输出目录、文件名、裁剪框形状与长宽比。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/7/31 15:51
 * @updated 2026/12/1
 */
class ImageCropBuilder(context: Context) {

    private val mContext: Context =
        requireNotNull(context) { "ImageCropBuilder context must not be null" }
            .let { it.applicationContext ?: it }

    private var sourceUri: Uri? = null
    private var sourceFile: File? = null
    private var cropShape: CropShapeEnum = CropShapeEnum.SQUARE
    private var outputDir: String? = null
    private var outputFileName: String? = null
    private var aspectX: Int = DEFAULT_ASPECT_X
    private var aspectY: Int = DEFAULT_ASPECT_Y
    private var freeCrop: Boolean = false
    private var cropEdgeInsetDp: Float = DEFAULT_CROP_EDGE_INSET_DP
    private var initialCropScale: Float = DEFAULT_INITIAL_CROP_SCALE
    private var maxOutputSize: Int = DEFAULT_MAX_OUTPUT_SIZE
    private var fileProviderAuthority: String? = null
    private var cropFrameScalable: Boolean = true
    private var borderColor: Int = DEFAULT_BORDER_COLOR
    private var dimColor: Int = DEFAULT_DIM_COLOR
    private var gridColor: Int = 0
    private var confirmText: String? = null
    private var confirmTextColor: Int = DEFAULT_BUTTON_TEXT_COLOR
    private var confirmTextSizeSp: Float = DEFAULT_BUTTON_TEXT_SIZE_SP
    private var confirmBackgroundColor: Int = DEFAULT_CONFIRM_BG_COLOR
    private var confirmButtonWidthDp: Float = DEFAULT_BUTTON_WIDTH_DP
    private var confirmButtonHeightDp: Float = DEFAULT_BUTTON_HEIGHT_DP
    private var cancelText: String? = null
    private var cancelTextColor: Int = DEFAULT_BUTTON_TEXT_COLOR
    private var cancelTextSizeSp: Float = DEFAULT_BUTTON_TEXT_SIZE_SP
    private var cancelBackgroundColor: Int = DEFAULT_CANCEL_BG_COLOR
    private var cancelButtonWidthDp: Float = DEFAULT_BUTTON_WIDTH_DP
    private var cancelButtonHeightDp: Float = DEFAULT_BUTTON_HEIGHT_DP
    private var onImageCropListener: OnImageCropListener? = null

    fun getContext(): Context = mContext

    fun setSourceUri(sourceUri: Uri?): ImageCropBuilder {
        this.sourceUri = sourceUri
        if (sourceUri != null) {
            this.sourceFile = null
        }
        return this
    }

    fun getSourceUri(): Uri? = sourceUri

    fun setSourceFile(sourceFile: File?): ImageCropBuilder {
        this.sourceFile = sourceFile
        if (sourceFile != null) {
            this.sourceUri = null
        }
        return this
    }

    fun getSourceFile(): File? = sourceFile

    fun setCropShape(cropShape: CropShapeEnum): ImageCropBuilder {
        this.cropShape = cropShape
        return this
    }

    fun getCropShape(): CropShapeEnum = cropShape

    fun setOutputDir(outputDir: String?): ImageCropBuilder {
        this.outputDir = outputDir
        return this
    }

    fun getOutputDir(): String? = outputDir

    fun resolveOutputDir(): String {
        if (!TextUtils.isEmpty(outputDir)) {
            return outputDir ?: ""
        }
        var filesDir = mContext.getExternalFilesDir(null)
        if (filesDir == null) {
            filesDir = mContext.filesDir
        }
        return File(filesDir, DEFAULT_OUTPUT_DIR_NAME).absolutePath
    }

    fun setOutputFileName(outputFileName: String?): ImageCropBuilder {
        this.outputFileName = outputFileName
        return this
    }

    fun getOutputFileName(): String? = outputFileName

    fun setAspectRatio(aspectX: Int, aspectY: Int): ImageCropBuilder {
        if (aspectX > 0 && aspectY > 0) {
            this.aspectX = aspectX
            this.aspectY = aspectY
            this.freeCrop = false
        }
        return this
    }

    fun setFreeCrop(freeCrop: Boolean): ImageCropBuilder {
        this.freeCrop = freeCrop
        return this
    }

    fun isFreeCrop(): Boolean = freeCrop && cropShape == CropShapeEnum.RECTANGLE

    fun setCropEdgeInsetDp(cropEdgeInsetDp: Float): ImageCropBuilder {
        this.cropEdgeInsetDp = max(0f, cropEdgeInsetDp)
        return this
    }

    fun getCropEdgeInsetDp(): Float = cropEdgeInsetDp

    fun setInitialCropScale(initialCropScale: Float): ImageCropBuilder {
        this.initialCropScale = if (initialCropScale <= 0f) {
            DEFAULT_INITIAL_CROP_SCALE
        } else {
            min(1f, initialCropScale)
        }
        return this
    }

    fun getInitialCropScale(): Float = initialCropScale

    fun getAspectX(): Int {
        if (cropShape == CropShapeEnum.CIRCLE || cropShape == CropShapeEnum.SQUARE) {
            return 1
        }
        return aspectX
    }

    fun getAspectY(): Int {
        if (cropShape == CropShapeEnum.CIRCLE || cropShape == CropShapeEnum.SQUARE) {
            return 1
        }
        return aspectY
    }

    fun setMaxOutputSize(maxOutputSize: Int): ImageCropBuilder {
        this.maxOutputSize = maxOutputSize
        return this
    }

    fun getMaxOutputSize(): Int = maxOutputSize

    fun setFileProviderAuthority(fileProviderAuthority: String?): ImageCropBuilder {
        this.fileProviderAuthority =
            if (TextUtils.isEmpty(fileProviderAuthority)) null else fileProviderAuthority
        return this
    }

    fun getFileProviderAuthority(): String {
        if (TextUtils.isEmpty(fileProviderAuthority)) {
            return mContext.packageName + ".FileProvider"
        }
        return fileProviderAuthority ?: (mContext.packageName + ".FileProvider")
    }

    fun setCropFrameScalable(cropFrameScalable: Boolean): ImageCropBuilder {
        this.cropFrameScalable = cropFrameScalable
        return this
    }

    fun isCropFrameScalable(): Boolean = cropFrameScalable

    fun setBorderColor(@ColorInt borderColor: Int): ImageCropBuilder {
        this.borderColor = borderColor
        return this
    }

    @ColorInt
    fun getBorderColor(): Int = borderColor

    fun setDimColor(@ColorInt dimColor: Int): ImageCropBuilder {
        this.dimColor = dimColor
        return this
    }

    @ColorInt
    fun getDimColor(): Int = dimColor

    fun setGridColor(@ColorInt gridColor: Int): ImageCropBuilder {
        this.gridColor = gridColor
        return this
    }

    @ColorInt
    fun getGridColor(): Int = gridColor

    fun setConfirmText(confirmText: String?): ImageCropBuilder {
        this.confirmText = confirmText
        return this
    }

    fun getConfirmText(): String? = confirmText

    fun setConfirmTextColor(@ColorInt confirmTextColor: Int): ImageCropBuilder {
        this.confirmTextColor = confirmTextColor
        return this
    }

    @ColorInt
    fun getConfirmTextColor(): Int = confirmTextColor

    fun setConfirmTextSizeSp(confirmTextSizeSp: Float): ImageCropBuilder {
        if (confirmTextSizeSp > 0) {
            this.confirmTextSizeSp = confirmTextSizeSp
        }
        return this
    }

    fun getConfirmTextSizeSp(): Float = confirmTextSizeSp

    fun setConfirmBackgroundColor(@ColorInt confirmBackgroundColor: Int): ImageCropBuilder {
        this.confirmBackgroundColor = confirmBackgroundColor
        return this
    }

    @ColorInt
    fun getConfirmBackgroundColor(): Int = confirmBackgroundColor

    fun setConfirmButtonWidthDp(confirmButtonWidthDp: Float): ImageCropBuilder {
        this.confirmButtonWidthDp = confirmButtonWidthDp
        return this
    }

    fun getConfirmButtonWidthDp(): Float = confirmButtonWidthDp

    fun setConfirmButtonHeightDp(confirmButtonHeightDp: Float): ImageCropBuilder {
        this.confirmButtonHeightDp = confirmButtonHeightDp
        return this
    }

    fun getConfirmButtonHeightDp(): Float = confirmButtonHeightDp

    fun setConfirmButtonSizeDp(widthDp: Float, heightDp: Float): ImageCropBuilder {
        return setConfirmButtonWidthDp(widthDp).setConfirmButtonHeightDp(heightDp)
    }

    fun setCancelText(cancelText: String?): ImageCropBuilder {
        this.cancelText = cancelText
        return this
    }

    fun getCancelText(): String? = cancelText

    fun setCancelTextColor(@ColorInt cancelTextColor: Int): ImageCropBuilder {
        this.cancelTextColor = cancelTextColor
        return this
    }

    @ColorInt
    fun getCancelTextColor(): Int = cancelTextColor

    fun setCancelTextSizeSp(cancelTextSizeSp: Float): ImageCropBuilder {
        if (cancelTextSizeSp > 0) {
            this.cancelTextSizeSp = cancelTextSizeSp
        }
        return this
    }

    fun getCancelTextSizeSp(): Float = cancelTextSizeSp

    fun setCancelBackgroundColor(@ColorInt cancelBackgroundColor: Int): ImageCropBuilder {
        this.cancelBackgroundColor = cancelBackgroundColor
        return this
    }

    @ColorInt
    fun getCancelBackgroundColor(): Int = cancelBackgroundColor

    fun setCancelButtonWidthDp(cancelButtonWidthDp: Float): ImageCropBuilder {
        this.cancelButtonWidthDp = cancelButtonWidthDp
        return this
    }

    fun getCancelButtonWidthDp(): Float = cancelButtonWidthDp

    fun setCancelButtonHeightDp(cancelButtonHeightDp: Float): ImageCropBuilder {
        this.cancelButtonHeightDp = cancelButtonHeightDp
        return this
    }

    fun getCancelButtonHeightDp(): Float = cancelButtonHeightDp

    fun setCancelButtonSizeDp(widthDp: Float, heightDp: Float): ImageCropBuilder {
        return setCancelButtonWidthDp(widthDp).setCancelButtonHeightDp(heightDp)
    }

    fun setOnImageCropListener(onImageCropListener: OnImageCropListener?): ImageCropBuilder {
        this.onImageCropListener = onImageCropListener
        return this
    }

    fun getOnImageCropListener(): OnImageCropListener? = onImageCropListener

    fun hasValidSource(): Boolean {
        return sourceUri != null || (sourceFile != null && sourceFile?.exists() == true)
    }

    fun builder(): ImageCropHelper {
        if (!hasValidSource()) {
            throw IllegalArgumentException("please set source File or Uri")
        }
        return ImageCropHelper.create(this)
    }

    companion object {
        @JvmField
        val DEFAULT_OUTPUT_DIR_NAME: String = "cutting"

        @JvmField
        val DEFAULT_OUTPUT_EXTENSION_JPG: String = ".jpg"

        @JvmField
        val DEFAULT_OUTPUT_EXTENSION_PNG: String = ".png"

        @JvmField
        val DEFAULT_ASPECT_X: Int = 4

        @JvmField
        val DEFAULT_ASPECT_Y: Int = 3

        @JvmField
        val DEFAULT_MAX_OUTPUT_SIZE: Int = 1080

        @JvmField
        val DEFAULT_BORDER_COLOR: Int = 0xFFFFFFFF.toInt()

        @JvmField
        val DEFAULT_DIM_COLOR: Int = 0x99000000.toInt()

        @JvmField
        val DEFAULT_CONFIRM_BG_COLOR: Int = 0xFF2D8CF0.toInt()

        @JvmField
        val DEFAULT_CANCEL_BG_COLOR: Int = 0x33FFFFFF

        @JvmField
        val DEFAULT_BUTTON_TEXT_COLOR: Int = 0xFFFFFFFF.toInt()

        @JvmField
        val DEFAULT_BUTTON_TEXT_SIZE_SP: Float = 16f

        @JvmField
        val DEFAULT_BUTTON_HEIGHT_DP: Float = 48f

        @JvmField
        val DEFAULT_BUTTON_WIDTH_DP: Float = 0f

        @JvmField
        val DEFAULT_CROP_EDGE_INSET_DP: Float = 16f

        @JvmField
        val DEFAULT_INITIAL_CROP_SCALE: Float = 0.7f
    }
}