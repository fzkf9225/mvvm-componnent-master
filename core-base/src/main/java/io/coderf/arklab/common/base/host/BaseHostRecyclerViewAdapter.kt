package io.coderf.arklab.common.base.host

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.BaseViewHolder
import io.coderf.arklab.common.listener.OnHeaderViewClickListener
import io.coderf.arklab.common.widget.recyclerview.SimpleItemTouchHelperCallback
import java.util.Collections

/**
 * RecyclerView Adapter 宿主：列表数据 / Header / 点击与 Binding 无关。
 *
 * Kotlin 实现，保持对 Java 子类可继承；点击监听仍为接口，便于 Java 实现。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseHostRecyclerViewAdapter<T, VB : ViewBinding> :
    RecyclerView.Adapter<BaseViewHolder<VB>>,
    SimpleItemTouchHelperCallback.ItemTouchHelperAdapter {

    /** 日志 TAG，默认取当前类简单名。 */
    @JvmField
    protected val TAG: String = this.javaClass.simpleName

    /** 列表数据源。 */
    @JvmField
    protected val mList: MutableList<T> = ArrayList()

    companion object {
        const val TYPE_HEAD = 1
        const val TYPE_NORMAL = 0
    }

    /** item 点击监听。 */
    @JvmField
    var mOnItemClickListener: OnItemClickListener? = null

    /** item 长按监听。 */
    @JvmField
    var mOnItemLongClickListener: OnItemLongClickListener? = null

    /** Header 点击监听。 */
    @JvmField
    var onHeaderViewClickListener: OnHeaderViewClickListener? = null

    private var headerViewField: View? = null

    /** 无初始数据的构造，供 Java / Kotlin 子类 `super()` 调用。 */
    constructor() : super()

    /**
     * @param list 初始列表，可空；空则保持空列表
     */
    constructor(list: List<T>?) : super() {
        setList(list)
    }

    open fun hasHeaderView(): Boolean {
        return headerViewId != null || headerViewField != null
    }

    open fun setHeaderView(headerView: View?) {
        this.headerViewField = headerView
        notifyItemInserted(0)
    }

    open fun getItem(position: Int): T {
        return mList[position]
    }

    /** Header View；Java 侧仍为 `getHeaderView()`。 */
    open val headerView: View?
        get() = headerViewField

    open fun addAll(items: List<T>?) {
        if (items.isNullOrEmpty()) {
            return
        }
        val oldSize = mList.size
        mList.addAll(items)
        // 插入起点为追加前的 list 下标；有 header 时 adapter 位置再 +1
        val adapterStart = if (hasHeaderView()) oldSize + 1 else oldSize
        notifyItemRangeInserted(adapterStart, items.size)
    }

    /**
     * Header 布局 id；无 layout header 时返回 null。
     * Java 侧仍为 `getHeaderViewId()`。
     */
    open val headerViewId: Int?
        get() = null

    override fun onBindViewHolder(baseViewHolder: BaseViewHolder<VB>, pos: Int) {
        if (getItemViewType(pos) == TYPE_HEAD) {
            onBindHeaderHolder(baseViewHolder)
            return
        }
        val realPosition = if (hasHeaderView()) pos - 1 else pos
        onBindHolder(baseViewHolder, realPosition)
    }

    open fun onBindHeaderHolder(holder: BaseViewHolder<*>) {
        // default no-op
    }

    abstract fun onBindHolder(holder: BaseViewHolder<VB>, pos: Int)

    override fun getItemCount(): Int {
        val count = mList.size
        return if (hasHeaderView()) count + 1 else count
    }

    override fun getItemViewType(position: Int): Int {
        if (hasHeaderView() && position == 0) {
            return TYPE_HEAD
        }
        return TYPE_NORMAL
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder<VB> {
        return when {
            viewType == TYPE_HEAD && headerViewId != null -> {
                @Suppress("UNCHECKED_CAST")
                createHeaderViewHold(inflateHeaderBinding(parent)) as BaseViewHolder<VB>
            }
            viewType == TYPE_HEAD && headerViewField != null -> {
                @Suppress("UNCHECKED_CAST")
                createHeaderViewHold(headerViewField!!) as BaseViewHolder<VB>
            }
            else -> createViewHold(inflateItemBinding(parent, viewType))
        }
    }

    protected abstract fun inflateItemBinding(parent: ViewGroup, viewType: Int): VB

    /** 默认头布局走 layoutId inflate；DB/VB 子类可覆盖。 */
    protected abstract fun inflateHeaderBinding(parent: ViewGroup): VB

    protected open fun <HVDB : ViewBinding> createHeaderViewHold(binding: HVDB): BaseViewHolder<HVDB> {
        return BaseViewHolder(binding, true, this)
    }

    protected open fun createHeaderViewHold(headerView: View): BaseViewHolder<*> {
        return BaseViewHolder<VB>(headerView, true, this)
    }

    protected open fun createViewHold(binding: VB): BaseViewHolder<VB> {
        return BaseViewHolder(binding, this)
    }

    @SuppressLint("NotifyDataSetChanged")
    open fun setList(list: List<T>?) {
        mList.clear()
        if (!list.isNullOrEmpty()) {
            mList.addAll(list)
        }
        notifyDataSetChanged()
    }

    /** 列表数据。Java 侧仍为 `getList()`。 */
    open val list: MutableList<T>
        get() = mList

    open fun setList(list: Array<T>?) {
        val arrayList = if (list != null) ArrayList(list.asList()) else ArrayList()
        setList(arrayList)
    }

    override fun onItemDismiss(position: Int) {
        val dataIndex = toDataIndex(position)
        if (dataIndex < 0 || dataIndex >= mList.size) {
            return
        }
        mList.removeAt(dataIndex)
        notifyItemRemoved(position)
    }

    override fun onItemMove(from: Int, to: Int) {
        val fromData = toDataIndex(from)
        val toData = toDataIndex(to)
        if (fromData < 0 || toData < 0 || fromData >= mList.size || toData >= mList.size) {
            return
        }
        Collections.swap(mList, fromData, toData)
        notifyItemMoved(from, to)
    }

    /** adapter 位置 → mList 下标；点在 header 上返回 -1 */
    private fun toDataIndex(adapterPosition: Int): Int {
        return if (hasHeaderView()) {
            if (adapterPosition <= 0) -1 else adapterPosition - 1
        } else {
            adapterPosition
        }
    }

    open fun setOnItemClickListener(l: OnItemClickListener?) {
        mOnItemClickListener = l
    }

    open fun setOnItemLongClickListener(l: OnItemLongClickListener?) {
        mOnItemLongClickListener = l
    }

    fun interface OnItemClickListener {
        fun onItemClick(view: View, position: Int)
    }

    fun interface OnItemLongClickListener {
        fun onItemLongClick(view: View, position: Int)
    }

    open fun setOnHeaderViewClickListener(listener: OnHeaderViewClickListener?) {
        this.onHeaderViewClickListener = listener
    }
}
