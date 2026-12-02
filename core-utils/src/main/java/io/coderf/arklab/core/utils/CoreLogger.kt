package io.coderf.arklab.core.utils

/**
 * core 模块轻量日志门面，避免 core-* 反向依赖 common 的 LogUtil。
 * 业务侧仍可继续使用 common 的 LogUtil。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
object CoreLogger {
    @JvmStatic
    var enabled: Boolean = true

    @JvmStatic
    fun d(tag: String?, message: String?) {
        if (enabled) {
            android.util.Log.d(tag.orEmpty(), message.orEmpty())
        }
    }

    @JvmStatic
    fun e(tag: String?, message: String?, throwable: Throwable? = null) {
        if (enabled) {
            val safeTag = tag.orEmpty()
            val safeMsg = message.orEmpty()
            if (throwable != null) {
                android.util.Log.e(safeTag, safeMsg, throwable)
            } else {
                android.util.Log.e(safeTag, safeMsg)
            }
        }
    }

    @JvmStatic
    fun w(tag: String?, message: String?) {
        if (enabled) {
            android.util.Log.w(tag.orEmpty(), message.orEmpty())
        }
    }
}
