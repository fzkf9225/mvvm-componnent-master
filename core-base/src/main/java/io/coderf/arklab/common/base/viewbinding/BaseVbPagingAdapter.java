package io.coderf.arklab.common.base.viewbinding;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.base.host.BaseHostPagingAdapter;

/**
 * Paging Adapter（ViewBinding 轨）。子类钉死 {@code VB} 泛型即可。
 *
 * @author fz
 * @since 1.8
 * @updated 2.2.0 泛型解析 Binding 类
 */
public abstract class BaseVbPagingAdapter<T, VB extends ViewBinding>
        extends BaseHostPagingAdapter<T, VB> {

    public BaseVbPagingAdapter(@NonNull DiffUtil.ItemCallback<T> diffCallback) {
        super(diffCallback);
    }

    @NonNull
    protected Class<VB> getBindingClass() {
        return ViewBindingUtil.resolveBindingClass(this);
    }

    @NonNull
    protected VB inflateBinding(@NonNull LayoutInflater inflater,
                                @NonNull ViewGroup parent,
                                boolean attachToParent) {
        return ViewBindingUtil.inflate(getBindingClass(), inflater, parent, attachToParent);
    }

    @NonNull
    @Override
    protected VB inflateItemBinding(@NonNull ViewGroup parent, int viewType) {
        return inflateBinding(LayoutInflater.from(parent.getContext()), parent, false);
    }
}
