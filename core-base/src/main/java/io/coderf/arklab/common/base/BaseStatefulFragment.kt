package io.coderf.arklab.common.base

import androidx.databinding.ViewDataBinding
import io.coderf.arklab.core.ui.delegate.FirstCreateOnlyInitData

/**
 * DataBinding 轨：仅首次 [initData]。
 *
 * @author fz
 * @since 1.0
 */
abstract class BaseStatefulFragment<VM : BaseViewModel<*>, VDB : ViewDataBinding> :
    BaseFragment<VM, VDB>() {

    init {
        initDataPolicy = FirstCreateOnlyInitData
    }
}
