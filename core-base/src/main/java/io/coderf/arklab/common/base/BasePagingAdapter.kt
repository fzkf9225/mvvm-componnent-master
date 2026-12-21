package io.coderf.arklab.common.base

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.recyclerview.widget.DiffUtil
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.host.BaseHostPagingAdapter

/**
 * DataBinding Paging 基类。item 布局需保留 `<layout>`。
 * ViewBinding item 请用 [io.coderf.arklab.common.base.viewbinding.BaseVbPagingAdapter]。
 *
 * @author fz
 * @since 1.0
 */
abstract class BasePagingAdapter<T : Any, VDB : ViewBinding>(
    diffCallback: DiffUtil.ItemCallback<T>
) : BaseHostPagingAdapter<T, VDB>(diffCallback) {

    @Suppress("UNCHECKED_CAST")
    override fun inflateItemBinding(parent: ViewGroup, viewType: Int): VDB {
        return DataBindingUtil.inflate(
            LayoutInflater.from(parent.context),
            getLayoutId(),
            parent,
            false
        ) as VDB
    }

    protected abstract fun getLayoutId(): Int
}
