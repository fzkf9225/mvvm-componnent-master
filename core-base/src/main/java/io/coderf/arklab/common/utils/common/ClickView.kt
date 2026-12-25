package io.coderf.arklab.common.utils.common

import android.view.View
import androidx.core.util.Consumer

/**
 * View 防快速点击。
 *
 * 对应旧版 `RxView`：leading throttle、默认可选间隔、过快 Toast、返回可取消句柄。
 * 回调使用 [Consumer]，Java 侧继续 lambda / `accept` 写法即可。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/25 15:00
 */
object ClickView {

    /** 默认点击间隔，单位毫秒。 */
    const val DEFAULT_CLICK_INTERVAL: Long = ClickThrottle.DEFAULT_CLICK_INTERVAL

    /**
     * 默认 500ms 防连点。
     *
     * @param view 目标控件
     * @param onClickListener 有效点击回调
     * @return 可取消句柄
     */
    @JvmStatic
    fun setOnClickListener(
        view: View,
        onClickListener: Consumer<View>,
    ): ClickDisposable = setOnClickListener(view, DEFAULT_CLICK_INTERVAL, onClickListener)

    /**
     * 指定间隔的防连点；过快点击静默忽略。
     *
     * @param view 目标控件
     * @param interval 最小间隔，单位毫秒
     * @param onClickListener 有效点击回调
     * @return 可取消句柄
     */
    @JvmStatic
    fun setOnClickListener(
        view: View,
        interval: Long,
        onClickListener: Consumer<View>,
    ): ClickDisposable = bind(view, interval, tooFastMessage = null, onClickListener)

    /**
     * 指定间隔的防连点；过快时 Toast [message]，回调异常时 Toast「操作发生异常」。
     *
     * @param view 目标控件
     * @param interval 最小间隔，单位毫秒
     * @param message 过快提示
     * @param onClickListener 有效点击回调
     * @return 可取消句柄
     */
    @JvmStatic
    fun setOnClickListener(
        view: View,
        interval: Long,
        message: String,
        onClickListener: Consumer<View>,
    ): ClickDisposable = bind(view, interval, tooFastMessage = message, onClickListener)

    private fun bind(
        view: View,
        interval: Long,
        tooFastMessage: String?,
        onClickListener: Consumer<View>,
    ): ClickDisposable {
        val throttle = ClickThrottle(
            intervalMs = interval,
            tooFastMessage = tooFastMessage,
            reportCallbackError = tooFastMessage != null,
        )
        lateinit var disposable: ClickDisposable
        disposable = ClickDisposable {
            view.setOnClickListener(null)
        }
        view.setOnClickListener { clicked ->
            if (!disposable.isActive()) {
                return@setOnClickListener
            }
            if (!throttle.tryAcquire(clicked.context)) {
                return@setOnClickListener
            }
            throttle.dispatch(clicked.context, clicked, onClickListener)
        }
        return disposable
    }
}
