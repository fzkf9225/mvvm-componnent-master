package io.coderf.arklab.common.base

import androidx.recyclerview.widget.DiffUtil
import io.coderf.arklab.common.bean.base.BasePagingBean
import java.util.Objects

/**
 * 分页 Diff 默认实现。必须继承 [BasePagingBean]，否则无法按 id 比较。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
class DefaultDiffCallback<T : BasePagingBean> : DiffUtil.ItemCallback<T>() {

    override fun areItemsTheSame(oldItem: T, newItem: T): Boolean {
        return Objects.equals(oldItem.id, newItem.id)
    }

    override fun areContentsTheSame(oldItem: T, newItem: T): Boolean {
        return Objects.equals(oldItem, newItem)
    }
}
