package io.coderf.arklab.common.base.host

import android.view.ViewGroup
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.BaseViewHolder
import io.coderf.arklab.common.listener.PagingAdapterListener
import io.coderf.arklab.common.widget.recyclerview.SimpleItemTouchHelperCallback

/**
 * Paging Adapter 宿主：Header / 空态计数 / 点击监听与 Binding 无关。
 *
 * DataBinding item → [io.coderf.arklab.common.base.BasePagingAdapter]；
 * ViewBinding item → [io.coderf.arklab.common.base.viewbinding.BaseVbPagingAdapter]。
 *
 * Kotlin 实现，保持对 Java 子类可继承。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseHostPagingAdapter<T : Any, VB : ViewBinding>(
    diffCallback: DiffUtil.ItemCallback<T>
) : PagingDataAdapter<T, BaseViewHolder<VB>>(diffCallback),
    SimpleItemTouchHelperCallback.ItemTouchHelperAdapter {

    @JvmField
    var onPagingAdapterListener: PagingAdapterListener<T>? = null

    private var pagingHeaderAdapterField: RecyclerView.Adapter<out RecyclerView.ViewHolder>? = null

    open fun setPagingHeaderAdapter(
        pagingHeaderAdapter: RecyclerView.Adapter<out RecyclerView.ViewHolder>?
    ) {
        this.pagingHeaderAdapterField = pagingHeaderAdapter
    }

    /** Paging Header Adapter；Java 侧仍为 `getPagingHeaderAdapter()`。 */
    open val pagingHeaderAdapter: RecyclerView.Adapter<out RecyclerView.ViewHolder>?
        get() = pagingHeaderAdapterField

    open fun getPagingLeadingExtraItemCount(): Int {
        return pagingHeaderAdapterField?.itemCount ?: 0
    }

    /**
     * 内容条数（不含 ConcatAdapter 头尾）。Java 侧仍为 `getContentItemCount()`。
     */
    open val contentItemCount: Int
        get() = itemCount

    override fun onBindViewHolder(baseViewHolder: BaseViewHolder<VB>, pos: Int) {
        onBindHolder(baseViewHolder, getItem(pos), pos)
    }

    abstract fun onBindHolder(holder: BaseViewHolder<VB>, item: T?, pos: Int)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder<VB> {
        return createViewHold(inflateItemBinding(parent, viewType))
    }

    /** 子类完成 DataBindingUtil / ViewBinding.inflate。 */
    protected abstract fun inflateItemBinding(parent: ViewGroup, viewType: Int): VB

    protected open fun createViewHold(binding: VB): BaseViewHolder<VB> {
        return BaseViewHolder(binding, this)
    }

    open fun getAdapterItem(pos: Int): T? = getItem(pos)

    override fun onItemDismiss(position: Int) {
        notifyItemRemoved(position)
    }

    override fun onItemMove(from: Int, to: Int) {
        notifyItemMoved(from, to)
    }

    open fun setOnAdapterListener(l: PagingAdapterListener<T>?) {
        onPagingAdapterListener = l
    }
}
