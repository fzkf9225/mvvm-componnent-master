package io.coderf.arklab.common.base.host

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel 工具基类（启动页等），不含页面引用。
 *
 * 继承普通 [ViewModel]，不持有 Application / Context。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/12/21 17:56
 * @updated 2026/12/23
 */
open class BaseHostViewModel<S : Any>(initialState: S) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)

    /** Module-owned state without screen chrome semantics. */
    val uiState: StateFlow<S> = _uiState.asStateFlow()

    protected open fun updateState(transform: (S) -> S) {
        _uiState.value = transform(_uiState.value)
    }

    protected fun replaceState(state: S) {
        _uiState.value = state
    }

    /** 日志 TAG，默认取当前类简单名。 */
    protected val TAG: String = this.javaClass.simpleName
}
