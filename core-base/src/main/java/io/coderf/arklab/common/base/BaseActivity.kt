package io.coderf.arklab.common.base

import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import io.coderf.arklab.common.base.host.BaseHostActivity

/**
 * Activity MVVM 基类（DataBinding 轨）：统一 MaterialToolbar、DataBinding、ViewModel、登录/权限与 Loading。
 *
 * 宿主能力在 [BaseHostActivity]；本类仅负责正文 [ViewDataBinding] 安装。
 * ViewBinding 页请用 [io.coderf.arklab.common.base.viewbinding.BaseVbActivity]。
 *
 * toolbarBind 类型为 ActivityToolbarShell（仍含 mainBar / mainContainer / getToolbarConfig）。
 *
 * @param VM ViewModel 类型
 * @param VDB 页面 DataBinding 类型
 * @author fz
 * @since 1.0
 */
abstract class BaseActivity<VM : BaseViewModel, VDB : ViewDataBinding> :
    BaseHostActivity<VM>() {

    /** 正文 DataBinding。inflate 之后可用。 */
    protected lateinit var binding: VDB

    override fun attachContentTo(container: ViewGroup) {
        val b = DataBindingUtil.inflate<VDB>(layoutInflater, getLayoutId(), container, true)
        b.lifecycleOwner = this
        binding = b
    }

    override fun attachContentAsRoot() {
        val b = DataBindingUtil.setContentView<VDB>(this, getLayoutId())
        b.lifecycleOwner = this
        binding = b
    }

    override fun getContentRoot(): View {
        return binding.root
    }
}
