package io.coderf.arklab.common.base.viewbinding;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.viewbinding.ViewBinding;

import java.util.List;

import io.coderf.arklab.common.base.host.BaseHostRecyclerViewAdapter;

/**
 * RecyclerView Adapter（ViewBinding 轨）。子类钉死 {@code VB} 泛型即可。
 *
 * @author fz
 * @since 1.8
 * @updated 2.2.0 泛型解析 Binding 类
 */
public abstract class BaseVbRecyclerViewAdapter<T, VB extends ViewBinding>
        extends BaseHostRecyclerViewAdapter<T, VB> {

    public BaseVbRecyclerViewAdapter() {
    }

    public BaseVbRecyclerViewAdapter(List<T> list) {
        super(list);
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

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    protected VB inflateHeaderBinding(@NonNull ViewGroup parent) {
        Integer headerId = getHeaderViewId();
        if (headerId == null) {
            throw new IllegalStateException("getHeaderViewId() is null");
        }
        View header = LayoutInflater.from(parent.getContext()).inflate(headerId, parent, false);
        throw new UnsupportedOperationException(
                "ViewBinding 轨请 override inflateHeaderBinding，或使用 setHeaderView(View)。header="
                        + header);
    }
}
