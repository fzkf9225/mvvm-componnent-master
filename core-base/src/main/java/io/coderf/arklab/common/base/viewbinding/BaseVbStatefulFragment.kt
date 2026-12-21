package io.coderf.arklab.common.base.viewbinding;

import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.core.ui.delegate.FirstCreateOnlyInitData;

/**
 * ViewBinding 轨：仅首次 {@code initData}。对齐 {@link io.coderf.arklab.common.base.BaseStatefulFragment}。
 *
 * @author fz
 * @since 1.8
 */
public abstract class BaseVbStatefulFragment<VM extends BaseViewModel, VB extends ViewBinding>
        extends BaseVbFragment<VM, VB> {

    {
        initDataPolicy = FirstCreateOnlyInitData.INSTANCE;
    }
}
