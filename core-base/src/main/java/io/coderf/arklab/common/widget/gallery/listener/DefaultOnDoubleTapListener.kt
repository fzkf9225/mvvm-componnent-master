package io.coderf.arklab.common.widget.gallery.listener

import android.view.GestureDetector
import android.view.MotionEvent
import io.coderf.arklab.common.widget.gallery.attacher.PhotoViewAttacher

/**
 * 默认双击/单击行为：单击回调照片或视图点击，双击在最小与中等倍数间切换。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:54
 */
class DefaultOnDoubleTapListener(
    private var photoViewAttacher: PhotoViewAttacher?,
) : GestureDetector.OnDoubleTapListener {

    fun setPhotoViewAttacher(attacher: PhotoViewAttacher?) {
        photoViewAttacher = attacher
    }

    override fun onSingleTapConfirmed(event: MotionEvent): Boolean {
        val attacher = photoViewAttacher ?: return false
        val imageView = attacher.getImageView()

        attacher.getOnPhotoTapListener()?.let { listener ->
            val displayRect = attacher.getDisplayRect()
            if (displayRect != null) {
                val x = event.x
                val y = event.y
                if (displayRect.contains(x, y)) {
                    val xResult = (x - displayRect.left) / displayRect.width()
                    val yResult = (y - displayRect.top) / displayRect.height()
                    listener.onPhotoTap(imageView, xResult, yResult)
                    return true
                }
            }
        }

        attacher.getOnViewTapListener()?.onViewTap(imageView, event.x, event.y)
        return false
    }

    override fun onDoubleTap(event: MotionEvent): Boolean {
        val attacher = photoViewAttacher ?: return false
        val scale = attacher.getScale()
        val x = event.x
        val y = event.y
        if (scale < attacher.getMediumScale()) {
            attacher.setScale(attacher.getMediumScale(), x, y, true)
        } else {
            attacher.setScale(attacher.getMinimumScale(), x, y, true)
        }
        return true
    }

    override fun onDoubleTapEvent(event: MotionEvent): Boolean = false
}
