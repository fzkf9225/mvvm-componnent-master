package io.coderf.arklab.common.base

import io.coderf.arklab.common.base.host.BaseHostSmartPagingFragment
import io.coderf.arklab.common.viewmodel.BasePagingViewModel

/**
 * SmartRefresh + Paging3 列表基类（推荐默认轨）。
 *
 * 壳布局 `base_smart_paging` 已无 DataBinding；逻辑在 [BaseHostSmartPagingFragment]。
 * 需要 typed ViewBinding 时用 [io.coderf.arklab.common.base.viewbinding.BaseVbSmartPagingFragment]。
 *
 * 迁移：原三泛型 `<VM, VDB, T>` 中的 `VDB` 已移除，请改为 `<VM, T>`；
 * 原 `binding.smartFreshLayout` 改为 [refreshLayout]。
 *
 * @author fz
 * @since 1.0
 */
abstract class BaseSmartPagingFragment<VM : BasePagingViewModel<*>, T : Any> :
    BaseHostSmartPagingFragment<VM, T>()
