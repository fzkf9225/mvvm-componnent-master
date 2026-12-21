package io.coderf.arklab.common.base

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.host.BaseHostRecyclerViewAdapter

/**
 * DataBinding 列表基类。item 布局需保留 `<layout>`。
 * 无表达式列表请用 [io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter]。
 *
 * @author fz
 * @since 1.0
 */
abstract class BaseRecyclerViewAdapter<T, VDB : ViewBinding> :
    BaseHostRecyclerViewAdapter<T, VDB> {

    /** 兼容历史 `BaseRecyclerViewAdapter.OnItemClickListener` 引用名。 */
    fun interface OnItemClickListener : BaseHostRecyclerViewAdapter.OnItemClickListener

    /** 兼容历史 `BaseRecyclerViewAdapter.OnItemLongClickListener` 引用名。 */
    fun interface OnItemLongClickListener : BaseHostRecyclerViewAdapter.OnItemLongClickListener

    /** 无初始数据的构造，供 Java / Kotlin 子类 `super()` 调用。 */
    constructor() : super()

    /**
     * @param list 初始列表，可空
     */
    constructor(list: List<T>?) : super(list)

    @Suppress("UNCHECKED_CAST")
    override fun inflateItemBinding(parent: ViewGroup, viewType: Int): VDB {
        return DataBindingUtil.inflate(
            LayoutInflater.from(parent.context),
            getLayoutId(),
            parent,
            false
        ) as VDB
    }

    @Suppress("UNCHECKED_CAST")
    override fun inflateHeaderBinding(parent: ViewGroup): VDB {
        val headerId = headerViewId
            ?: throw IllegalStateException("getHeaderViewId() is null")
        return DataBindingUtil.inflate(
            LayoutInflater.from(parent.context),
            headerId,
            parent,
            false
        ) as VDB
    }

    protected abstract fun getLayoutId(): Int
}
