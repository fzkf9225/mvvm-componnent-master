package io.coderf.arklab.demo.viewmodel

import android.app.Application
import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.bean.RoomPagingQuery
import io.coderf.arklab.core.db.RoomFlowPagingViewModel
import io.coderf.arklab.speak.db.VoiceDatabase
import io.coderf.arklab.speak.db.VoiceMessage
import io.coderf.arklab.speak.db.VoiceMessageRepository
import io.coderf.arklab.speak.file.DefaultVoiceFileStore
import io.coderf.arklab.speak.model.VoiceRecordResult
import javax.inject.Inject

/**
 * core-speak Demo：Room + Paging3（[RoomFlowPagingViewModel] / [VoiceMessageRepository]）。
 *
 * 接入形态对齐 [DemoFlowPagingViewModel]：VM 写 [createPagingQuery]；
 * 列表翻页走默认 fetchPage；录音入库 / 删除走 [launchRequest]。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2026/11/25 14:05
 * @updated 2026/12/4
 */
@HiltViewModel
class SpeakDemoViewModel @Inject constructor(
    application: Application
) : RoomFlowPagingViewModel<VoiceMessage, RoomPagingQuery>(
    application,
    VoiceMessageRepository(
        VoiceDatabase.getInstance(application).voiceMessageDao(),
        DefaultVoiceFileStore(application)
    )
) {

    /** 业务扩展在 [VoiceMessageRepository]；与构造传入为同一实例。 */
    private val voiceRepository: VoiceMessageRepository
        get() = pagingRepository as VoiceMessageRepository

    override fun createPagingQuery(): RoomPagingQuery {
        return RoomPagingQuery().apply { orderBy = "createdAt" }
    }

    /** 发送成功后入库并刷新分页。 */
    fun saveSend(result: VoiceRecordResult, onDone: (() -> Unit)? = null) {
        launchRequest(RequestOptions.silent()) {
            voiceRepository.insertRecord(result).collectRequest(
                onSuccess = {
                    refreshData()
                    onDone?.invoke()
                },
                onError = { onDone?.invoke() }
            )
        }
    }

    fun delete(message: VoiceMessage, onResult: ((RequestResult<Unit>) -> Unit)? = null) {
        launchRequest(RequestOptions.silent()) {
            voiceRepository.deleteMessage(message).collectRequest(
                onSuccess = {
                    refreshData()
                    onResult?.invoke(RequestResult.Success(Unit))
                },
                onError = { error -> onResult?.invoke(RequestResult.Error(error)) }
            )
        }
    }
}
