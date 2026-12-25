package io.coderf.arklab.core.ui.state

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 在 [LifecycleOwner] 上收集屏幕 [ScreenUiState]（STARTED 时活跃）。
 *
 * 框架宿主已自动 collect 并渲染 chrome；页面仅在非标准宿主（如自定义控件）中使用本方法。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
fun <S : ScreenUiState> LifecycleOwner.collectScreenUiState(
    stateFlow: StateFlow<S>,
    minActiveState: Lifecycle.State = Lifecycle.State.STARTED,
    collector: (S) -> Unit
) {
    lifecycleScope.launch {
        repeatOnLifecycle(minActiveState) {
            stateFlow.collect { collector(it) }
        }
    }
}

/**
 * 在 [LifecycleOwner] 上收集内容区 [ContentState]（STARTED 时活跃）。
 */
fun <T> LifecycleOwner.collectContentState(
    stateFlow: StateFlow<ContentState<T>>,
    minActiveState: Lifecycle.State = Lifecycle.State.STARTED,
    collector: (ContentState<T>) -> Unit
) {
    lifecycleScope.launch {
        repeatOnLifecycle(minActiveState) {
            stateFlow.collect { collector(it) }
        }
    }
}
