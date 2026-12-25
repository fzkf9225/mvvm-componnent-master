package io.coderf.arklab.media.state

import io.coderf.arklab.media.bean.MediaResult

/** 单个 MediaHelper 会话的状态，包含当前操作和待消费结果。 */
data class MediaUiState(
    /** 当前媒体操作状态。 */
    val operation: MediaOperationState = MediaOperationState.Idle,
    /** 尚未由宿主消费的结果事件。 */
    val pendingResults: List<MediaResultEvent> = emptyList(),
)

/** 媒体操作的生命周期状态。 */
sealed interface MediaOperationState {
    /** 当前没有进行中的操作。 */
    data object Idle : MediaOperationState
    /** 操作正在执行，进度未知时为 null。 */
    data class Running(val id: Long, val kind: Kind, val progress: Int? = null) : MediaOperationState
    /** 操作失败。 */
    data class Failed(val id: Long, val message: String?) : MediaOperationState
    /** 操作已完成。 */
    data class Completed(val id: Long) : MediaOperationState

    /** 由 UiState 跟踪的耗时操作类型。 */
    enum class Kind { COMPRESS, WATERMARK }
}

/** 带唯一编号的待消费媒体结果。 */
data class MediaResultEvent(val id: Long, val result: MediaResult)
