package io.coderf.arklab.common.base.viewbinding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.base.host.BaseHostFragment

/**
 * Fragment MVVM 基类（ViewBinding 轨）。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseVbFragment<VM : BaseViewModel, VB : ViewBinding> :
    BaseHostFragment<VM>() {

    /** 正文 ViewBinding。inflate 之后、[onDestroyView] 之前可用。 */
    protected var binding: VB? = null

    protected open fun getBindingClass(): Class<VB> {
        return ViewBindingUtil.resolveBindingClass(this)
    }

    protected open fun inflateBinding(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        attachToParent: Boolean
    ): VB {
        return ViewBindingUtil.inflate(getBindingClass(), inflater, parent, attachToParent)
    }

    override fun getLayoutId(): Int = 0

    override fun inflateContent(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val b = inflateBinding(inflater, container, false)
        binding = b
        return b.root
    }

    override fun getContentRoot(): View {
        return checkNotNull(binding) { "binding is null" }.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
