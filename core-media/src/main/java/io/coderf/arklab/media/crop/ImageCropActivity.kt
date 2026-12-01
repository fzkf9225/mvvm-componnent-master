package io.coderf.arklab.media.crop

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.annotation.ColorInt
import androidx.appcompat.R
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.color.MaterialColors
import com.google.android.material.textview.MaterialTextView
import io.coderf.arklab.media.R as MediaR
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * 图片裁剪页面：支持圆形 / 正方形 / 长方形裁剪框，底部取消与确定按钮。
 * 裁剪框可缩放拖动，按钮文案/颜色/字号及裁剪框颜色均可配置。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/7/31 15:51
 * @updated 2026/12/1
 */
class ImageCropActivity : ComponentActivity() {

    private lateinit var cropImageView: GestureCropImageView
    private lateinit var cropOverlayView: CropOverlayView
    private lateinit var btnCancel: MaterialTextView
    private lateinit var btnConfirm: MaterialTextView

    private var sourceBitmap: Bitmap? = null
    private var cropShape: CropShapeEnum = CropShapeEnum.SQUARE
    private var outputDir: String? = null
    private var outputFileName: String? = null
    private var maxOutputSize: Int = 0
    private var fileProviderAuthority: String? = null
    private var resultDelivered: Boolean = false
    private var decodeExecutor: ExecutorService? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupImmersiveStatusBar()
        setContentView(MediaR.layout.activity_image_crop)
        initViews()
        parseIntentAndLoad()
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    deliverCancel()
                    finish()
                }
            },
        )
    }

    private fun setupImmersiveStatusBar() {
        val window = window
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        WindowCompat.setDecorFitsSystemWindows(window, true)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
    }

    private fun initViews() {
        cropImageView = findViewById(MediaR.id.crop_image_view)
        cropOverlayView = findViewById(MediaR.id.crop_overlay_view)
        btnCancel = findViewById(MediaR.id.btn_crop_cancel)
        btnConfirm = findViewById(MediaR.id.btn_crop_confirm)
        cropImageView.setCropOverlayView(cropOverlayView)
        btnCancel.setOnClickListener { onCancelClick() }
        btnConfirm.setOnClickListener { onConfirmClick() }
    }

    private fun parseIntentAndLoad() {
        val intent = intent
        val sourceUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(ImageCropHelper.EXTRA_SOURCE_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(ImageCropHelper.EXTRA_SOURCE_URI)
        }
        val sourcePath = intent.getStringExtra(ImageCropHelper.EXTRA_SOURCE_PATH)
        val shapeOrdinal = intent.getIntExtra(
            ImageCropHelper.EXTRA_CROP_SHAPE,
            CropShapeEnum.SQUARE.ordinal,
        )
        val values = CropShapeEnum.entries.toTypedArray()
        if (shapeOrdinal >= 0 && shapeOrdinal < values.size) {
            cropShape = values[shapeOrdinal]
        }
        val aspectX = intent.getIntExtra(ImageCropHelper.EXTRA_ASPECT_X, 1)
        val aspectY = intent.getIntExtra(ImageCropHelper.EXTRA_ASPECT_Y, 1)
        outputDir = intent.getStringExtra(ImageCropHelper.EXTRA_OUTPUT_DIR)
        outputFileName = intent.getStringExtra(ImageCropHelper.EXTRA_OUTPUT_FILE_NAME)
        maxOutputSize = intent.getIntExtra(
            ImageCropHelper.EXTRA_MAX_OUTPUT_SIZE,
            ImageCropBuilder.DEFAULT_MAX_OUTPUT_SIZE,
        )
        fileProviderAuthority = intent.getStringExtra(ImageCropHelper.EXTRA_FILE_PROVIDER_AUTHORITY)

        val scalable = intent.getBooleanExtra(ImageCropHelper.EXTRA_CROP_FRAME_SCALABLE, true)
        val freeCrop = intent.getBooleanExtra(ImageCropHelper.EXTRA_FREE_CROP, false)
        val edgeInsetDp = intent.getFloatExtra(
            ImageCropHelper.EXTRA_CROP_EDGE_INSET_DP,
            ImageCropBuilder.DEFAULT_CROP_EDGE_INSET_DP,
        )
        val initialCropScale = intent.getFloatExtra(
            ImageCropHelper.EXTRA_INITIAL_CROP_SCALE,
            ImageCropBuilder.DEFAULT_INITIAL_CROP_SCALE,
        )
        val borderColor = intent.getIntExtra(
            ImageCropHelper.EXTRA_BORDER_COLOR,
            ImageCropBuilder.DEFAULT_BORDER_COLOR,
        )
        val dimColor = intent.getIntExtra(
            ImageCropHelper.EXTRA_DIM_COLOR,
            ImageCropBuilder.DEFAULT_DIM_COLOR,
        )
        val gridColor = intent.getIntExtra(ImageCropHelper.EXTRA_GRID_COLOR, 0)

        val edgeInsetPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            edgeInsetDp,
            resources.displayMetrics,
        )
        cropOverlayView.setCropEdgeInsetPx(edgeInsetPx)
        cropOverlayView.setInitialCropScale(initialCropScale)
        cropOverlayView.setCropConfig(cropShape, aspectX, aspectY, freeCrop)
        cropOverlayView.setCropFrameScalable(scalable)
        cropOverlayView.setBorderColor(borderColor)
        cropOverlayView.setDimColor(dimColor)
        if (gridColor != 0) {
            cropOverlayView.setGridColor(gridColor)
        }
        applyButtonStyles()

        val loadUri = sourceUri
        val loadPath = sourcePath
        decodeExecutor = Executors.newSingleThreadExecutor()
        decodeExecutor?.execute {
            val bitmap = CropUtil.loadBitmap(this, loadUri, loadPath)
            runOnUiThread {
                if (isFinishing || isDestroyed) {
                    if (bitmap != null && !bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                    return@runOnUiThread
                }
                if (bitmap == null) {
                    deliverError(getString(MediaR.string.media_crop_load_failed), null)
                    finish()
                    return@runOnUiThread
                }
                sourceBitmap = bitmap
                cropImageView.setImageBitmap(bitmap)
                val container: View? = findViewById(MediaR.id.crop_content_container)
                container?.post { cropImageView.scheduleFitWhenReady() }
            }
        }
    }

    private fun applyButtonStyles() {
        val intent = intent
        val cancelText = intent.getStringExtra(ImageCropHelper.EXTRA_CANCEL_TEXT)
        val confirmText = intent.getStringExtra(ImageCropHelper.EXTRA_CONFIRM_TEXT)
        val cancelTextColor = intent.getIntExtra(
            ImageCropHelper.EXTRA_CANCEL_TEXT_COLOR,
            ImageCropBuilder.DEFAULT_BUTTON_TEXT_COLOR,
        )
        val confirmTextColor = intent.getIntExtra(
            ImageCropHelper.EXTRA_CONFIRM_TEXT_COLOR,
            ImageCropBuilder.DEFAULT_BUTTON_TEXT_COLOR,
        )
        val cancelTextSizeSp = intent.getFloatExtra(
            ImageCropHelper.EXTRA_CANCEL_TEXT_SIZE_SP,
            ImageCropBuilder.DEFAULT_BUTTON_TEXT_SIZE_SP,
        )
        val confirmTextSizeSp = intent.getFloatExtra(
            ImageCropHelper.EXTRA_CONFIRM_TEXT_SIZE_SP,
            ImageCropBuilder.DEFAULT_BUTTON_TEXT_SIZE_SP,
        )
        var cancelBg = intent.getIntExtra(
            ImageCropHelper.EXTRA_CANCEL_BG_COLOR,
            ImageCropBuilder.DEFAULT_CANCEL_BG_COLOR,
        )
        var confirmBg = intent.getIntExtra(
            ImageCropHelper.EXTRA_CONFIRM_BG_COLOR,
            ImageCropBuilder.DEFAULT_CONFIRM_BG_COLOR,
        )
        if (confirmBg == ImageCropBuilder.DEFAULT_CONFIRM_BG_COLOR) {
            confirmBg = MaterialColors.getColor(this, R.attr.colorPrimary, confirmBg)
        }
        val cancelWidthDp = intent.getFloatExtra(
            ImageCropHelper.EXTRA_CANCEL_BUTTON_WIDTH_DP,
            ImageCropBuilder.DEFAULT_BUTTON_WIDTH_DP,
        )
        val cancelHeightDp = intent.getFloatExtra(
            ImageCropHelper.EXTRA_CANCEL_BUTTON_HEIGHT_DP,
            ImageCropBuilder.DEFAULT_BUTTON_HEIGHT_DP,
        )
        val confirmWidthDp = intent.getFloatExtra(
            ImageCropHelper.EXTRA_CONFIRM_BUTTON_WIDTH_DP,
            ImageCropBuilder.DEFAULT_BUTTON_WIDTH_DP,
        )
        val confirmHeightDp = intent.getFloatExtra(
            ImageCropHelper.EXTRA_CONFIRM_BUTTON_HEIGHT_DP,
            ImageCropBuilder.DEFAULT_BUTTON_HEIGHT_DP,
        )

        if (!TextUtils.isEmpty(cancelText)) {
            btnCancel.text = cancelText
        }
        if (!TextUtils.isEmpty(confirmText)) {
            btnConfirm.text = confirmText
        }
        btnCancel.setTextColor(cancelTextColor)
        btnConfirm.setTextColor(confirmTextColor)
        btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, cancelTextSizeSp)
        btnConfirm.setTextSize(TypedValue.COMPLEX_UNIT_SP, confirmTextSizeSp)
        btnCancel.background = createRoundRippleBackground(cancelBg)
        btnConfirm.background = createRoundRippleBackground(confirmBg)
        applyButtonSize(btnCancel, cancelWidthDp, cancelHeightDp)
        applyButtonSize(btnConfirm, confirmWidthDp, confirmHeightDp)
    }

    private fun applyButtonSize(button: MaterialTextView, widthDp: Float, heightDp: Float) {
        val lp = button.layoutParams
        if (lp !is LinearLayout.LayoutParams) {
            return
        }
        if (widthDp > 0) {
            lp.width = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                widthDp,
                resources.displayMetrics,
            ).roundToInt()
            lp.weight = 0f
        } else {
            lp.width = 0
            lp.weight = 1f
        }
        val resolvedHeight =
            if (heightDp > 0) heightDp else ImageCropBuilder.DEFAULT_BUTTON_HEIGHT_DP
        lp.height = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            resolvedHeight,
            resources.displayMetrics,
        ).roundToInt()
        button.layoutParams = lp
    }

    private fun createRoundRippleBackground(@ColorInt solidColor: Int): RippleDrawable {
        val radius = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            24f,
            resources.displayMetrics,
        )
        val shape = GradientDrawable()
        shape.shape = GradientDrawable.RECTANGLE
        shape.cornerRadius = radius
        shape.setColor(solidColor)
        if (Color.alpha(solidColor) < 0xCC) {
            shape.setStroke(
                TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    1f,
                    resources.displayMetrics,
                ).roundToInt(),
                0xCCFFFFFF.toInt(),
            )
        }
        return RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x40FFFFFF),
            shape,
            null,
        )
    }

    private fun onCancelClick() {
        deliverCancel()
        finish()
    }

    private fun onConfirmClick() {
        val bitmap = sourceBitmap
        if (bitmap == null) {
            deliverError(getString(MediaR.string.media_crop_load_failed), null)
            finish()
            return
        }
        val cropRect = RectF(cropOverlayView.getCropRect())
        val cropped = CropUtil.cropBitmap(
            bitmap,
            cropImageView.getCurrentImageMatrix(),
            cropRect,
            cropShape,
            maxOutputSize,
        )
        if (cropped == null) {
            deliverError(getString(MediaR.string.media_crop_failed), null)
            Toast.makeText(this, MediaR.string.media_crop_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val dir = outputDir
        if (dir.isNullOrEmpty()) {
            deliverError(getString(MediaR.string.media_crop_failed), null)
            cropped.recycle()
            return
        }
        val outFile = CropUtil.resolveOutputFile(dir, outputFileName, cropShape)
        val isPng = cropShape == CropShapeEnum.CIRCLE
                || (outputFileName != null && outputFileName?.lowercase()?.endsWith(".png") == true)
        val saved = CropUtil.saveBitmap(cropped, outFile, isPng)
        if (cropped !== bitmap) {
            cropped.recycle()
        }
        if (!saved) {
            deliverError(getString(MediaR.string.media_crop_save_failed), null)
            Toast.makeText(this, MediaR.string.media_crop_save_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val outUri = ImageCropHelper.fileToUri(this, outFile, fileProviderAuthority)
        deliverSuccess(outFile, outUri)
        finish()
    }

    private fun deliverSuccess(file: File, uri: Uri) {
        if (resultDelivered) {
            return
        }
        resultDelivered = true
        ImageCropHelper.drainListener()?.onCropSuccess(file, uri)
    }

    private fun deliverCancel() {
        if (resultDelivered) {
            return
        }
        resultDelivered = true
        ImageCropHelper.drainListener()?.onCropCancel()
    }

    private fun deliverError(message: String?, throwable: Throwable?) {
        if (resultDelivered) {
            return
        }
        resultDelivered = true
        ImageCropHelper.drainListener()?.onCropError(message, throwable)
    }

    override fun onDestroy() {
        decodeExecutor?.shutdownNow()
        decodeExecutor = null
        if (!resultDelivered) {
            ImageCropHelper.drainListener()
        }
        val bitmap = sourceBitmap
        if (bitmap != null && !bitmap.isRecycled) {
            bitmap.recycle()
            sourceBitmap = null
        }
        super.onDestroy()
    }
}