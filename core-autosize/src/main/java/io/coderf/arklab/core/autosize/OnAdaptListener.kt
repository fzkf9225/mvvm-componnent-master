package io.coderf.arklab.core.autosize

import android.app.Activity

/**
 * 屏幕适配监听器。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/10/30 16:29
 */
interface OnAdaptListener {
    /**
     * 适配前调用。
     *
     * @param target 适配目标（[Activity] 或 Fragment）
     * @param activity 当前 [Activity]
     */
    fun onAdaptBefore(target: Any, activity: Activity)

    /**
     * 适配后调用。
     *
     * @param target 适配目标（[Activity] 或 Fragment）
     * @param activity 当前 [Activity]
     */
    fun onAdaptAfter(target: Any, activity: Activity)
}
