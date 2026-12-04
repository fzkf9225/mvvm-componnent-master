package io.coderf.arklab.common.widget.gallery.gestures

import android.content.Context
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.VelocityTracker
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 合并单指拖动、惯性滑动与双指缩放的手势检测。
 *
 * 基于系统 [ScaleGestureDetector] / [VelocityTracker]，不再按 Cupcake/Eclair 版本分层。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:54
 */
class ZoomGestureDetector(context: Context) {

    private var listener: OnGestureListener? = null

    private val touchSlop: Float
    private val minimumVelocity: Float

    private val scaleDetector: ScaleGestureDetector

    private var velocityTracker: VelocityTracker? = null
    private var isDragging = false
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    private var activePointerId = INVALID_POINTER_ID
    private var activePointerIndex = 0

    init {
        val configuration = ViewConfiguration.get(context)
        minimumVelocity = configuration.scaledMinimumFlingVelocity.toFloat()
        touchSlop = configuration.scaledTouchSlop.toFloat()
        scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.OnScaleGestureListener {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val scaleFactor = detector.scaleFactor
                    if (scaleFactor.isNaN() || scaleFactor.isInfinite()) {
                        return false
                    }
                    listener?.onScale(scaleFactor, detector.focusX, detector.focusY)
                    return true
                }

                override fun onScaleBegin(detector: ScaleGestureDetector): Boolean = true

                override fun onScaleEnd(detector: ScaleGestureDetector) = Unit
            },
        )
    }

    fun setOnGestureListener(listener: OnGestureListener?) {
        this.listener = listener
    }

    /** 双指缩放是否仍在进行 */
    fun isScaling(): Boolean = scaleDetector.isInProgress

    fun onTouchEvent(ev: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(ev)

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> activePointerId = ev.getPointerId(0)
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> activePointerId = INVALID_POINTER_ID
            MotionEvent.ACTION_POINTER_UP -> {
                val pointerIndex = ev.actionIndex
                val pointerId = ev.getPointerId(pointerIndex)
                if (pointerId == activePointerId) {
                    val newPointerIndex = if (pointerIndex == 0) 1 else 0
                    activePointerId = ev.getPointerId(newPointerIndex)
                    lastTouchX = ev.getX(newPointerIndex)
                    lastTouchY = ev.getY(newPointerIndex)
                }
            }
        }

        activePointerIndex = ev.findPointerIndex(
            if (activePointerId != INVALID_POINTER_ID) activePointerId else 0,
        )

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain().also { it.addMovement(ev) }
                lastTouchX = activeX(ev)
                lastTouchY = activeY(ev)
                isDragging = false
            }

            MotionEvent.ACTION_MOVE -> {
                val x = activeX(ev)
                val y = activeY(ev)
                val dx = x - lastTouchX
                val dy = y - lastTouchY
                if (!isDragging) {
                    isDragging = sqrt((dx * dx + dy * dy).toDouble()) >= touchSlop
                }
                if (isDragging) {
                    listener?.onDrag(dx, dy)
                    lastTouchX = x
                    lastTouchY = y
                    velocityTracker?.addMovement(ev)
                }
            }

            MotionEvent.ACTION_CANCEL -> {
                velocityTracker?.recycle()
                velocityTracker = null
            }

            MotionEvent.ACTION_UP -> {
                if (isDragging) {
                    velocityTracker?.let { tracker ->
                        lastTouchX = activeX(ev)
                        lastTouchY = activeY(ev)
                        tracker.addMovement(ev)
                        tracker.computeCurrentVelocity(1000)
                        val vX = tracker.xVelocity
                        val vY = tracker.yVelocity
                        if (max(abs(vX), abs(vY)) >= minimumVelocity) {
                            listener?.onFling(lastTouchX, lastTouchY, -vX, -vY)
                        }
                    }
                }
                velocityTracker?.recycle()
                velocityTracker = null
            }
        }
        return true
    }

    private fun activeX(ev: MotionEvent): Float {
        return try {
            ev.getX(activePointerIndex)
        } catch (_: Exception) {
            ev.x
        }
    }

    private fun activeY(ev: MotionEvent): Float {
        return try {
            ev.getY(activePointerIndex)
        } catch (_: Exception) {
            ev.y
        }
    }

    companion object {
        private const val INVALID_POINTER_ID = -1
    }
}
