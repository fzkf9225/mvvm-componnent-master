package io.coderf.arklab.common.utils.common

import androidx.core.util.Consumer
import com.google.android.material.appbar.MaterialToolbar

/**
 * Toolbar 菜单防快速点击。
 *
 * 对应旧版 `RxMenuView`：leading throttle、默认可选间隔、过快 Toast、返回可取消句柄。
 * 菜单回调仍把 [MaterialToolbar] 交给业务，与旧 API 一致。
 * 回调使用 [Consumer]，Java 侧继续 lambda / `accept` 写法即可。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/25 15:00
 */
object MenuClickView {

    /** 默认点击间隔，单位毫秒。 */
    const val DEFAULT_CLICK_INTERVAL: Long = ClickThrottle.DEFAULT_CLICK_INTERVAL

    /**
     * 默认 500ms 防连点。
     *
     * @param toolbar 目标 Toolbar
     * @param onMenuItemClickListener 有效点击回调
     * @return 可取消句柄
     */
    @JvmStatic
    fun setOnMenuItemClickListener(
        toolbar: MaterialToolbar,
        onMenuItemClickListener: Consumer<MaterialToolbar>,
    ): ClickDisposable = setOnMenuItemClickListener(
        toolbar,
        DEFAULT_CLICK_INTERVAL,
        onMenuItemClickListener,
    )

    /**
     * 指定间隔的防连点；过快点击静默忽略。
     *
     * @param toolbar 目标 Toolbar
     * @param interval 最小间隔，单位毫秒
     * @param onMenuItemClickListener 有效点击回调
     * @return 可取消句柄
     */
    @JvmStatic
    fun setOnMenuItemClickListener(
        toolbar: MaterialToolbar,
        interval: Long,
        onMenuItemClickListener: Consumer<MaterialToolbar>,
    ): ClickDisposable = bind(toolbar, interval, tooFastMessage = null, onMenuItemClickListener)

    /**
     * 指定间隔的防连点；过快时 Toast [message]，回调异常时 Toast「操作发生异常」。
     *
     * @param toolbar 目标 Toolbar
     * @param interval 最小间隔，单位毫秒
     * @param message 过快提示
     * @param onMenuItemClickListener 有效点击回调
     * @return 可取消句柄
     */
    @JvmStatic
    fun setOnMenuItemClickListener(
        toolbar: MaterialToolbar,
        interval: Long,
        message: String,
        onMenuItemClickListener: Consumer<MaterialToolbar>,
    ): ClickDisposable = bind(toolbar, interval, tooFastMessage = message, onMenuItemClickListener)

    private fun bind(
        toolbar: MaterialToolbar,
        interval: Long,
        tooFastMessage: String?,
        onMenuItemClickListener: Consumer<MaterialToolbar>,
    ): ClickDisposable {
        val throttle = ClickThrottle(
            intervalMs = interval,
            tooFastMessage = tooFastMessage,
            reportCallbackError = tooFastMessage != null,
        )
        lateinit var disposable: ClickDisposable
        disposable = ClickDisposable {
            toolbar.setOnMenuItemClickListener(null)
        }
        toolbar.setOnMenuItemClickListener {
            if (!disposable.isActive()) {
                return@setOnMenuItemClickListener false
            }
            if (!throttle.tryAcquire(toolbar.context)) {
                return@setOnMenuItemClickListener false
            }
            throttle.dispatch(toolbar.context, toolbar, onMenuItemClickListener)
            false
        }
        return disposable
    }
}
