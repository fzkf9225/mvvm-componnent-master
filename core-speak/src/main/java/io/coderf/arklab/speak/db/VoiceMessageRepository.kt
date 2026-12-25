package io.coderf.arklab.speak.db

import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.db.bean.RoomPagingQuery
import io.coderf.arklab.core.db.RoomPagingRepository
import io.coderf.arklab.speak.file.VoiceFileStore
import io.coderf.arklab.speak.model.VoiceRecordResult
import kotlinx.coroutines.flow.Flow

/**
 * 语音元数据分页仓库（协程 [RoomPagingRepository]）。
 *
 * 列表翻页走默认 [fetchPage]；业务扩展方法（录音入库 / 删文件）仍经 `execute`。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2026/11/25 13:42
 * @updated 2026/12/4
 */
class VoiceMessageRepository(
    dao: VoiceMessageDao,
    private val fileStore: VoiceFileStore
) : RoomPagingRepository<VoiceMessage, RoomPagingQuery, VoiceMessageDao>(dao) {

    init {
        requireNotNull(fileStore) { "VoiceMessageRepository fileStore must not be null" }
    }

    /**
     * 根据录音结果插入一条元数据。
     */
    fun insertRecord(result: VoiceRecordResult): Flow<RequestResult<Unit>> {
        requireNotNull(result) { "insertRecord result must not be null" }
        val entity = VoiceMessage().apply {
            id = result.id
            filePath = result.filePath
            durationMs = result.durationMs
            sizeBytes = result.sizeBytes
            userId = result.userId
            createdAt = System.currentTimeMillis()
        }
        return insert(entity)
    }

    /**
     * 加载全部（最新在前）。
     */
    fun loadAllNewestFirst(): Flow<RequestResult<List<VoiceMessage>>> =
        execute { getRoomDao().loadAllNewestFirst() }

    /**
     * 删除消息：先 [VoiceFileStore.delete]，再删库行。
     */
    fun deleteMessage(message: VoiceMessage): Flow<RequestResult<Unit>> =
        execute {
            fileStore.delete(message.filePath)
            getRoomDao().deleteSuspend(message)
        }
}
