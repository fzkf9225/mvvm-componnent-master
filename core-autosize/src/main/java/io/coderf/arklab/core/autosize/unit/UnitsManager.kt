package io.coderf.arklab.core.autosize.unit

import android.util.DisplayMetrics

/**
 * 管理 AndroidAutoSize 支持的单位（dp、sp、pt、in、mm）。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/28 10:21
 */
class UnitsManager {
    private var mDesignWidth: Float = 0f
    private var mDesignHeight: Float = 0f
    private var isSupportDP: Boolean = true
    private var isSupportSP: Boolean = true
    private var mSupportSubunits: Subunits = Subunits.NONE
    private var isSupportScreenSizeDP: Boolean = false

    fun setDesignSize(designWidth: Float, designHeight: Float): UnitsManager {
        setDesignWidth(designWidth)
        setDesignHeight(designHeight)
        return this
    }

    fun getDesignWidth(): Float = mDesignWidth

    fun setDesignWidth(designWidth: Float): UnitsManager {
        require(designWidth > 0) { "designWidth must be > 0" }
        mDesignWidth = designWidth
        return this
    }

    fun getDesignHeight(): Float = mDesignHeight

    fun setDesignHeight(designHeight: Float): UnitsManager {
        require(designHeight > 0) { "designHeight must be > 0" }
        mDesignHeight = designHeight
        return this
    }

    fun isSupportDP(): Boolean = isSupportDP

    fun setSupportDP(supportDP: Boolean): UnitsManager {
        isSupportDP = supportDP
        return this
    }

    fun isSupportSP(): Boolean = isSupportSP

    fun setSupportSP(supportSP: Boolean): UnitsManager {
        isSupportSP = supportSP
        return this
    }

    fun getSupportSubunits(): Subunits = mSupportSubunits

    fun isSupportScreenSizeDP(): Boolean = isSupportScreenSizeDP

    fun setSupportScreenSizeDP(supportScreenSizeDP: Boolean): UnitsManager {
        isSupportScreenSizeDP = supportScreenSizeDP
        return this
    }

    /**
     * 副单位：pt / in / mm 三选一；[Subunits.NONE] 表示不支持副单位。
     * 用于规避修改 [DisplayMetrics.density] 对系统/三方 dp 控件的影响。
     */
    fun setSupportSubunits(supportSubunits: Subunits?): UnitsManager {
        mSupportSubunits = requireNotNull(supportSubunits) {
            "The supportSubunits can not be null, use Subunits.NONE instead"
        }
        return this
    }
}
