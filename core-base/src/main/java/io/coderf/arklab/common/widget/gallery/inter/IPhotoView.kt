package io.coderf.arklab.common.widget.gallery.inter

import android.graphics.Matrix
import android.graphics.RectF
import android.view.GestureDetector
import android.view.View
import android.widget.ImageView
import io.coderf.arklab.common.widget.gallery.attacher.PhotoViewAttacher
import io.coderf.arklab.common.widget.gallery.config.PreviewGalleryZoomConfig

/**
 * 可缩放图片视图的对外能力约定。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:54
 */
interface IPhotoView {

    fun canZoom(): Boolean

    fun getDisplayRect(): RectF?

    fun setDisplayMatrix(finalMatrix: Matrix): Boolean

    fun getDisplayMatrix(): Matrix

    fun getMinimumScale(): Float

    fun getMediumScale(): Float

    fun getMaximumScale(): Float

    fun getScale(): Float

    fun getScaleType(): ImageView.ScaleType

    fun setAllowParentInterceptOnEdge(allow: Boolean)

    fun setMinimumScale(minimumScale: Float)

    fun setMediumScale(mediumScale: Float)

    fun setMaximumScale(maximumScale: Float)

    fun setOnLongClickListener(listener: View.OnLongClickListener?)

    fun setOnMatrixChangeListener(listener: PhotoViewAttacher.OnMatrixChangedListener?)

    fun setOnPhotoTapListener(listener: PhotoViewAttacher.OnPhotoTapListener?)

    fun setOnViewTapListener(listener: PhotoViewAttacher.OnViewTapListener?)

    fun setRotationTo(rotationDegree: Float)

    fun setRotationBy(rotationDegree: Float)

    fun setScale(scale: Float)

    fun setScale(scale: Float, animate: Boolean)

    fun setScale(scale: Float, focalX: Float, focalY: Float, animate: Boolean)

    fun setScaleType(scaleType: ImageView.ScaleType)

    fun setZoomable(zoomable: Boolean)

    fun setZoomTransitionDuration(milliseconds: Int)

    fun setOnDoubleTapListener(newOnDoubleTapListener: GestureDetector.OnDoubleTapListener?)

    companion object {
        /** 默认最大缩放倍数，与 [PreviewGalleryZoomConfig.DEFAULT_MAX_SCALE] 一致 */
        const val DEFAULT_MAX_SCALE: Float = PreviewGalleryZoomConfig.DEFAULT_MAX_SCALE

        /** 双击切换使用的默认中等缩放倍数 */
        const val DEFAULT_MID_SCALE: Float = 1.75f

        /** 默认最小缩放倍数（适配屏幕后的原始大小） */
        const val DEFAULT_MIN_SCALE: Float = 1.0f

        /** 默认缩放动画时长，毫秒 */
        const val DEFAULT_ZOOM_DURATION: Int = 200
    }
}
