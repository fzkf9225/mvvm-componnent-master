package io.coderf.arklab.core.ui.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 可复用的 [ContentState] 持有者，便于在页面状态之外单独组合内容区。
 *
 * 屏幕主路径请把 [ContentState] 作为 [ScreenUiState] 字段，由宿主 collect 整页 `uiState`。
 *
 * @author fz
 * @version 2.0
 * @since 1.2.0
 * @updated 2026/12/23
 */
class ContentStateHolder<T>(
    /** 初始状态，默认 [ContentState.Loading]。 */
    initial: ContentState<T> = ContentState.Loading()
) {
    private val _state = MutableStateFlow(initial)
    /** 只读状态流。 */
    val state: StateFlow<ContentState<T>> = _state.asStateFlow()

    /** 当前状态快照。 */
    val value: ContentState<T>
        get() = _state.value

    /** 直接设置任意状态。 */
    fun set(state: ContentState<T>) {
        _state.value = state
    }

    /** 进入 Loading。 */
    fun loading(message: String? = null) {
        _state.value = ContentState.Loading(message)
    }

    /** 进入 Success。 */
    fun success(data: T) {
        _state.value = ContentState.Success(data)
    }

    /** 进入 Empty。 */
    fun empty(message: String? = null) {
        _state.value = ContentState.Empty(message)
    }

    /** 进入 Error。 */
    fun error(
        message: String? = null,
        throwable: Throwable? = null,
        retryable: Boolean = true
    ) {
        _state.value = ContentState.Error(message, throwable, retryable)
    }

    /** 若当前为 Success，用 [transform] 更新数据；否则忽略。 */
    fun updateData(transform: (T) -> T) {
        val cur = _state.value
        if (cur is ContentState.Success) {
            _state.value = ContentState.Success(transform(cur.data))
        }
    }
}
