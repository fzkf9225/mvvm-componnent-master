package io.coderf.arklab.media

import io.coderf.arklab.common.base.host.BaseHostViewModel
import io.coderf.arklab.media.bean.MediaResult
import io.coderf.arklab.media.state.MediaOperationState
import io.coderf.arklab.media.state.MediaResultEvent
import io.coderf.arklab.media.state.MediaUiState
import java.util.concurrent.atomic.AtomicLong

/**
 * 单个 MediaHelper 会话的状态持有者。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/24 10:03
 */
class MediaViewModel : BaseHostViewModel<MediaUiState>(MediaUiState()) {
    /** 为操作和结果事件生成会话内唯一编号。 */
    private val ids = AtomicLong(0L)

    /**
     * 开始一项媒体操作并返回其编号。
     * @param kind 操作类型
     */
    fun begin(kind: MediaOperationState.Kind): Long {
        val id = ids.incrementAndGet()
        updateState { it.copy(operation = MediaOperationState.Running(id, kind)) }
        return id
    }

    /**
     * 更新当前操作进度；过期操作的进度会被忽略。
     * @param id 操作编号
     * @param percent 当前进度，范围限制为 0 到 100
     */
    fun updateProgress(id: Long, percent: Int) {
        updateState { state ->
            val current = state.operation as? MediaOperationState.Running
            if (current?.id == id) state.copy(operation = current.copy(progress = percent.coerceIn(0, 100))) else state
        }
    }

    /**
     * 发布一次性结果；传入操作编号时，同时结束对应的进行中操作。
     * @param result 媒体结果
     * @param operationId 关联的操作编号，可为空
     */
    fun publish(result: MediaResult, operationId: Long? = null) {
        val resultId = ids.incrementAndGet()
        updateState {
            it.copy(
                operation = if (
                    operationId != null &&
                    (it.operation as? MediaOperationState.Running)?.id == operationId
                ) {
                    MediaOperationState.Completed(operationId)
                } else {
                    it.operation
                },
                pendingResults = it.pendingResults + MediaResultEvent(resultId, result),
            )
        }
    }

    /**
     * 将当前操作标记为失败。
     * @param id 操作编号
     * @param message 可展示的失败信息
     */
    fun fail(id: Long, message: String?) {
        updateState { state ->
            if ((state.operation as? MediaOperationState.Running)?.id == id) {
                state.copy(operation = MediaOperationState.Failed(id, message))
            } else {
                state
            }
        }
    }

    /**
     * 取消当前操作并恢复空闲状态。
     * @param id 要取消的操作编号
     */
    fun cancel(id: Long) {
        updateState { state ->
            val current = state.operation
            if (current is MediaOperationState.Running && current.id == id) state.copy(operation = MediaOperationState.Idle) else state
        }
    }

    /**
     * 按事件编号移除已处理的结果。
     * @param id 已消费的结果事件编号
     */
    fun consumeResult(id: Long) {
        updateState { state -> state.copy(pendingResults = state.pendingResults.filterNot { it.id == id }) }
    }
}
