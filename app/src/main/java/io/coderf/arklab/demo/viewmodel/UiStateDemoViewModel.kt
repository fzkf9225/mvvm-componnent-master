package io.coderf.arklab.demo.viewmodel

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.core.ui.state.ContentState
import io.coderf.arklab.demo.state.UiStateDemoUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UiState 演示 ViewModel：页面只调方法，状态一律 [updateState] 写回 [uiState]。
 *
 * 赋值约定：
 * - 改业务字段：`updateState { it.copy(...) }`
 * - 改内容区：把 [ContentState] 写进 `content`
 * - 改遮罩 / Toast：走 [launchRequest] / [showToast]，框架写入 `chrome`
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/23 11:41
 */
@HiltViewModel
class UiStateDemoViewModel @Inject constructor() : BaseViewModel<UiStateDemoUiState>(UiStateDemoUiState()) {

    private var contentJob: Job? = null

    /** 输入关键字，写入自定义字段 [UiStateDemoUiState.keyword]。 */
    fun updateKeyword(keyword: String) {
        updateState { it.copy(keyword = keyword, lastAction = "输入关键字") }
    }

    /** 点赞计数 +1，演示普通字段赋值。 */
    fun incrementLike() {
        updateState {
            it.copy(
                likeCount = it.likeCount + 1,
                lastAction = "点赞 +1"
            )
        }
    }

    /** 模拟成功，内容区进入 Success。 */
    fun loadSuccess() {
        loadContent("点击：加载成功") {
            ContentState.Success(
                listOf(
                    "这一页只有一条 uiState",
                    "keyword / likeCount 是自定义字段",
                    "content 是内容区四态",
                    "chrome 由宿主渲染，页面不用管"
                )
            )
        }
    }

    /** 模拟空数据。 */
    fun loadEmpty() {
        loadContent("点击：加载空数据") {
            ContentState.Empty("没有匹配结果，换个条件再试")
        }
    }

    /** 模拟失败。 */
    fun loadError() {
        loadContent("点击：模拟失败") {
            ContentState.Error(
                message = "网络异常，请稍后重试",
                retryable = true
            )
        }
    }

    /**
     * 只开 chrome 遮罩，不改内容区。
     * 用来对比：内容区 Loading 和全屏遮罩是两层。
     */
    fun demoOverlayMask() {
        updateState { it.copy(lastAction = "点击：chrome 遮罩") }
        launchRequest(
            RequestOptions(
                loadingMessage = "遮罩 Loading 中（可返回取消）…",
                loadingCancelPolicy = LoadingCancelPolicy.CancelRequest
            )
        ) {
            delay(OVERLAY_DELAY_MS)
            showToast("遮罩已关闭，内容区仍是 ${contentLabel(uiState.value.content)}")
        }
    }

    /** 业务 Toast 写入 chrome.notice，由宿主弹出。 */
    fun demoToast() {
        updateState { it.copy(lastAction = "点击：chrome Toast") }
        showToast("这条 Toast 来自 chrome.notice，旋转后不会重放")
    }

    private fun loadContent(
        action: String,
        result: () -> ContentState<List<String>>,
    ) {
        contentJob?.cancel()
        contentJob = viewModelScope.launch {
            updateState {
                it.copy(
                    lastAction = action,
                    content = ContentState.Loading("内容区加载中…")
                )
            }
            delay(MOCK_DELAY_MS)
            updateState { it.copy(content = result()) }
        }
    }

    companion object {
        private const val MOCK_DELAY_MS = 800L
        private const val OVERLAY_DELAY_MS = 2500L

        /** 内容区状态短标签，供演示页和 Toast 使用。 */
        fun contentLabel(content: ContentState<List<String>>): String = when (content) {
            is ContentState.Loading -> "Loading"
            is ContentState.Success -> "Success(${content.data.size})"
            is ContentState.Empty -> "Empty"
            is ContentState.Error -> "Error"
        }
    }
}
