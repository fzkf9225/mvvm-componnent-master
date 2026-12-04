package io.coderf.arklab.demo.repository

import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.repository.AttachmentRepositoryImpl
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.bean.RoomPagingQuery
import io.coderf.arklab.core.db.RoomPagingRepository
import io.coderf.arklab.demo.bean.Person
import io.coderf.arklab.demo.bean.PersonEditModel
import io.coderf.arklab.demo.database.PersonDao
import kotlinx.coroutines.flow.Flow

/**
 * Demo：人员表分页仓库（协程栈 [RoomPagingRepository]），可联合保存附件。
 *
 * 列表翻页走默认 [fetchPage]；Loading / 错误 UI 由 ViewModel `launchRequest` 处理。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @updated 2026/12/4
 */
class RoomPagingRepositoryImpl : RoomPagingRepository<Person, RoomPagingQuery, PersonDao> {

    private var attachmentRepositoryImpl: AttachmentRepositoryImpl? = null

    constructor(
        roomDao: PersonDao,
        attachmentRepositoryImpl: AttachmentRepositoryImpl
    ) : super(roomDao) {
        this.attachmentRepositoryImpl = attachmentRepositoryImpl
    }

    constructor(roomDao: PersonDao) : super(roomDao)

    /**
     * 保存/更新人员，并用最新附件列表替换旧 ID 集合后回写到 Person。
     */
    fun saveOrUpdateInfo(
        person: Person,
        images: List<AttachmentBean>? = null,
        videos: List<AttachmentBean>? = null,
        media: List<AttachmentBean>? = null,
        files: List<AttachmentBean>? = null
    ): Flow<RequestResult<Unit>> {
        return execute(timeoutSeconds = 30) {
            val attachmentRepo = attachmentRepositoryImpl
            if (attachmentRepo != null) {
                person.imageIds = attachmentRepo.replaceByMobileIds(images, person.imageIds)
                person.videoIds = attachmentRepo.replaceByMobileIds(videos, person.videoIds)
                person.mediaIds = attachmentRepo.replaceByMobileIds(media, person.mediaIds)
                person.fileIds = attachmentRepo.replaceByMobileIds(files, person.fileIds)
            }
            getRoomDao().upsertSuspend(person)
        }
    }

    /**
     * 按主键加载人员及其关联的多类型附件，供编辑页回显。
     */
    fun loadEditModel(personId: String): Flow<RequestResult<PersonEditModel>> {
        return execute {
            val person = getRoomDao().findInfoByIdSuspend(personId)
            val attachmentRepo = attachmentRepositoryImpl
            PersonEditModel(
                person = person,
                images = attachmentRepo?.queryListByMobileIds(person.imageIds).orEmpty(),
                videos = attachmentRepo?.queryListByMobileIds(person.videoIds).orEmpty(),
                media = attachmentRepo?.queryListByMobileIds(person.mediaIds).orEmpty(),
                files = attachmentRepo?.queryListByMobileIds(person.fileIds).orEmpty()
            )
        }
    }
}
