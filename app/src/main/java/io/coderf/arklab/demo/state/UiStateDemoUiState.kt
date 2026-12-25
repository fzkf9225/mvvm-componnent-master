package io.coderf.arklab.demo.state

import io.coderf.arklab.core.ui.state.ContentState
import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState

/**
 * UiState 演示页的屏幕状态。
 *
 * 每个页面自定义一份：必须带 [chrome]（宿主渲染 Loading / Toast / 跳转），
 * 其余字段由本页自己定义、赋值、在 [io.coderf.arklab.demo.activity.UiStateDemoActivity.render] 里画出来。
 *
 * @property chrome 框架壳层，页面不要直接改；Loading / Toast 由 ViewModel 写入
 * @property keyword 自定义输入，演示普通字段如何进 uiState
 * @property likeCount 自定义计数，演示 copy 赋值
 * @property lastAction 最近一次用户操作说明，方便对照状态变化
 * @property content 内容区四态，只是本页状态里的一个字段
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/12/23 10:27
 * @updated 2026/12/23 13:13
 */
data class UiStateDemoUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val keyword: String = "",
    val likeCount: Int = 0,
    val lastAction: String = "进入页面",
    val content: ContentState<List<String>> = ContentState.Loading("首次加载…"),
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): UiStateDemoUiState = copy(chrome = chrome)
}
