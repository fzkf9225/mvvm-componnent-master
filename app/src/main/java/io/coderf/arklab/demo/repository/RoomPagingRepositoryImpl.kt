package io.coderf.arklab.demo.repository

import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.core.db.repository.AttachmentRepositoryImpl
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.db.bean.RoomPagingQuery
import io.coderf.arklab.core.db.RoomPagingRepository
import io.coderf.arklab.demo.bean.Person
import io.coderf.arklab.demo.bean.PersonEditModel
import io.coderf.arklab.demo.database.PersonDao
import kotlinx.coroutines.flow.Flow

/**
 * Demo：人员表分页仓库（协程栈 [RoomPagingRepository]），可联合保存附件。
 *
 * 列表翻页走默认 [fetchPage]；Loading / 错误 UI 由 ViewModel `launchRequest` 处理。
 * 多步串行示例见 [io.coderf.arklab.demo.viewmodel.VerifyViewModel.save]
 * （`bindAttachments` → `upsertPerson` + `awaitRequest`）。
 *
 * @author fz
 * @version 1.4
 * @since 1.0
 * @updated 2026/12/9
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
     * 用最新附件列表替换旧 ID 集合，并回写到 [person] 的 image/video/media/fileIds。
     * 传入空列表会清空该类附件；`null` 表示该类附件保持原 ID。
     * 与 [upsertPerson] 拆开，便于 ViewModel 用 `await*` 串行编排。
     */
    fun bindAttachments(
        person: Person,
        images: List<AttachmentBean>? = null,
        videos: List<AttachmentBean>? = null,
        media: List<AttachmentBean>? = null,
        files: List<AttachmentBean>? = null
    ): Flow<RequestResult<Person>> {
        return execute(timeoutSeconds = 30) {
            val attachmentRepo = attachmentRepositoryImpl
            if (attachmentRepo != null) {
                person.imageIds = attachmentRepo.replaceByMobileIds(images, person.imageIds)
                person.videoIds = attachmentRepo.replaceByMobileIds(videos, person.videoIds)
                person.mediaIds = attachmentRepo.replaceByMobileIds(media, person.mediaIds)
                person.fileIds = attachmentRepo.replaceByMobileIds(files, person.fileIds)
            }
            person
        }
    }

    /**
     * 持久化人员（upsert）。通常接在 [bindAttachments] 之后。
     */
    fun upsertPerson(person: Person): Flow<RequestResult<Unit>> {
        return execute(timeoutSeconds = 30) {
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
