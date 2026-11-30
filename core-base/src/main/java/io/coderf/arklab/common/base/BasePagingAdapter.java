package io.coderf.arklab.common.base;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.databinding.DataBindingUtil;
import androidx.recyclerview.widget.DiffUtil;
import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.base.host.BaseHostPagingAdapter;

/**
 * DataBinding Paging 基类。item 布局需保留 {@code <layout>}。
 * ViewBinding item 请用 {@link io.coderf.arklab.common.base.viewbinding.BaseVbPagingAdapter}。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @updated 2026/11/30 Host 抽层
 */
public abstract class BasePagingAdapter<T, VDB extends ViewBinding>
        extends BaseHostPagingAdapter<T, VDB> {

    public BasePagingAdapter(@NonNull DiffUtil.ItemCallback<T> diffCallback) {
        super(diffCallback);
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    protected VDB inflateItemBinding(@NonNull ViewGroup parent, int viewType) {
        return (VDB) DataBindingUtil.inflate(
                LayoutInflater.from(parent.getContext()), getLayoutId(), parent, false);
    }

    protected abstract int getLayoutId();
}
