package io.coderf.arklab.common.widget.gallery.attacher

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.View.OnLongClickListener
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.Interpolator
import android.widget.ImageView
import android.widget.OverScroller
import com.google.android.material.imageview.ShapeableImageView
import io.coderf.arklab.common.widget.gallery.config.PreviewGalleryConfig
import io.coderf.arklab.common.widget.gallery.config.PreviewGalleryZoomConfig
import io.coderf.arklab.common.widget.gallery.gestures.OnGestureListener
import io.coderf.arklab.common.widget.gallery.gestures.ZoomGestureDetector
import io.coderf.arklab.common.widget.gallery.inter.IPhotoView
import io.coderf.arklab.common.widget.gallery.listener.DefaultOnDoubleTapListener
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 图片缩放、拖动和惯性滑动的实际控制器，挂在 [ShapeableImageView] 上。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:54
 */
@SuppressLint("ClickableViewAccessibility")
class PhotoViewAttacher(
    imageView: ShapeableImageView,
) : View.OnTouchListener, OnGestureListener {

    fun interface OnMatrixChangedListener {
        fun onMatrixChanged(rect: RectF)
    }

    fun interface OnPhotoTapListener {
        fun onPhotoTap(view: View?, x: Float, y: Float)
    }

    fun interface OnViewTapListener {
        fun onViewTap(view: View?, x: Float, y: Float)
    }

    private var imageView: ShapeableImageView? = imageView

    private var zoomConfig: PreviewGalleryZoomConfig = PreviewGalleryConfig.getGlobalZoomConfig()

    private var minScale = IPhotoView.DEFAULT_MIN_SCALE
    private var midScale = IPhotoView.DEFAULT_MID_SCALE
    private var maxScale = IPhotoView.DEFAULT_MAX_SCALE
    private var zoomDuration = IPhotoView.DEFAULT_ZOOM_DURATION

    private var allowParentInterceptOnEdge = true

    private val gestureDetector: GestureDetector
    private val scaleDragDetector: ZoomGestureDetector

    private val baseMatrix = Matrix()
    private val drawMatrix = Matrix()
    private val suppMatrix = Matrix()
    private val displayRect = RectF()
    private val matrixValues = FloatArray(9)

    private var matrixChangeListener: OnMatrixChangedListener? = null
    private var photoTapListener: OnPhotoTapListener? = null
    private var viewTapListener: OnViewTapListener? = null
    private var longClickListener: OnLongClickListener? = null

    private var currentFlingRunnable: FlingRunnable? = null
    private var zoomAnimator: ValueAnimator? = null

    private var lastScaleFocusX = 0f
    private var lastScaleFocusY = 0f
    private var hasScaleFocus = false
    private var scrollEdge = EDGE_BOTH

    private var zoomEnabled = false
    private var scaleType: ImageView.ScaleType = ImageView.ScaleType.FIT_CENTER

    private val layoutChangeListener =
        View.OnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (left != oldLeft || top != oldTop || right != oldRight || bottom != oldBottom) {
                val view = getImageView() ?: return@OnLayoutChangeListener
                updateBaseMatrix(view.drawable)
            }
        }

    init {
        imageView.setOnTouchListener(this)
        imageView.addOnLayoutChangeListener(layoutChangeListener)
        if (imageView !is IPhotoView && imageView.scaleType != ImageView.ScaleType.MATRIX) {
            imageView.scaleType = ImageView.ScaleType.MATRIX
        }

        scaleDragDetector = ZoomGestureDetector(imageView.context).also {
            it.setOnGestureListener(this)
        }
        gestureDetector = GestureDetector(
            imageView.context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onLongPress(event: MotionEvent) {
                    longClickListener?.onLongClick(getImageView())
                }
            },
        )
        if (!imageView.isInEditMode) {
            gestureDetector.setOnDoubleTapListener(DefaultOnDoubleTapListener(this))
            applyZoomConfig(zoomConfig)
            setZoomable(true)
        }
    }

    fun applyZoomConfig(config: PreviewGalleryZoomConfig?) {
        zoomConfig = config ?: PreviewGalleryConfig.getGlobalZoomConfig()
        maxScale = zoomConfig.defaultMaxScale
    }

    fun getZoomConfig(): PreviewGalleryZoomConfig = zoomConfig

    fun setOnDoubleTapListener(listener: GestureDetector.OnDoubleTapListener?) {
        gestureDetector.setOnDoubleTapListener(
            listener ?: DefaultOnDoubleTapListener(this),
        )
    }

    fun canZoom(): Boolean = zoomEnabled

    fun cleanup() {
        val view = imageView ?: return
        view.removeOnLayoutChangeListener(layoutChangeListener)
        view.setOnTouchListener(null)
        cancelFling()
        cancelZoomAnimation()
        gestureDetector.setOnDoubleTapListener(null)
        matrixChangeListener = null
        photoTapListener = null
        viewTapListener = null
        longClickListener = null
        imageView = null
    }

    fun getDisplayRect(): RectF? {
        checkMatrixBounds()
        return getDisplayRect(getDrawMatrix())
    }

    fun setDisplayMatrix(finalMatrix: Matrix?): Boolean {
        requireNotNull(finalMatrix) { "Matrix cannot be null" }
        val view = getImageView() ?: return false
        if (view.drawable == null) return false
        suppMatrix.set(finalMatrix)
        setImageViewMatrix(getDrawMatrix())
        checkMatrixBounds()
        return true
    }

    fun setRotationTo(degrees: Float) {
        suppMatrix.setRotate(degrees % 360)
        checkAndDisplayMatrix()
    }

    fun setRotationBy(degrees: Float) {
        suppMatrix.postRotate(degrees % 360)
        checkAndDisplayMatrix()
    }

    fun getImageView(): ShapeableImageView? = imageView

    fun getMinimumScale(): Float = minScale

    fun getMediumScale(): Float = midScale

    fun getMaximumScale(): Float = maxScale

    fun getScale(): Float {
        val scaleX = getValue(suppMatrix, Matrix.MSCALE_X).toDouble()
        val skewY = getValue(suppMatrix, Matrix.MSKEW_Y).toDouble()
        return sqrt(scaleX.pow(2) + skewY.pow(2)).toFloat()
    }

    fun getScaleType(): ImageView.ScaleType = scaleType

    override fun onDrag(dx: Float, dy: Float) {
        if (scaleDragDetector.isScaling()) return
        val view = getImageView() ?: return
        suppMatrix.postTranslate(dx, dy)
        checkAndDisplayMatrix()

        val parent = view.parent
        if (allowParentInterceptOnEdge && !scaleDragDetector.isScaling()) {
            if (scrollEdge == EDGE_BOTH ||
                (scrollEdge == EDGE_LEFT && dx >= 1f) ||
                (scrollEdge == EDGE_RIGHT && dx <= -1f)
            ) {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        } else {
            parent?.requestDisallowInterceptTouchEvent(true)
        }
    }

    override fun onFling(startX: Float, startY: Float, velocityX: Float, velocityY: Float) {
        val currentScale = getScale()
        if (currentScale < minScale || currentScale > maxScale) return
        val view = getImageView() ?: return
        val runnable = FlingRunnable(view.context)
        currentFlingRunnable = runnable
        runnable.fling(
            getImageViewWidth(view),
            getImageViewHeight(view),
            velocityX.toInt(),
            velocityY.toInt(),
        )
        view.post(runnable)
    }

    override fun onScale(scaleFactor: Float, focusX: Float, focusY: Float) {
        if (scaleFactor == 0f || scaleFactor.isNaN() || scaleFactor.isInfinite()) return
        val currentScale = getScale()
        if (currentScale <= 0f) return

        lastScaleFocusX = focusX
        lastScaleFocusY = focusY
        hasScaleFocus = true

        val adjusted = applyOverscrollScaleFactor(currentScale, scaleFactor)
        if (adjusted == 1f) return
        suppMatrix.postScale(adjusted, adjusted, focusX, focusY)
        checkAndDisplayMatrix()
    }

    private fun applyOverscrollScaleFactor(currentScale: Float, scaleFactor: Float): Float {
        var factor = scaleFactor
        val bounceEnabled = zoomConfig.isOverscrollBounceEnabled
        var overscrollRatio = if (bounceEnabled) zoomConfig.overscrollMaxRatio else 1f
        if (overscrollRatio < 1f) overscrollRatio = 1f
        val maxOverScale = maxScale * overscrollRatio
        var minOverScale = if (bounceEnabled) minScale / overscrollRatio else minScale
        if (minOverScale <= 0f) minOverScale = minScale

        when {
            factor > 1f -> {
                if (currentScale >= maxScale) {
                    if (!bounceEnabled) return 1f
                    val extra = currentScale / maxScale
                    factor = 1f + (factor - 1f) / (extra * extra)
                    if (currentScale * factor > maxOverScale) {
                        factor = maxOverScale / currentScale
                    }
                } else if (currentScale * factor > maxOverScale) {
                    factor = maxOverScale / currentScale
                }
            }

            factor < 1f -> {
                if (currentScale <= minScale && bounceEnabled) {
                    val extra = minScale / max(currentScale, 0.01f)
                    factor = 1f - (1f - factor) / (extra * extra)
                    if (currentScale * factor < minOverScale) {
                        factor = minOverScale / currentScale
                    }
                } else if (bounceEnabled && currentScale * factor < minOverScale) {
                    factor = minOverScale / currentScale
                }
            }
        }
        return factor
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View, ev: MotionEvent): Boolean {
        var handled = false
        if (!zoomEnabled || (v as? ShapeableImageView)?.drawable == null) {
            return false
        }
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                v.parent?.requestDisallowInterceptTouchEvent(true)
                cancelFling()
                cancelZoomAnimation()
            }

            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                if (postBounceIfNeeded(v)) {
                    handled = true
                }
            }
        }
        if (scaleDragDetector.onTouchEvent(ev)) {
            handled = true
        }
        if (gestureDetector.onTouchEvent(ev)) {
            handled = true
        }
        return handled
    }

    fun setAllowParentInterceptOnEdge(allow: Boolean) {
        allowParentInterceptOnEdge = allow
    }

    fun setMinimumScale(minimumScale: Float) {
        checkZoomLevels(minimumScale, midScale, maxScale)
        minScale = minimumScale
    }

    fun setMediumScale(mediumScale: Float) {
        checkZoomLevels(minScale, mediumScale, maxScale)
        midScale = mediumScale
    }

    fun setMaximumScale(maximumScale: Float) {
        checkZoomLevels(minScale, midScale, maximumScale)
        maxScale = maximumScale
    }

    fun setOnLongClickListener(listener: OnLongClickListener?) {
        longClickListener = listener
    }

    fun setOnMatrixChangeListener(listener: OnMatrixChangedListener?) {
        matrixChangeListener = listener
    }

    fun setOnPhotoTapListener(listener: OnPhotoTapListener?) {
        photoTapListener = listener
    }

    fun getOnPhotoTapListener(): OnPhotoTapListener? = photoTapListener

    fun setOnViewTapListener(listener: OnViewTapListener?) {
        viewTapListener = listener
    }

    fun getOnViewTapListener(): OnViewTapListener? = viewTapListener

    fun setScale(scale: Float) {
        setScale(scale, animate = false)
    }

    fun setScale(scale: Float, animate: Boolean) {
        val view = getImageView() ?: return
        setScale(scale, view.right / 2f, view.bottom / 2f, animate)
    }

    fun setScale(scale: Float, focalX: Float, focalY: Float, animate: Boolean) {
        val view = getImageView() ?: return
        if (scale < minScale || scale > maxScale) return
        if (animate) {
            animateZoom(getScale(), scale, focalX, focalY, zoomDuration, sInterpolator)
        } else {
            cancelZoomAnimation()
            suppMatrix.setScale(scale, scale, focalX, focalY)
            checkAndDisplayMatrix()
        }
    }

    fun setScaleType(scaleType: ImageView.ScaleType) {
        if (!isSupportedScaleType(scaleType) || scaleType == this.scaleType) return
        this.scaleType = scaleType
        update()
    }

    fun setZoomable(zoomable: Boolean) {
        zoomEnabled = zoomable
        update()
    }

    fun update() {
        val view = getImageView() ?: return
        if (zoomEnabled) {
            if (view !is IPhotoView && view.scaleType != ImageView.ScaleType.MATRIX) {
                view.scaleType = ImageView.ScaleType.MATRIX
            }
            updateBaseMatrix(view.drawable)
        } else {
            resetMatrix()
        }
    }

    fun getDisplayMatrix(): Matrix = Matrix(getDrawMatrix())

    fun getDrawMatrix(): Matrix {
        drawMatrix.set(baseMatrix)
        drawMatrix.postConcat(suppMatrix)
        return drawMatrix
    }

    fun setZoomTransitionDuration(milliseconds: Int) {
        zoomDuration = if (milliseconds < 0) IPhotoView.DEFAULT_ZOOM_DURATION else milliseconds
    }

    private fun cancelFling() {
        currentFlingRunnable?.cancelFling()
        currentFlingRunnable = null
    }

    private fun cancelZoomAnimation() {
        zoomAnimator?.cancel()
        zoomAnimator = null
    }

    private fun postBounceIfNeeded(@Suppress("UNUSED_PARAMETER") view: View): Boolean {
        val currentScale = getScale()
        val belowMin = currentScale < minScale
        val aboveMax = currentScale > maxScale
        if (!belowMin && !aboveMax) {
            hasScaleFocus = false
            return false
        }
        if (aboveMax && !zoomConfig.isOverscrollBounceEnabled) {
            hasScaleFocus = false
            return false
        }
        val rect = getDisplayRect()
        if (rect == null) {
            hasScaleFocus = false
            return false
        }
        val focalX = if (hasScaleFocus) lastScaleFocusX else rect.centerX()
        val focalY = if (hasScaleFocus) lastScaleFocusY else rect.centerY()
        val targetScale = if (belowMin) minScale else maxScale
        cancelFling()
        animateZoom(
            currentScale,
            targetScale,
            focalX,
            focalY,
            BOUNCE_ZOOM_DURATION,
            sBounceInterpolator,
        )
        hasScaleFocus = false
        return true
    }

    private fun animateZoom(
        currentZoom: Float,
        targetZoom: Float,
        focalX: Float,
        focalY: Float,
        durationMs: Int,
        interpolator: Interpolator,
    ) {
        cancelZoomAnimation()
        val start = currentZoom
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs.toLong()
            this.interpolator = interpolator
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                val scale = start + t * (targetZoom - start)
                val current = getScale()
                if (current == 0f) return@addUpdateListener
                val deltaScale = scale / current
                suppMatrix.postScale(deltaScale, deltaScale, focalX, focalY)
                checkAndDisplayMatrix()
            }
        }
        zoomAnimator = animator
        animator.start()
    }

    private fun checkAndDisplayMatrix() {
        if (checkMatrixBounds()) {
            setImageViewMatrix(getDrawMatrix())
        }
    }

    private fun checkImageViewScaleType() {
        val view = getImageView() ?: return
        if (view !is IPhotoView && view.scaleType != ImageView.ScaleType.MATRIX) {
            throw IllegalStateException(
                "The ShapeableImageView's ScaleType has been changed since attaching a PhotoViewAttacher",
            )
        }
    }

    private fun checkMatrixBounds(): Boolean {
        val view = getImageView() ?: return false
        val rect = getDisplayRect(getDrawMatrix()) ?: return false

        val height = rect.height()
        val width = rect.width()
        var deltaX = 0f
        var deltaY = 0f

        val viewHeight = getImageViewHeight(view)
        when {
            height <= viewHeight -> {
                deltaY = when (scaleType) {
                    ImageView.ScaleType.FIT_START -> -rect.top
                    ImageView.ScaleType.FIT_END -> viewHeight - height - rect.top
                    else -> (viewHeight - height) / 2f - rect.top
                }
            }

            rect.top > 0 -> deltaY = -rect.top
            rect.bottom < viewHeight -> deltaY = viewHeight - rect.bottom
        }

        val viewWidth = getImageViewWidth(view)
        when {
            width <= viewWidth -> {
                deltaX = when (scaleType) {
                    ImageView.ScaleType.FIT_START -> -rect.left
                    ImageView.ScaleType.FIT_END -> viewWidth - width - rect.left
                    else -> (viewWidth - width) / 2f - rect.left
                }
                scrollEdge = EDGE_BOTH
            }

            rect.left > 0 -> {
                scrollEdge = EDGE_LEFT
                deltaX = -rect.left
            }

            rect.right < viewWidth -> {
                deltaX = viewWidth - rect.right
                scrollEdge = EDGE_RIGHT
            }

            else -> scrollEdge = EDGE_NONE
        }

        suppMatrix.postTranslate(deltaX, deltaY)
        return true
    }

    private fun getDisplayRect(matrix: Matrix): RectF? {
        val view = getImageView() ?: return null
        val drawable = view.drawable ?: return null
        displayRect.set(0f, 0f, drawable.intrinsicWidth.toFloat(), drawable.intrinsicHeight.toFloat())
        matrix.mapRect(displayRect)
        return displayRect
    }

    private fun getValue(matrix: Matrix, whichValue: Int): Float {
        matrix.getValues(matrixValues)
        return matrixValues[whichValue]
    }

    private fun resetMatrix() {
        suppMatrix.reset()
        setImageViewMatrix(getDrawMatrix())
        checkMatrixBounds()
    }

    private fun setImageViewMatrix(matrix: Matrix) {
        val view = getImageView() ?: return
        checkImageViewScaleType()
        view.imageMatrix = matrix
        matrixChangeListener?.let { listener ->
            getDisplayRect(matrix)?.let { listener.onMatrixChanged(it) }
        }
    }

    private fun updateBaseMatrix(drawable: Drawable?) {
        val view = getImageView() ?: return
        if (drawable == null) return

        val viewWidth = getImageViewWidth(view).toFloat()
        val viewHeight = getImageViewHeight(view).toFloat()
        val drawableWidth = drawable.intrinsicWidth
        val drawableHeight = drawable.intrinsicHeight

        baseMatrix.reset()

        val widthScale = viewWidth / drawableWidth
        val heightScale = viewHeight / drawableHeight

        when (scaleType) {
            ImageView.ScaleType.CENTER -> {
                baseMatrix.postTranslate(
                    (viewWidth - drawableWidth) / 2f,
                    (viewHeight - drawableHeight) / 2f,
                )
            }

            ImageView.ScaleType.CENTER_CROP -> {
                val scale = max(widthScale, heightScale)
                baseMatrix.postScale(scale, scale)
                baseMatrix.postTranslate(
                    (viewWidth - drawableWidth * scale) / 2f,
                    (viewHeight - drawableHeight * scale) / 2f,
                )
            }

            ImageView.ScaleType.CENTER_INSIDE -> {
                val scale = min(1f, min(widthScale, heightScale))
                baseMatrix.postScale(scale, scale)
                baseMatrix.postTranslate(
                    (viewWidth - drawableWidth * scale) / 2f,
                    (viewHeight - drawableHeight * scale) / 2f,
                )
            }

            else -> {
                val tempSrc = RectF(0f, 0f, drawableWidth.toFloat(), drawableHeight.toFloat())
                val tempDst = RectF(0f, 0f, viewWidth, viewHeight)
                when (scaleType) {
                    ImageView.ScaleType.FIT_CENTER ->
                        baseMatrix.setRectToRect(tempSrc, tempDst, Matrix.ScaleToFit.CENTER)

                    ImageView.ScaleType.FIT_START ->
                        baseMatrix.setRectToRect(tempSrc, tempDst, Matrix.ScaleToFit.START)

                    ImageView.ScaleType.FIT_END ->
                        baseMatrix.setRectToRect(tempSrc, tempDst, Matrix.ScaleToFit.END)

                    ImageView.ScaleType.FIT_XY ->
                        baseMatrix.setRectToRect(tempSrc, tempDst, Matrix.ScaleToFit.FILL)

                    else -> Unit
                }
            }
        }

        updateMaxScaleForDrawable(drawableWidth, drawableHeight, viewWidth, viewHeight)
        resetMatrix()
    }

    private fun updateMaxScaleForDrawable(
        drawableWidth: Int,
        drawableHeight: Int,
        viewWidth: Float,
        viewHeight: Float,
    ) {
        val defaultMaxScale = zoomConfig.defaultMaxScale
        val extraMaxZoomRatio = zoomConfig.extraMaxZoomRatio
        if (drawableWidth <= 0 || drawableHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) {
            maxScale = defaultMaxScale
            return
        }
        val widthScale = viewWidth / drawableWidth
        val heightScale = viewHeight / drawableHeight
        val baseScale = when (scaleType) {
            ImageView.ScaleType.CENTER_CROP -> max(widthScale, heightScale)
            ImageView.ScaleType.CENTER_INSIDE -> min(1f, min(widthScale, heightScale))
            ImageView.ScaleType.CENTER -> 1f
            else -> min(widthScale, heightScale)
        }
        if (baseScale <= 0f) {
            maxScale = defaultMaxScale
            return
        }
        val scaleForFullSize = 1f / baseScale
        maxScale = max(defaultMaxScale, scaleForFullSize * extraMaxZoomRatio)
    }

    private fun getImageViewWidth(view: ShapeableImageView): Int {
        return view.width - view.paddingLeft - view.paddingRight
    }

    private fun getImageViewHeight(view: ShapeableImageView): Int {
        return view.height - view.paddingTop - view.paddingBottom
    }

    private inner class FlingRunnable(context: Context) : Runnable {
        private val scroller = OverScroller(context)
        private var currentX = 0
        private var currentY = 0

        fun cancelFling() {
            scroller.forceFinished(true)
        }

        fun fling(viewWidth: Int, viewHeight: Int, velocityX: Int, velocityY: Int) {
            val rect = getDisplayRect() ?: return
            val startX = Math.round(-rect.left)
            val startY = Math.round(-rect.top)

            val (minX, maxX) = if (viewWidth < rect.width()) {
                0 to Math.round(rect.width() - viewWidth)
            } else {
                startX to startX
            }
            val (minY, maxY) = if (viewHeight < rect.height()) {
                0 to Math.round(rect.height() - viewHeight)
            } else {
                startY to startY
            }

            currentX = startX
            currentY = startY
            if (startX != maxX || startY != maxY) {
                scroller.fling(startX, startY, velocityX, velocityY, minX, maxX, minY, maxY, 0, 0)
            }
        }

        override fun run() {
            if (scroller.isFinished) return
            val view = getImageView() ?: return
            if (scroller.computeScrollOffset()) {
                val newX = scroller.currX
                val newY = scroller.currY
                suppMatrix.postTranslate((currentX - newX).toFloat(), (currentY - newY).toFloat())
                setImageViewMatrix(getDrawMatrix())
                currentX = newX
                currentY = newY
                view.postOnAnimation(this)
            }
        }
    }

    companion object {
        private val sInterpolator: Interpolator = AccelerateDecelerateInterpolator()
        private val sBounceInterpolator: Interpolator = DecelerateInterpolator(1.8f)
        private const val BOUNCE_ZOOM_DURATION = 250

        private const val EDGE_NONE = -1
        private const val EDGE_LEFT = 0
        private const val EDGE_RIGHT = 1
        private const val EDGE_BOTH = 2

        private fun checkZoomLevels(minZoom: Float, midZoom: Float, maxZoom: Float) {
            require(minZoom < midZoom) { "MinZoom has to be less than MidZoom" }
            require(midZoom < maxZoom) { "MidZoom has to be less than MaxZoom" }
        }

        private fun isSupportedScaleType(scaleType: ImageView.ScaleType?): Boolean {
            if (scaleType == null) return false
            require(scaleType != ImageView.ScaleType.MATRIX) {
                "${scaleType.name} is not supported in PhotoView"
            }
            return true
        }
    }
}
