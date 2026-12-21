package io.coderf.arklab.common.base.host;

import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.paging.PagingDataAdapter;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import org.jetbrains.annotations.NotNull;

import io.coderf.arklab.common.base.BaseViewHolder;
import io.coderf.arklab.common.listener.PagingAdapterListener;
import io.coderf.arklab.common.widget.recyclerview.SimpleItemTouchHelperCallback;

/**
 * Paging Adapter 宿主：Header / 空态计数 / 点击监听与 Binding 无关。
 * <p>
 * DataBinding item → {@link io.coderf.arklab.common.base.BasePagingAdapter}；
 * ViewBinding item → {@link io.coderf.arklab.common.base.viewbinding.BaseVbPagingAdapter}。
 * </p>
 *
 * @author fz
 * @since 1.8
 */
public abstract class BaseHostPagingAdapter<T, VB extends ViewBinding>
        extends PagingDataAdapter<T, BaseViewHolder<VB>>
        implements SimpleItemTouchHelperCallback.ItemTouchHelperAdapter {

    public PagingAdapterListener<T> onPagingAdapterListener;

    @Nullable
    private RecyclerView.Adapter<? extends RecyclerView.ViewHolder> pagingHeaderAdapter;

    public BaseHostPagingAdapter(@NonNull DiffUtil.ItemCallback<T> diffCallback) {
        super(diffCallback);
    }

    public void setPagingHeaderAdapter(
            @Nullable RecyclerView.Adapter<? extends RecyclerView.ViewHolder> pagingHeaderAdapter) {
        this.pagingHeaderAdapter = pagingHeaderAdapter;
    }

    @Nullable
    public RecyclerView.Adapter<? extends RecyclerView.ViewHolder> getPagingHeaderAdapter() {
        return pagingHeaderAdapter;
    }

    public int getPagingLeadingExtraItemCount() {
        return pagingHeaderAdapter != null ? pagingHeaderAdapter.getItemCount() : 0;
    }

    public int getContentItemCount() {
        return getItemCount();
    }

    @Override
    public void onBindViewHolder(@NonNull BaseViewHolder baseViewHolder, int pos) {
        onBindHolder(baseViewHolder, getItem(pos), pos);
    }

    public abstract void onBindHolder(BaseViewHolder<VB> holder, T item, int pos);

    @NotNull
    @Override
    public BaseViewHolder<VB> onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return createViewHold(inflateItemBinding(parent, viewType));
    }

    /** 子类完成 DataBindingUtil / ViewBinding.inflate。 */
    @NonNull
    protected abstract VB inflateItemBinding(@NonNull ViewGroup parent, int viewType);

    protected BaseViewHolder<VB> createViewHold(VB binding) {
        return new BaseViewHolder<>(binding, this);
    }

    public T getAdapterItem(int pos) {
        return getItem(pos);
    }

    @Override
    public void onItemDismiss(int position) {
        notifyItemRemoved(position);
    }

    @Override
    public void onItemMove(int from, int to) {
        notifyItemMoved(from, to);
    }

    public void setOnAdapterListener(PagingAdapterListener<T> l) {
        onPagingAdapterListener = l;
    }
}
