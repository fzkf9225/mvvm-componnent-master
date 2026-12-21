package io.coderf.arklab.common.base.viewbinding

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.host.BaseHostRecyclerViewAdapter

/**
 * RecyclerView Adapter（ViewBinding 轨）。子类钉死 `VB` 泛型即可。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseVbRecyclerViewAdapter<T, VB : ViewBinding> :
    BaseHostRecyclerViewAdapter<T, VB> {

    /** 无初始数据的构造，供 Java / Kotlin 子类 `super()` 调用。 */
    constructor() : super()

    /**
     * @param list 初始列表，可空
     */
    constructor(list: List<T>?) : super(list)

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

    override fun inflateHeaderBinding(parent: ViewGroup): VB {
        val headerId = headerViewId
            ?: throw IllegalStateException("getHeaderViewId() is null")
        val header = LayoutInflater.from(parent.context).inflate(headerId, parent, false)
        throw UnsupportedOperationException(
            "ViewBinding 轨请 override inflateHeaderBinding，或使用 setHeaderView(View)。header=$header"
        )
    }
}
