package io.coderf.arklab.media.crop

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.annotation.ColorInt
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 裁剪遮罩层：半透明蒙版 + 圆形/矩形裁剪框描边。
 * 本身不拦截触摸；由 [GestureCropImageView] 长按边缘后调用缩放 API。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/7/31 15:51
 * @updated 2026/12/1
 */
open class CropOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var cropShape: CropShapeEnum = CropShapeEnum.SQUARE
    private var aspectX: Int = 1
    private var aspectY: Int = 1
    private var freeCrop: Boolean = false
    private var initialCropScale: Float = 0.7f
    private var cropMargin: Float = 0f
    private var edgeHitThickness: Float = 0f
    private var minCropSize: Float = 0f
    private var cropFrameScalable: Boolean = true
    private var resizing: Boolean = false
    private var resizeMode: Int = TOUCH_NONE

    private val cropRect = RectF()
    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val activeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clipPath = Path()
    private var onCropRectChangeListener: OnCropRectChangeListener? = null

    interface OnCropRectChangeListener {
        fun onCropRectChanged(cropRect: RectF)
    }

    init {
        initOverlay(context)
    }

    private fun initOverlay(context: Context) {
        isClickable = false
        isFocusable = false
        cropMargin = dp(context, ImageCropBuilder.DEFAULT_CROP_EDGE_INSET_DP)
        initialCropScale = ImageCropBuilder.DEFAULT_INITIAL_CROP_SCALE
        edgeHitThickness = dp(context, 28f)
        minCropSize = dp(context, 80f)
        dimPaint.color = Color.parseColor("#99000000")
        dimPaint.style = Paint.Style.FILL
        borderPaint.color = Color.WHITE
        borderPaint.style = Paint.Style.STROKE
        borderPaint.strokeWidth = dp(context, 2f)
        activeBorderPaint.color = Color.WHITE
        activeBorderPaint.style = Paint.Style.STROKE
        activeBorderPaint.strokeWidth = dp(context, 3.5f)
        gridPaint.color = Color.parseColor("#66FFFFFF")
        gridPaint.style = Paint.Style.STROKE
        gridPaint.strokeWidth = dp(context, 0.8f)
        setWillNotDraw(false)
    }

    private fun dp(context: Context, dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics,
        )
    }

    fun setCropConfig(cropShape: CropShapeEnum, aspectX: Int, aspectY: Int, freeCrop: Boolean) {
        this.cropShape = cropShape
        this.aspectX = max(1, aspectX)
        this.aspectY = max(1, aspectY)
        this.freeCrop = freeCrop && cropShape == CropShapeEnum.RECTANGLE
        if (width > 0 && height > 0) {
            recalculateCropRect(width, height)
            notifyCropRectChanged()
        }
        invalidate()
    }

    fun setCropEdgeInsetPx(cropEdgeInsetPx: Float) {
        cropMargin = max(0f, cropEdgeInsetPx)
        if (width > 0 && height > 0) {
            recalculateCropRect(width, height)
            notifyCropRectChanged()
        }
        invalidate()
    }

    fun setInitialCropScale(initialCropScale: Float) {
        this.initialCropScale = if (initialCropScale <= 0f) {
            ImageCropBuilder.DEFAULT_INITIAL_CROP_SCALE
        } else {
            min(1f, initialCropScale)
        }
        if (width > 0 && height > 0) {
            recalculateCropRect(width, height)
            notifyCropRectChanged()
        }
        invalidate()
    }

    fun getCropEdgeInsetPx(): Float = cropMargin

    fun setCropConfig(cropShape: CropShapeEnum, aspectX: Int, aspectY: Int) {
        setCropConfig(cropShape, aspectX, aspectY, false)
    }

    fun isFreeCrop(): Boolean = freeCrop

    fun setCropFrameScalable(cropFrameScalable: Boolean) {
        this.cropFrameScalable = cropFrameScalable
        if (!cropFrameScalable) {
            endResize()
        }
        invalidate()
    }

    fun isCropFrameScalable(): Boolean = cropFrameScalable

    fun setBorderColor(@ColorInt borderColor: Int) {
        borderPaint.color = borderColor
        activeBorderPaint.color = borderColor
        val alpha = Color.alpha(borderColor)
        val grid = Color.argb(
            max(60, alpha / 2),
            Color.red(borderColor),
            Color.green(borderColor),
            Color.blue(borderColor),
        )
        gridPaint.color = grid
        invalidate()
    }

    fun setGridColor(@ColorInt gridColor: Int) {
        gridPaint.color = gridColor
        invalidate()
    }

    fun setDimColor(@ColorInt dimColor: Int) {
        dimPaint.color = dimColor
        invalidate()
    }

    fun setOnCropRectChangeListener(listener: OnCropRectChangeListener?) {
        onCropRectChangeListener = listener
    }

    fun getCropRect(): RectF = cropRect

    fun isCropRectReady(): Boolean {
        return width > 0 && height > 0 && !cropRect.isEmpty
    }

    fun getCropShape(): CropShapeEnum = cropShape

    fun isResizing(): Boolean = resizing

    fun isOnCropEdge(x: Float, y: Float): Boolean {
        return cropFrameScalable && hitEdgeMode(x, y) != TOUCH_NONE
    }

    fun hitEdgeMode(x: Float, y: Float): Int {
        if (!cropFrameScalable || cropRect.isEmpty) {
            return TOUCH_NONE
        }
        val left = cropRect.left
        val top = cropRect.top
        val right = cropRect.right
        val bottom = cropRect.bottom
        val nearLeft =
            abs(x - left) <= edgeHitThickness && y >= top - edgeHitThickness && y <= bottom + edgeHitThickness
        val nearRight =
            abs(x - right) <= edgeHitThickness && y >= top - edgeHitThickness && y <= bottom + edgeHitThickness
        val nearTop =
            abs(y - top) <= edgeHitThickness && x >= left - edgeHitThickness && x <= right + edgeHitThickness
        val nearBottom =
            abs(y - bottom) <= edgeHitThickness && x >= left - edgeHitThickness && x <= right + edgeHitThickness
        if (!nearLeft && !nearRight && !nearTop && !nearBottom) {
            return TOUCH_NONE
        }
        if (nearLeft && nearTop) {
            return TOUCH_LEFT_TOP
        }
        if (nearRight && nearTop) {
            return TOUCH_RIGHT_TOP
        }
        if (nearLeft && nearBottom) {
            return TOUCH_LEFT_BOTTOM
        }
        if (nearRight && nearBottom) {
            return TOUCH_RIGHT_BOTTOM
        }
        if (freeCrop) {
            if (nearLeft) return TOUCH_LEFT
            if (nearRight) return TOUCH_RIGHT
            if (nearTop) return TOUCH_TOP
            return TOUCH_BOTTOM
        }
        val preferLeft = abs(x - left) <= abs(x - right)
        val preferTop = abs(y - top) <= abs(y - bottom)
        if (preferLeft && preferTop) return TOUCH_LEFT_TOP
        if (!preferLeft && preferTop) return TOUCH_RIGHT_TOP
        if (preferLeft) return TOUCH_LEFT_BOTTOM
        return TOUCH_RIGHT_BOTTOM
    }

    fun beginResize(mode: Int): Boolean {
        if (!cropFrameScalable || mode == TOUCH_NONE || cropRect.isEmpty) {
            return false
        }
        resizing = true
        resizeMode = mode
        invalidate()
        return true
    }

    fun applyResizeDelta(dx: Float, dy: Float) {
        if (!resizing || resizeMode == TOUCH_NONE) {
            return
        }
        if (freeCrop) {
            resizeCropRectFree(resizeMode, dx, dy)
        } else {
            resizeCropRectLocked(resizeMode, dx, dy)
        }
        invalidate()
        notifyCropRectChanged()
    }

    fun endResize() {
        resizing = false
        resizeMode = TOUCH_NONE
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recalculateCropRect(w, h)
        notifyCropRectChanged()
    }

    private fun recalculateCropRect(viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) {
            return
        }
        val availableW = viewWidth - cropMargin * 2f
        val availableH = viewHeight - cropMargin * 2f
        if (availableW <= 0 || availableH <= 0) {
            return
        }
        val scale = if (initialCropScale <= 0f) {
            ImageCropBuilder.DEFAULT_INITIAL_CROP_SCALE
        } else {
            min(1f, initialCropScale)
        }
        var cropW: Float
        var cropH: Float
        if (freeCrop) {
            cropW = availableW * scale
            cropH = availableH * scale
        } else {
            val ratio = aspectX * 1f / aspectY
            val maxW = availableW * scale
            val maxH = availableH * scale
            if (maxW / maxH > ratio) {
                cropH = maxH
                cropW = cropH * ratio
            } else {
                cropW = maxW
                cropH = cropW / ratio
            }
        }
        cropW = max(minCropSize, min(cropW, availableW))
        cropH = max(minCropSize, min(cropH, availableH))
        var left = (viewWidth - cropW) / 2f
        var top = (viewHeight - cropH) / 2f
        left = max(cropMargin, min(left, viewWidth - cropMargin - cropW))
        top = max(cropMargin, min(top, viewHeight - cropMargin - cropH))
        cropRect.set(left, top, left + cropW, top + cropH)
    }

    private fun notifyCropRectChanged() {
        val listener = onCropRectChangeListener
        if (listener != null && !cropRect.isEmpty) {
            listener.onCropRectChanged(RectF(cropRect))
        }
    }

    private fun resizeCropRectFree(mode: Int, dx: Float, dy: Float) {
        var left = cropRect.left
        var top = cropRect.top
        var right = cropRect.right
        var bottom = cropRect.bottom
        val maxRight = width - cropMargin
        val maxBottom = height - cropMargin
        when (mode) {
            TOUCH_LEFT, TOUCH_LEFT_TOP, TOUCH_LEFT_BOTTOM ->
                left = min(right - minCropSize, max(cropMargin, left + dx))

            TOUCH_RIGHT, TOUCH_RIGHT_TOP, TOUCH_RIGHT_BOTTOM ->
                right = max(left + minCropSize, min(maxRight, right + dx))
        }
        when (mode) {
            TOUCH_TOP, TOUCH_LEFT_TOP, TOUCH_RIGHT_TOP ->
                top = min(bottom - minCropSize, max(cropMargin, top + dy))

            TOUCH_BOTTOM, TOUCH_LEFT_BOTTOM, TOUCH_RIGHT_BOTTOM ->
                bottom = max(top + minCropSize, min(maxBottom, bottom + dy))
        }
        cropRect.set(left, top, right, bottom)
    }

    private fun resizeCropRectLocked(mode: Int, dx: Float, dy: Float) {
        val ratio = aspectX * 1f / aspectY
        var left = cropRect.left
        var top = cropRect.top
        var right = cropRect.right
        var bottom = cropRect.bottom
        var minW = minCropSize
        var minH = minCropSize / ratio
        if (minH < minCropSize) {
            minH = minCropSize
            minW = minH * ratio
        }
        val maxRight = width - cropMargin
        val maxBottom = height - cropMargin

        when (mode) {
            TOUCH_LEFT_TOP -> {
                val widthByX = right - (left + dx)
                val heightByY = bottom - (top + dy)
                var newW = min(widthByX, heightByY * ratio)
                newW = max(minW, newW)
                var newH = newW / ratio
                var newLeft = right - newW
                var newTop = bottom - newH
                if (newLeft < cropMargin) {
                    newLeft = cropMargin
                    newW = right - newLeft
                    newH = newW / ratio
                    newTop = bottom - newH
                }
                if (newTop < cropMargin) {
                    newTop = cropMargin
                    newH = bottom - newTop
                    newW = newH * ratio
                    newLeft = right - newW
                }
                left = newLeft
                top = newTop
            }

            TOUCH_RIGHT_TOP -> {
                val widthByX = (right + dx) - left
                val heightByY = bottom - (top + dy)
                var newW = min(widthByX, heightByY * ratio)
                newW = max(minW, newW)
                var newH = newW / ratio
                var newRight = left + newW
                var newTop = bottom - newH
                if (newRight > maxRight) {
                    newRight = maxRight
                    newW = newRight - left
                    newH = newW / ratio
                    newTop = bottom - newH
                }
                if (newTop < cropMargin) {
                    newTop = cropMargin
                    newH = bottom - newTop
                    newW = newH * ratio
                    newRight = left + newW
                }
                right = newRight
                top = newTop
            }

            TOUCH_LEFT_BOTTOM -> {
                val widthByX = right - (left + dx)
                val heightByY = (bottom + dy) - top
                var newW = min(widthByX, heightByY * ratio)
                newW = max(minW, newW)
                var newH = newW / ratio
                var newLeft = right - newW
                var newBottom = top + newH
                if (newLeft < cropMargin) {
                    newLeft = cropMargin
                    newW = right - newLeft
                    newH = newW / ratio
                    newBottom = top + newH
                }
                if (newBottom > maxBottom) {
                    newBottom = maxBottom
                    newH = newBottom - top
                    newW = newH * ratio
                    newLeft = right - newW
                }
                left = newLeft
                bottom = newBottom
            }

            TOUCH_RIGHT_BOTTOM -> {
                val widthByX = (right + dx) - left
                val heightByY = (bottom + dy) - top
                var newW = min(widthByX, heightByY * ratio)
                newW = max(minW, newW)
                var newH = newW / ratio
                var newRight = left + newW
                var newBottom = top + newH
                if (newRight > maxRight) {
                    newRight = maxRight
                    newW = newRight - left
                    newH = newW / ratio
                    newBottom = top + newH
                }
                if (newBottom > maxBottom) {
                    newBottom = maxBottom
                    newH = newBottom - top
                    newW = newH * ratio
                    newRight = left + newW
                }
                right = newRight
                bottom = newBottom
            }
        }
        cropRect.set(left, top, right, bottom)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (cropRect.isEmpty) {
            return
        }
        val save = canvas.save()
        clipPath.reset()
        if (cropShape == CropShapeEnum.CIRCLE) {
            val cx = cropRect.centerX()
            val cy = cropRect.centerY()
            val radius = min(cropRect.width(), cropRect.height()) / 2f
            clipPath.addCircle(cx, cy, radius, Path.Direction.CW)
        } else {
            clipPath.addRect(cropRect, Path.Direction.CW)
        }
        canvas.clipOutPath(clipPath)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
        canvas.restoreToCount(save)

        val stroke = if (resizing) activeBorderPaint else borderPaint
        if (cropShape == CropShapeEnum.CIRCLE) {
            val cx = cropRect.centerX()
            val cy = cropRect.centerY()
            val radius = min(cropRect.width(), cropRect.height()) / 2f
            canvas.drawCircle(cx, cy, radius, stroke)
        } else {
            canvas.drawRect(cropRect, stroke)
            val thirdW = cropRect.width() / 3f
            val thirdH = cropRect.height() / 3f
            canvas.drawLine(
                cropRect.left + thirdW,
                cropRect.top,
                cropRect.left + thirdW,
                cropRect.bottom,
                gridPaint,
            )
            canvas.drawLine(
                cropRect.left + thirdW * 2,
                cropRect.top,
                cropRect.left + thirdW * 2,
                cropRect.bottom,
                gridPaint,
            )
            canvas.drawLine(
                cropRect.left,
                cropRect.top + thirdH,
                cropRect.right,
                cropRect.top + thirdH,
                gridPaint,
            )
            canvas.drawLine(
                cropRect.left,
                cropRect.top + thirdH * 2,
                cropRect.right,
                cropRect.top + thirdH * 2,
                gridPaint,
            )
        }
    }

    companion object {
        const val TOUCH_NONE: Int = 0

        const val TOUCH_LEFT_TOP: Int = 1

        const val TOUCH_RIGHT_TOP: Int = 2

        const val TOUCH_LEFT_BOTTOM: Int = 3

        const val TOUCH_RIGHT_BOTTOM: Int = 4

        const val TOUCH_LEFT: Int = 5

        const val TOUCH_RIGHT: Int = 6

        const val TOUCH_TOP: Int = 7

        const val TOUCH_BOTTOM: Int = 8
    }
}