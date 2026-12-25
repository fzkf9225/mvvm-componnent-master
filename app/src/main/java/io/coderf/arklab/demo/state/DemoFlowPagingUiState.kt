package io.coderf.arklab.demo.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState

/**
 * 新闻 Flow 分页页屏幕状态。
 *
 * 列表数据仍走 [io.coderf.arklab.demo.viewmodel.DemoFlowPagingViewModel] 的 `dataFlow`；
 * 这里只放列表之外的业务字段。
 *
 * @property chrome 框架壳层，Loading / Toast 由 ViewModel 写入
 * @property selectedTitle 当前选中行标题；未选中为 `null`
 * @property selectedPosition 当前选中行号；未选中为 `-1`
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 13:50
 */
data class DemoFlowPagingUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val selectedTitle: String? = null,
    val selectedPosition: Int = -1,
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): DemoFlowPagingUiState = copy(chrome = chrome)
}
