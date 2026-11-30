package io.coderf.arklab.common.base;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.databinding.DataBindingUtil;
import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.base.host.BaseHostRecyclerViewAdapter;

/**
 * DataBinding 列表基类。item 布局需保留 {@code <layout>}。
 * 无表达式列表请用 {@link io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter}。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @updated 2026/11/30 Host 抽层
 */
public abstract class BaseRecyclerViewAdapter<T, VDB extends ViewBinding>
        extends BaseHostRecyclerViewAdapter<T, VDB> {

    /** 兼容历史 {@code BaseRecyclerViewAdapter.OnItemClickListener} 引用名。 */
    public interface OnItemClickListener extends BaseHostRecyclerViewAdapter.OnItemClickListener {
    }

    /** 兼容历史 {@code BaseRecyclerViewAdapter.OnItemLongClickListener} 引用名。 */
    public interface OnItemLongClickListener extends BaseHostRecyclerViewAdapter.OnItemLongClickListener {
    }

    public BaseRecyclerViewAdapter() {
    }

    public BaseRecyclerViewAdapter(java.util.List<T> list) {
        super(list);
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    protected VDB inflateItemBinding(@NonNull ViewGroup parent, int viewType) {
        return (VDB) DataBindingUtil.inflate(
                LayoutInflater.from(parent.getContext()), getLayoutId(), parent, false);
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    protected VDB inflateHeaderBinding(@NonNull ViewGroup parent) {
        Integer headerId = getHeaderViewId();
        if (headerId == null) {
            throw new IllegalStateException("getHeaderViewId() is null");
        }
        return (VDB) DataBindingUtil.inflate(
                LayoutInflater.from(parent.getContext()), headerId, parent, false);
    }

    protected abstract int getLayoutId();
}
