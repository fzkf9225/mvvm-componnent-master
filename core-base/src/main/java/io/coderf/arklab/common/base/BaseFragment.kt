package io.coderf.arklab.common.base

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import io.coderf.arklab.common.base.host.BaseHostFragment

/**
 * Fragment MVVM 基类（DataBinding 轨），生命周期约定与 [BaseActivity] 对齐。
 *
 * 宿主能力在 [BaseHostFragment]；本类仅负责正文 [ViewDataBinding] 安装。
 * ViewBinding 页请用 [io.coderf.arklab.common.base.viewbinding.BaseVbFragment]。
 *
 * @author fz
 * @since 1.0
 */
abstract class BaseFragment<VM : BaseViewModel, VDB : ViewDataBinding> :
    BaseHostFragment<VM>() {

    /** 正文布局 DataBinding。inflate 之后、[onDestroyView] 之前可用。 */
    protected var binding: VDB? = null

    override fun inflateContent(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val b = DataBindingUtil.inflate<VDB>(inflater, getLayoutId(), container, false)
        b.lifecycleOwner = viewLifecycleOwner
        binding = b
        return b.root
    }

    override fun getContentRoot(): View {
        return checkNotNull(binding) { "binding is null" }.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding?.unbind()
        binding = null
    }
}
