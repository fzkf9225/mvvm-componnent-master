package io.coderf.arklab.common.base.viewbinding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.host.BaseHostSmartPagingFragment
import io.coderf.arklab.common.viewmodel.BasePagingViewModel

/**
 * SmartPaging ViewBinding 轨。子类钉死 `VB` 泛型即可。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseVbSmartPagingFragment<
        VM : BasePagingViewModel,
        VB : ViewBinding,
        T : Any
        > : BaseHostSmartPagingFragment<VM, T>() {

    /** 自定义壳 ViewBinding。inflate 之后、[onDestroyView] 之前可用。 */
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

    override fun inflateContent(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val b = inflateBinding(inflater, container, false)
        binding = b
        setContentRoot(b.root)
        return b.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
