package io.coderf.arklab.common.utils.common

import android.content.Context
import android.widget.Toast
import androidx.core.util.Consumer

/**
 * View / 菜单共用的 leading throttle。
 *
 * 第一次点击立即生效，窗口内后续点击丢弃；带提示文案时对过快点击 Toast。
 *
 * @param intervalMs 最小点击间隔，单位毫秒
 * @param tooFastMessage 过快提示；空则静默忽略
 * @param reportCallbackError 回调异常时是否 Toast「操作发生异常」
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/25 15:00
 */
internal class ClickThrottle(
    private val intervalMs: Long,
    private val tooFastMessage: String?,
    private val reportCallbackError: Boolean,
) {
    /** 上次有效点击时间戳。 */
    private var lastClickTime = 0L

    /**
     * 尝试占用一次有效点击。
     *
     * @param context 用于 Toast 的 Context
     * @return true 表示本次点击有效，调用方应执行业务回调
     */
    fun tryAcquire(context: Context): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastClickTime < intervalMs) {
            if (!tooFastMessage.isNullOrEmpty()) {
                Toast.makeText(context, tooFastMessage, Toast.LENGTH_SHORT).show()
            }
            return false
        }
        lastClickTime = now
        return true
    }

    /**
     * 执行业务回调。带提示文案的重载在回调异常时 Toast「操作发生异常」。
     *
     * @param context 用于 Toast 的 Context
     * @param value 回调参数
     * @param consumer 业务回调
     */
    fun <T> dispatch(context: Context, value: T, consumer: Consumer<T>) {
        try {
            consumer.accept(value)
        } catch (throwable: Throwable) {
            if (reportCallbackError) {
                Toast.makeText(context, CALLBACK_ERROR_MESSAGE, Toast.LENGTH_SHORT).show()
            } else {
                throw throwable
            }
        }
    }

    companion object {
        /** 默认点击间隔，单位毫秒。 */
        const val DEFAULT_CLICK_INTERVAL = 500L

        private const val CALLBACK_ERROR_MESSAGE = "操作发生异常"
    }
}
