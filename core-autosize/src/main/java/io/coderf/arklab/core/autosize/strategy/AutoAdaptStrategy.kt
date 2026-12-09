package io.coderf.arklab.core.autosize.strategy

import android.app.Activity
import android.app.Application
import android.util.DisplayMetrics
import io.coderf.arklab.core.autosize.AutoSizeConfig

/**
 * 屏幕适配逻辑策略。可通过 [AutoSizeConfig.init] /
 * [AutoSizeConfig.setAutoAdaptStrategy] 切换。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/9 15:13
 */
fun interface AutoAdaptStrategy {
    /**
     * @param target 适配目标（[Activity] 或 Fragment）
     * @param activity 用于修改 [DisplayMetrics.density] 的当前 [Activity]
     */
    fun applyAdapt(target: Any?, activity: Activity?)
}
