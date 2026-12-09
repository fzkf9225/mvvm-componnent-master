package io.coderf.arklab.core.autosize.util

import android.util.Log

/**
 * AutoSize 调试日志。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/8 18:48
 */
object AutoSizeLog {
    private const val TAG = "AndroidAutoSize"
    private var debug: Boolean = false

    @JvmStatic
    fun isDebug(): Boolean = debug

    @JvmStatic
    fun setDebug(debug: Boolean) {
        AutoSizeLog.debug = debug
    }

    @JvmStatic
    fun d(message: String?) {
        if (debug) {
            Log.d(TAG, message.orEmpty())
        }
    }

    @JvmStatic
    fun w(message: String?) {
        if (debug) {
            Log.w(TAG, message.orEmpty())
        }
    }

    @JvmStatic
    fun e(message: String?) {
        if (debug) {
            Log.e(TAG, message.orEmpty())
        }
    }
}
