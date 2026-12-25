package io.coderf.arklab.common.base.viewbinding

import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.core.ui.delegate.FirstCreateOnlyInitData

/**
 * ViewBinding 轨：仅首次 initData。对齐 [io.coderf.arklab.common.base.BaseStatefulFragment]。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseVbStatefulFragment<VM : BaseViewModel<*>, VB : ViewBinding> :
    BaseVbFragment<VM, VB>() {

    init {
        initDataPolicy = FirstCreateOnlyInitData
    }
}
