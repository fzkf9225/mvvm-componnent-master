package io.coderf.arklab.common.base.host;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import io.coderf.arklab.common.base.BaseViewHolder;
import io.coderf.arklab.common.listener.OnHeaderViewClickListener;
import io.coderf.arklab.common.widget.recyclerview.SimpleItemTouchHelperCallback;

/**
 * RecyclerView Adapter 宿主：列表数据 / Header / 点击与 Binding 无关。
 *
 * @author fz
 * @since 1.8
 */
public abstract class BaseHostRecyclerViewAdapter<T, VB extends ViewBinding>
        extends RecyclerView.Adapter<BaseViewHolder<VB>>
        implements SimpleItemTouchHelperCallback.ItemTouchHelperAdapter {

    protected final String TAG = this.getClass().getSimpleName();
    protected final List<T> mList = new ArrayList<>();

    public static final int TYPE_HEAD = 1;
    public static final int TYPE_NORMAL = 0;

    public OnItemClickListener mOnItemClickListener;
    public OnItemLongClickListener mOnItemLongClickListener;
    public OnHeaderViewClickListener onHeaderViewClickListener;

    private View headerView;

    public BaseHostRecyclerViewAdapter() {
    }

    public BaseHostRecyclerViewAdapter(List<T> list) {
        setList(list);
    }

    public boolean hasHeaderView() {
        return getHeaderViewId() != null || headerView != null;
    }

    public void setHeaderView(View headerView) {
        this.headerView = headerView;
        notifyItemInserted(0);
    }

    public T getItem(int position) {
        return mList.get(position);
    }

    public View getHeaderView() {
        return headerView;
    }

    public void addAll(List<T> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        int oldSize = this.mList.size();
        this.mList.addAll(items);
        // 插入起点为追加前的 list 下标；有 header 时 adapter 位置再 +1
        int adapterStart = hasHeaderView() ? oldSize + 1 : oldSize;
        notifyItemRangeInserted(adapterStart, items.size());
    }

    public Integer getHeaderViewId() {
        return null;
    }

    @Override
    public void onBindViewHolder(@NonNull final BaseViewHolder baseViewHolder, final int pos) {
        if (getItemViewType(pos) == TYPE_HEAD) {
            onBindHeaderHolder(baseViewHolder);
            return;
        }
        int realPosition = hasHeaderView() ? (pos - 1) : pos;
        onBindHolder(baseViewHolder, realPosition);
    }

    public void onBindHeaderHolder(final BaseViewHolder holder) {
    }

    public abstract void onBindHolder(final BaseViewHolder<VB> holder, final int pos);

    @Override
    public int getItemCount() {
        int count = mList.size();
        if (hasHeaderView()) {
            return count + 1;
        }
        return count;
    }

    @Override
    public int getItemViewType(int position) {
        if (hasHeaderView() && position == 0) {
            return TYPE_HEAD;
        }
        return TYPE_NORMAL;
    }

    @NotNull
    @Override
    public BaseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEAD && getHeaderViewId() != null) {
            return createHeaderViewHold(inflateHeaderBinding(parent));
        } else if (viewType == TYPE_HEAD && headerView != null) {
            return createHeaderViewHold(headerView);
        } else {
            return createViewHold(inflateItemBinding(parent, viewType));
        }
    }

    @NonNull
    protected abstract VB inflateItemBinding(@NonNull ViewGroup parent, int viewType);

    /** 默认头布局走 layoutId inflate；DB/VB 子类可覆盖。 */
    @NonNull
    protected abstract VB inflateHeaderBinding(@NonNull ViewGroup parent);

    protected <HVDB extends ViewBinding> BaseViewHolder<HVDB> createHeaderViewHold(HVDB binding) {
        return new BaseViewHolder<>(binding, true, this);
    }

    protected BaseViewHolder createHeaderViewHold(View headerView) {
        return new BaseViewHolder<>(headerView, true, this);
    }

    protected BaseViewHolder<VB> createViewHold(VB binding) {
        return new BaseViewHolder<>(binding, this);
    }

    public void setList(List<T> list) {
        this.mList.clear();
        if (list != null && !list.isEmpty()) {
            this.mList.addAll(list);
        }
        notifyDataSetChanged();
    }

    public List<T> getList() {
        return mList;
    }

    public void setList(T[] list) {
        ArrayList<T> arrayList = list != null ? new ArrayList<>(Arrays.asList(list)) : new ArrayList<>();
        setList(arrayList);
    }

    @Override
    public void onItemDismiss(int position) {
        int dataIndex = toDataIndex(position);
        if (dataIndex < 0 || dataIndex >= mList.size()) {
            return;
        }
        mList.remove(dataIndex);
        notifyItemRemoved(position);
    }

    @Override
    public void onItemMove(int from, int to) {
        int fromData = toDataIndex(from);
        int toData = toDataIndex(to);
        if (fromData < 0 || toData < 0
                || fromData >= mList.size()
                || toData >= mList.size()) {
            return;
        }
        Collections.swap(mList, fromData, toData);
        notifyItemMoved(from, to);
    }

    /** adapter 位置 → mList 下标；点在 header 上返回 -1 */
    private int toDataIndex(int adapterPosition) {
        if (hasHeaderView()) {
            if (adapterPosition <= 0) {
                return -1;
            }
            return adapterPosition - 1;
        }
        return adapterPosition;
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        mOnItemClickListener = l;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener l) {
        mOnItemLongClickListener = l;
    }

    public interface OnItemClickListener {
        void onItemClick(View view, int position);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(View view, int position);
    }

    public void setOnHeaderViewClickListener(OnHeaderViewClickListener onHeaderViewClickListener) {
        this.onHeaderViewClickListener = onHeaderViewClickListener;
    }
}
