package io.coderf.arklab.common.widget.gallery.impl

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.View
import com.google.android.material.imageview.ShapeableImageView
import io.coderf.arklab.common.widget.gallery.attacher.PhotoViewAttacher
import io.coderf.arklab.common.widget.gallery.config.PreviewGalleryZoomConfig
import io.coderf.arklab.common.widget.gallery.inter.IPhotoView

/**
 * 支持双指缩放、拖动和双击切换倍数的图片视图。手势逻辑在 [PhotoViewAttacher]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:54
 */
@SuppressLint("ClickableViewAccessibility")
class PhotoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0,
) : ShapeableImageView(context, attrs, defStyle), IPhotoView {

    /**
     * 父类构造期间可能回调 [setImageDrawable] 等，故可空；挂到窗口后应保持非空。
     */
    private var attacher: PhotoViewAttacher? = null

    private var pendingZoomConfig: PreviewGalleryZoomConfig? = null
    private var pendingMatrixListener: PhotoViewAttacher.OnMatrixChangedListener? = null
    private var pendingPhotoTapListener: PhotoViewAttacher.OnPhotoTapListener? = null
    private var pendingViewTapListener: PhotoViewAttacher.OnViewTapListener? = null
    private var pendingLongClickListener: View.OnLongClickListener? = null
    private var pendingDoubleTapListener: GestureDetector.OnDoubleTapListener? = null
    private var pendingZoomable: Boolean = true

    init {
        super.setScaleType(ScaleType.MATRIX)
        ensureAttacher()
    }

    /** 供 LivePhoto 等需要叠加触摸链的场景直接转发事件 */
    fun getAttacher(): PhotoViewAttacher = ensureAttacher()

    private fun ensureAttacher(): PhotoViewAttacher {
        val existing = attacher
        if (existing != null && existing.getImageView() != null) {
            return existing
        }
        val created = PhotoViewAttacher(this)
        attacher = created
        pendingZoomConfig?.let { created.applyZoomConfig(it) }
        created.setZoomable(pendingZoomable)
        created.setOnMatrixChangeListener(pendingMatrixListener)
        created.setOnPhotoTapListener(pendingPhotoTapListener)
        created.setOnViewTapListener(pendingViewTapListener)
        created.setOnLongClickListener(pendingLongClickListener)
        if (pendingDoubleTapListener != null) {
            created.setOnDoubleTapListener(pendingDoubleTapListener)
        }
        created.update()
        return created
    }

    override fun setRotationTo(rotationDegree: Float) {
        ensureAttacher().setRotationTo(rotationDegree)
    }

    override fun setRotationBy(rotationDegree: Float) {
        ensureAttacher().setRotationBy(rotationDegree)
    }

    override fun canZoom(): Boolean = attacher?.canZoom() == true

    override fun getDisplayRect(): RectF? = attacher?.getDisplayRect()

    override fun getDisplayMatrix(): Matrix = attacher?.getDrawMatrix() ?: Matrix()

    override fun setDisplayMatrix(finalMatrix: Matrix): Boolean =
        attacher?.setDisplayMatrix(finalMatrix) == true

    override fun getMinimumScale(): Float =
        attacher?.getMinimumScale() ?: IPhotoView.DEFAULT_MIN_SCALE

    override fun getMediumScale(): Float =
        attacher?.getMediumScale() ?: IPhotoView.DEFAULT_MID_SCALE

    override fun getMaximumScale(): Float =
        attacher?.getMaximumScale() ?: IPhotoView.DEFAULT_MAX_SCALE

    override fun getScale(): Float = attacher?.getScale() ?: 1f

    override fun getScaleType(): ScaleType =
        attacher?.getScaleType() ?: ScaleType.FIT_CENTER

    override fun setAllowParentInterceptOnEdge(allow: Boolean) {
        attacher?.setAllowParentInterceptOnEdge(allow)
    }

    override fun setMinimumScale(minimumScale: Float) {
        attacher?.setMinimumScale(minimumScale)
    }

    override fun setMediumScale(mediumScale: Float) {
        attacher?.setMediumScale(mediumScale)
    }

    override fun setMaximumScale(maximumScale: Float) {
        attacher?.setMaximumScale(maximumScale)
    }

    fun applyZoomConfig(zoomConfig: PreviewGalleryZoomConfig?) {
        pendingZoomConfig = zoomConfig
        attacher?.applyZoomConfig(zoomConfig)
    }

    override fun setImageDrawable(drawable: Drawable?) {
        super.setImageDrawable(drawable)
        attacher?.update()
    }

    override fun setImageResource(resId: Int) {
        super.setImageResource(resId)
        attacher?.update()
    }

    override fun setImageURI(uri: Uri?) {
        super.setImageURI(uri)
        attacher?.update()
    }

    override fun setOnMatrixChangeListener(listener: PhotoViewAttacher.OnMatrixChangedListener?) {
        pendingMatrixListener = listener
        attacher?.setOnMatrixChangeListener(listener)
    }

    override fun setOnLongClickListener(listener: View.OnLongClickListener?) {
        pendingLongClickListener = listener
        attacher?.setOnLongClickListener(listener)
    }

    override fun setOnPhotoTapListener(listener: PhotoViewAttacher.OnPhotoTapListener?) {
        pendingPhotoTapListener = listener
        attacher?.setOnPhotoTapListener(listener)
    }

    override fun setOnViewTapListener(listener: PhotoViewAttacher.OnViewTapListener?) {
        pendingViewTapListener = listener
        attacher?.setOnViewTapListener(listener)
    }

    override fun setScale(scale: Float) {
        attacher?.setScale(scale)
    }

    override fun setScale(scale: Float, animate: Boolean) {
        attacher?.setScale(scale, animate)
    }

    override fun setScale(scale: Float, focalX: Float, focalY: Float, animate: Boolean) {
        attacher?.setScale(scale, focalX, focalY, animate)
    }

    override fun setScaleType(scaleType: ScaleType) {
        attacher?.setScaleType(scaleType)
    }

    override fun setZoomable(zoomable: Boolean) {
        pendingZoomable = zoomable
        attacher?.setZoomable(zoomable)
    }

    override fun setZoomTransitionDuration(milliseconds: Int) {
        attacher?.setZoomTransitionDuration(milliseconds)
    }

    override fun setOnDoubleTapListener(newOnDoubleTapListener: GestureDetector.OnDoubleTapListener?) {
        pendingDoubleTapListener = newOnDoubleTapListener
        attacher?.setOnDoubleTapListener(newOnDoubleTapListener)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ensureAttacher()
    }

    override fun onDetachedFromWindow() {
        attacher?.cleanup()
        attacher = null
        super.onDetachedFromWindow()
    }
}
