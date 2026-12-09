package io.coderf.arklab.core.autosize

import android.app.Activity

/**
 * 若某页面不想使用初始化时的默认适配参数，请让该页面 [Activity] 实现此接口以自定义适配参数。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/9 10:25
 */
interface CustomAdapt {
    /**
     * 是否按宽度等比例适配（高宽比不同时只能选宽或高之一作为基准）。
     *
     * @return `true` 按宽度；`false` 按高度
     */
    fun isBaseOnWidth(): Boolean

    /**
     * 设计图设计尺寸（dp）。须配合 [isBaseOnWidth]：
     * - 返回 `true` 时应为设计图总宽度
     * - 返回 `false` 时应为设计图总高度
     * - 返回 `0` 表示继续使用 AndroidManifest 中的设计图尺寸
     */
    fun getSizeInDp(): Float
}
