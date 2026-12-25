package io.coderf.arklab.core.ui.state

/**
 * 无业务字段的屏幕状态，仅含 [chrome]。
 *
 * 空壳页、纯展示页、分页列表（列表数据走 Paging Flow）使用本类型。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class EmptyUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): EmptyUiState = copy(chrome = chrome)

    companion object {
        /** 初始空状态。 */
        @JvmField
        val INITIAL: EmptyUiState = EmptyUiState()
    }
}
