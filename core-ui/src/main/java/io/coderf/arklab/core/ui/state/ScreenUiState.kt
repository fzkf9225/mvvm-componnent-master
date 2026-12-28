package io.coderf.arklab.core.ui.state

/**
 * 屏幕状态约定：每个页面的 UiState 都必须带 [chrome]。
 * ViewModel 更新业务字段时保留 chrome；框架更新 Loading / Toast / 导航时只改 chrome。
 *
 * 这些变化都由 ScreenChromeController.snapshot() 生成，再通过 withChrome 写回 uiState。
 * 所以它不是“传一次就定死”，而是 UDF 里壳层状态的那一块，会频繁被替换。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
interface ScreenUiState {
    /** 通用壳层，宿主自动渲染。 */
    val chrome: ScreenChrome

    /**
     * 返回替换 chrome 后的新状态，业务字段保持不变。
     *
     * @param chrome 新的壳层状态
     */
    fun withChrome(chrome: ScreenChrome): ScreenUiState
}
