package io.coderf.arklab.core.autosize.unit

import android.util.DisplayMetrics

/**
 * 副单位：规避修改 [DisplayMetrics.density] 对系统/三方 dp 控件的影响。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/28 10:27
 */
enum class Subunits {
    /** 不使用副单位 */
    NONE,

    /** @see android.util.TypedValue.COMPLEX_UNIT_PT */
    PT,

    /** @see android.util.TypedValue.COMPLEX_UNIT_IN */
    IN,

    /** @see android.util.TypedValue.COMPLEX_UNIT_MM */
    MM,
}
