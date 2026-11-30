package io.coderf.arklab.common.base;

import io.coderf.arklab.common.base.host.BaseHostSmartPagingFragment;
import io.coderf.arklab.common.viewmodel.BasePagingViewModel;

/**
 * SmartRefresh + Paging3 列表基类（推荐默认轨）。
 * <p>
 * 壳布局 {@code base_smart_paging} 已无 DataBinding；逻辑在
 * {@link BaseHostSmartPagingFragment}。需要 typed ViewBinding 时用
 * {@link io.coderf.arklab.common.base.viewbinding.BaseVbSmartPagingFragment}。
 * </p>
 * <p>
 * <b>迁移</b>：原三泛型 {@code <VM, VDB, T>} 中的 {@code VDB} 已移除。
 * 请改为 {@code <VM, T>}；原 {@code binding.smartFreshLayout} 改为 {@link #refreshLayout}。
 * </p>
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @updated 2026/11/30 Host 化，去掉壳 DataBinding
 */
public abstract class BaseSmartPagingFragment<VM extends BasePagingViewModel, T>
        extends BaseHostSmartPagingFragment<VM, T> {
}
