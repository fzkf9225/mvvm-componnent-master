package io.coderf.arklab.common.base.viewbinding

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.host.BaseHostPagingAdapter

/**
 * Paging Adapter（ViewBinding 轨）。子类钉死 `VB` 泛型即可。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseVbPagingAdapter<T : Any, VB : ViewBinding>(
    diffCallback: DiffUtil.ItemCallback<T>
) : BaseHostPagingAdapter<T, VB>(diffCallback) {

    protected open fun getBindingClass(): Class<VB> {
        return ViewBindingUtil.resolveBindingClass(this)
    }

    protected open fun inflateBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        attachToParent: Boolean
    ): VB {
        return ViewBindingUtil.inflate(getBindingClass(), inflater, parent, attachToParent)
    }

    override fun inflateItemBinding(parent: ViewGroup, viewType: Int): VB {
        return inflateBinding(LayoutInflater.from(parent.context), parent, false)
    }
}
