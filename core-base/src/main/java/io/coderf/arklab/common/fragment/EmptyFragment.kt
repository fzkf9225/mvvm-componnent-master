package io.coderf.arklab.common.fragment

import android.os.Bundle
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.BaseFragment
import io.coderf.arklab.common.databinding.EmptyFragmentBinding
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import io.coderf.arklab.common.widget.empty.EmptyLayout

/**
 * 空页面。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
@AndroidEntryPoint
class EmptyFragment : BaseFragment<EmptyViewModel, EmptyFragmentBinding>() {

    override fun getLayoutId(): Int {
        return R.layout.empty_fragment
    }

    override fun initView(savedInstanceState: Bundle?) {
        binding?.mEmptyLayout?.setState(EmptyLayout.State.NETWORK_LOADING)
    }

    override fun initData(bundle: Bundle?) {
    }

    /** 当前空态布局；View 销毁后为 null。 */
    val emptyLayout: EmptyLayout?
        get() = binding?.mEmptyLayout
}
