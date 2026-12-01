package io.coderf.arklab.media.crop

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewConfiguration
import com.google.android.material.imageview.ShapeableImageView
import kotlin.math.max
import kotlin.math.min

/**
 * 支持双指缩放、单指拖动的裁剪预览 ShapeableImageView。
 * 图片拖动与裁剪框缩放互不抢占：默认拖图/双指缩放；
 * 长按裁剪框边缘后进入裁剪框缩放模式。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/7/31 15:51
 * @updated 2026/12/1
 */
open class GestureCropImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ShapeableImageView(context, attrs, defStyleAttr) {

    private val imageMatrixInternal = Matrix()
    private val matrixValues = FloatArray(9)
    private lateinit var scaleGestureDetector: ScaleGestureDetector
    private lateinit var gestureDetector: GestureDetector
    private var cropOverlayView: CropOverlayView? = null
    private var lastX: Float = 0f
    private var lastY: Float = 0f
    private var isDragging: Boolean = false
    private var downX: Float = 0f
    private var downY: Float = 0f
    private var movedBeforeLongPress: Boolean = false
    private var touchSlop: Int = 0
    private var minScale: Float = 1f
    private var maxScale: Float = 5f
    private var baseScale: Float = 1f
    private var hasFittedOnce: Boolean = false

    init {
        initGestures(context)
    }

    private fun initGestures(context: Context) {
        scaleType = ScaleType.MATRIX
        isClickable = true
        touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        scaleGestureDetector = ScaleGestureDetector(context, ScaleListener())
        gestureDetector = GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onLongPress(e: MotionEvent) {
                    tryEnterCropResize(e.x, e.y)
                }
            },
        )
    }

    fun setCropOverlayView(cropOverlayView: CropOverlayView?) {
        this.cropOverlayView = cropOverlayView
        hasFittedOnce = false
    }

    override fun setImageBitmap(bm: Bitmap?) {
        super.setImageBitmap(bm)
        hasFittedOnce = false
        scheduleFitWhenReady()
    }

    fun scheduleFitWhenReady() {
        post {
            if (resetToFitCrop()) {
                return@post
            }
            post { resetToFitCrop() }
        }
    }

    fun resetToFitCrop(): Boolean {
        val bitmap = getBitmapSafe() ?: return false
        val overlay = cropOverlayView ?: return false
        if (!overlay.isCropRectReady() || width == 0 || height == 0) {
            return false
        }
        if (width != overlay.width || height != overlay.height) {
            return false
        }
        val crop = overlay.getCropRect()
        val fitX = width / bitmap.width.toFloat()
        val fitY = height / bitmap.height.toFloat()
        val fitScale = min(fitX, fitY)
        val coverCropX = crop.width() / bitmap.width.toFloat()
        val coverCropY = crop.height() / bitmap.height.toFloat()
        val coverCrop = max(coverCropX, coverCropY)
        baseScale = max(fitScale, coverCrop)
        minScale = coverCrop
        maxScale = baseScale * 5f
        imageMatrixInternal.reset()
        imageMatrixInternal.postScale(baseScale, baseScale)
        val scaledW = bitmap.width * baseScale
        val scaledH = bitmap.height * baseScale
        val dx = width / 2f - scaledW / 2f
        val dy = height / 2f - scaledH / 2f
        imageMatrixInternal.postTranslate(dx, dy)
        boundTranslation()
        imageMatrix = imageMatrixInternal
        hasFittedOnce = true
        return true
    }

    fun ensureImageCoversCrop() {
        if (!hasFittedOnce) {
            return
        }
        val bitmap = getBitmapSafe() ?: return
        val overlay = cropOverlayView ?: return
        if (!overlay.isCropRectReady()) {
            return
        }
        val crop = overlay.getCropRect()
        val needScaleX = crop.width() / bitmap.width.toFloat()
        val needScaleY = crop.height() / bitmap.height.toFloat()
        val needScale = max(needScaleX, needScaleY)
        minScale = needScale
        maxScale = max(needScale * 5f, maxScale)
        val current = getCurrentScale()
        if (current < needScale && current > 0f) {
            val factor = needScale / current
            imageMatrixInternal.postScale(factor, factor, crop.centerX(), crop.centerY())
        }
        boundTranslation()
        imageMatrix = imageMatrixInternal
    }

    fun getCurrentImageMatrix(): Matrix = Matrix(imageMatrixInternal)

    private fun tryEnterCropResize(x: Float, y: Float) {
        if (movedBeforeLongPress) {
            return
        }
        val overlay = cropOverlayView ?: return
        if (!overlay.isCropFrameScalable()) {
            return
        }
        val mode = overlay.hitEdgeMode(x, y)
        if (mode == CropOverlayView.TOUCH_NONE) {
            return
        }
        if (overlay.beginResize(mode)) {
            isDragging = false
            lastX = x
            lastY = y
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    private fun getBitmapSafe(): Bitmap? {
        val drawable = drawable ?: return null
        if (drawable is BitmapDrawable) {
            return drawable.bitmap
        }
        return null
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        val overlay = cropOverlayView
        val resizing = overlay?.isResizing() == true
        if (!resizing) {
            scaleGestureDetector.onTouchEvent(event)
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                lastX = downX
                lastY = downY
                movedBeforeLongPress = false
                isDragging = true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                if (overlay?.isResizing() == true) {
                    overlay.endResize()
                }
                isDragging = false
            }

            MotionEvent.ACTION_MOVE -> {
                val x = event.x
                val y = event.y
                if (!movedBeforeLongPress) {
                    val slopX = x - downX
                    val slopY = y - downY
                    if (slopX * slopX + slopY * slopY > touchSlop * touchSlop) {
                        movedBeforeLongPress = true
                    }
                }
                if (overlay?.isResizing() == true) {
                    val dx = x - lastX
                    val dy = y - lastY
                    overlay.applyResizeDelta(dx, dy)
                    ensureImageCoversCrop()
                    lastX = x
                    lastY = y
                } else if (isDragging && !scaleGestureDetector.isInProgress && event.pointerCount == 1) {
                    val dx = x - lastX
                    val dy = y - lastY
                    imageMatrixInternal.postTranslate(dx, dy)
                    boundTranslation()
                    imageMatrix = imageMatrixInternal
                    lastX = x
                    lastY = y
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (overlay?.isResizing() == true) {
                    overlay.endResize()
                }
                isDragging = false
                movedBeforeLongPress = false
            }
        }
        return true
    }

    private fun boundTranslation() {
        val bitmap = getBitmapSafe() ?: return
        val overlay = cropOverlayView ?: return
        if (!overlay.isCropRectReady()) {
            return
        }
        val crop = overlay.getCropRect()
        val imageRect = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
        imageMatrixInternal.mapRect(imageRect)

        var dx = 0f
        var dy = 0f
        if (imageRect.width() + 0.5f >= crop.width()) {
            if (imageRect.left > crop.left) {
                dx = crop.left - imageRect.left
            } else if (imageRect.right < crop.right) {
                dx = crop.right - imageRect.right
            }
        } else {
            dx = crop.centerX() - imageRect.centerX()
        }
        if (imageRect.height() + 0.5f >= crop.height()) {
            if (imageRect.top > crop.top) {
                dy = crop.top - imageRect.top
            } else if (imageRect.bottom < crop.bottom) {
                dy = crop.bottom - imageRect.bottom
            }
        } else {
            dy = crop.centerY() - imageRect.centerY()
        }
        if (dx != 0f || dy != 0f) {
            imageMatrixInternal.postTranslate(dx, dy)
        }
    }

    private fun getCurrentScale(): Float {
        imageMatrixInternal.getValues(matrixValues)
        return matrixValues[Matrix.MSCALE_X]
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val overlay = cropOverlayView
            if (overlay?.isResizing() == true) {
                return false
            }
            var scaleFactor = detector.scaleFactor
            val current = getCurrentScale()
            if (current <= 0f) {
                return false
            }
            val target = current * scaleFactor
            if (target < minScale) {
                scaleFactor = minScale / current
            } else if (target > maxScale) {
                scaleFactor = maxScale / current
            }
            imageMatrixInternal.postScale(
                scaleFactor,
                scaleFactor,
                detector.focusX,
                detector.focusY,
            )
            boundTranslation()
            imageMatrix = imageMatrixInternal
            return true
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && (w != oldw || h != oldh)) {
            hasFittedOnce = false
            scheduleFitWhenReady()
        }
    }
}