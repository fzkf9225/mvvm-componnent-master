package io.coderf.arklab.demo.adapter;

import androidx.annotation.NonNull;

import java.util.Collections;

import io.coderf.arklab.common.base.BaseViewHolder;
import io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter;
import io.coderf.arklab.demo.databinding.DemoSmartPagingHeaderBannerBinding;

/**
 * SmartPaging + 头布局示例：单条 16:9 区域展示图片。
 * <p>框架头适配器槽位可接任意 {@link androidx.recyclerview.widget.RecyclerView.Adapter}；
 * Demo 自身走 {@link BaseVbRecyclerViewAdapter}，避免手写 Adapter 样板代码。</p>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/11 9:20
 */
public class DemoSmartPagingRatioHeaderAdapter
        extends BaseVbRecyclerViewAdapter<Boolean, DemoSmartPagingHeaderBannerBinding> {

    public DemoSmartPagingRatioHeaderAdapter() {
        // 静态头图一条即可
        super(Collections.singletonList(Boolean.TRUE));
    }

    @Override
    public void onBindHolder(
            @NonNull BaseViewHolder<DemoSmartPagingHeaderBannerBinding> holder,
            int pos
    ) {
        // 示例使用布局内静态 src，无需绑定数据
    }
}
