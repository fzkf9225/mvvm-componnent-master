package io.coderf.arklab.common.utils.common

/**
 * 点击订阅句柄，对应旧版 Rx `Disposable`。
 *
 * [dispose] 之后点击不再进入业务回调。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/25 15:00
 */
class ClickDisposable internal constructor(
    private val onDispose: () -> Unit,
) {
    @Volatile
    private var disposed: Boolean = false

    /** 取消订阅；重复调用安全。 */
    fun dispose() {
        if (disposed) {
            return
        }
        disposed = true
        onDispose()
    }

    /** 是否已取消。 */
    fun isDisposed(): Boolean = disposed

    internal fun isActive(): Boolean = !disposed
}
