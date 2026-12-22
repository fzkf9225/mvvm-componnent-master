package io.coderf.arklab.common.base

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.host.BaseHostPagingAdapter
import io.coderf.arklab.common.base.host.BaseHostRecyclerViewAdapter

/**
 * RecyclerView 通用 ViewHolder。
 *
 * 泛型上界为 [ViewBinding]（DataBinding 亦适用）。点击坐标规则：
 * - [BaseHostRecyclerViewAdapter]：有头时回调数据下标 = absoluteAdapterPosition - 1
 * - [BaseHostPagingAdapter]：用 bindingAdapterPosition + item
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @updated 2026/11/30 Host Adapter 统一
 */
open class BaseViewHolder<VB : ViewBinding>(itemView: View) : RecyclerView.ViewHolder(itemView) {

    private var bindingOrNull: VB? = null

    /** item Binding；Header 若仅用原始 View 构造则不可访问。 */
    var binding: VB
        get() = checkNotNull(bindingOrNull) {
            "ViewBinding unavailable: Header ViewHolder created with raw View has no binding"
        }
        private set(value) {
            bindingOrNull = value
        }

    constructor(binding: VB) : this(binding.root) {
        this.binding = binding
    }

    constructor(
        headerView: View,
        isClickable: Boolean,
        adapter: BaseHostRecyclerViewAdapter<*, *>,
    ) : this(headerView) {
        if (isClickable) {
            bindHeaderClicks(adapter)
        }
    }

    constructor(
        binding: VB,
        isClickable: Boolean,
        adapter: BaseHostRecyclerViewAdapter<*, *>,
    ) : this(binding.root, isClickable, adapter) {
        this.binding = binding
    }

    constructor(
        binding: VB,
        adapter: BaseHostRecyclerViewAdapter<*, VB>,
    ) : this(binding.root) {
        this.binding = binding
        bindRecyclerItemClicks(adapter)
    }

    constructor(
        binding: VB,
        adapter: BaseHostPagingAdapter<*, VB>,
    ) : this(binding.root) {
        this.binding = binding
        bindPagingItemClicks(adapter)
    }

    private fun bindHeaderClicks(adapter: BaseHostRecyclerViewAdapter<*, *>) {
        itemView.setOnClickListener { v ->
            adapter.onHeaderViewClickListener?.onHeaderViewClick(v)
        }
        itemView.setOnLongClickListener { v ->
            val listener = adapter.onHeaderViewClickListener ?: return@setOnLongClickListener false
            listener.onHeaderViewLongClick(v)
            true
        }
    }

    private fun bindRecyclerItemClicks(adapter: BaseHostRecyclerViewAdapter<*, VB>) {
        itemView.setOnClickListener { v ->
            val pos = recyclerItemPosition(adapter.hasHeaderView())
            if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
            adapter.mOnItemClickListener?.onItemClick(v, pos)
        }
        itemView.setOnLongClickListener { v ->
            val pos = recyclerItemPosition(adapter.hasHeaderView())
            if (pos == RecyclerView.NO_POSITION) return@setOnLongClickListener true
            val listener = adapter.mOnItemLongClickListener ?: return@setOnLongClickListener false
            listener.onItemLongClick(v, pos)
            true
        }
    }

    private fun recyclerItemPosition(hasHeader: Boolean): Int {
        val absPos = absoluteAdapterPosition
        if (absPos == RecyclerView.NO_POSITION) return RecyclerView.NO_POSITION
        return if (hasHeader) absPos - 1 else absPos
    }

    @Suppress("UNCHECKED_CAST")
    private fun bindPagingItemClicks(adapter: BaseHostPagingAdapter<*, VB>) {
        bindPagingItemClicksTyped(adapter as BaseHostPagingAdapter<Any, VB>)
    }

    private fun <T : Any> bindPagingItemClicksTyped(adapter: BaseHostPagingAdapter<T, VB>) {
        itemView.setOnClickListener { v ->
            val listener = adapter.onPagingAdapterListener ?: return@setOnClickListener
            val pagingPos = bindingAdapterPosition
            if (pagingPos == RecyclerView.NO_POSITION) return@setOnClickListener
            val item = adapter.getAdapterItem(pagingPos) ?: return@setOnClickListener
            listener.onItemClick(v, item, pagingPos)
        }
        itemView.setOnLongClickListener { v ->
            val listener = adapter.onPagingAdapterListener ?: return@setOnLongClickListener false
            val pagingPos = bindingAdapterPosition
            if (pagingPos == RecyclerView.NO_POSITION) return@setOnLongClickListener true
            val item = adapter.getAdapterItem(pagingPos)
            if (item != null) {
                listener.onItemLongClick(v, item, pagingPos)
            }
            true
        }
    }
}
