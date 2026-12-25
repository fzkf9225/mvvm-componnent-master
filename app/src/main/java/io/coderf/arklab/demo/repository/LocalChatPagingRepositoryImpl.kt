package io.coderf.arklab.demo.repository

import io.coderf.arklab.core.db.bean.RoomPagingQuery
import io.coderf.arklab.core.db.RoomPagingRepository
import io.coderf.arklab.demo.bean.LocalChatMessage
import io.coderf.arklab.demo.database.LocalChatMessageDao

/**
 * Demo：本地聊天消息分页仓库（协程栈 [RoomPagingRepository]）。
 * 列表翻页走默认 [RoomPagingRepository.fetchPage]。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/4
 */
class LocalChatPagingRepositoryImpl(
    roomDao: LocalChatMessageDao
) : RoomPagingRepository<LocalChatMessage, RoomPagingQuery, LocalChatMessageDao>(roomDao)
