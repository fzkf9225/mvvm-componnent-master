package io.coderf.arklab.common.widget.gallery.gestures

/**
 * 图片预览的拖动、惯性滑动和缩放手势回调。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:54
 */
interface OnGestureListener {
    /** 单指拖动；dx/dy 相对上一触点，向右/下为正 */
    fun onDrag(dx: Float, dy: Float)

    /** 松手后的惯性滑动；速度单位像素/秒 */
    fun onFling(startX: Float, startY: Float, velocityX: Float, velocityY: Float)

    /** 双指缩放；scaleFactor 相对当前倍数，focus 为缩放中心 */
    fun onScale(scaleFactor: Float, focusX: Float, focusY: Float)
}
