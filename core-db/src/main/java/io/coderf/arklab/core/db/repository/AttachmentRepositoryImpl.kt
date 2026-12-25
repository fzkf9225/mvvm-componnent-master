package io.coderf.arklab.core.db.repository

import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.core.db.dao.AttachmentDao

/**
 * 附件表协程辅助：按 mobileId 查询，以及用最新列表替换业务侧旧 ID 集合。
 *
 * 只维护附件表记录，不访问本地文件；文件已被系统删除时仍可从记录中移除。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/25 16:20
 */
class AttachmentRepositoryImpl(
    /** 附件表 Dao */
    private val dao: AttachmentDao
) {

    /**
     * 按逗号拼接的 mobileId 查询附件；空白则返回空列表。
     *
     * @param ids mobileId 逗号串，可空
     * @return 查到的附件，顺序以数据库结果为准
     */
    suspend fun queryListByMobileIds(ids: String?): List<AttachmentBean> =
        if (ids.isNullOrBlank()) emptyList() else dao.queryByMobileIds(parseMobileIds(ids))

    /**
     * 用 [items] 替换 [oldIds] 对应的附件，并返回最新 mobileId 逗号串。
     *
     * - [items] 为 `null`：视为本字段不更新，原样返回 [oldIds]
     * - [items] 为空列表：删除 [oldIds] 中的旧记录，返回 `null`
     * - 否则：删除已移除的旧记录，再写入当前列表
     *
     * 不读写本地文件，因此本地文件已不存在时仍能把附件从业务记录中拿掉。
     *
     * @param items 最新附件列表；`null` 表示不改，空列表表示清空
     * @param oldIds 业务侧当前持有的 mobileId 逗号串
     * @return 最新 mobileId 逗号串；清空后为 `null`
     */
    suspend fun replaceByMobileIds(items: List<AttachmentBean>?, oldIds: String?): String? {
        if (items == null) {
            return oldIds
        }
        val previousIds = parseMobileIds(oldIds)
        val newIds = items.map { it.mobileId }.filter { it.isNotBlank() }.distinct()
        val newIdSet = newIds.toSet()
        val removedIds = previousIds.filter { it !in newIdSet }
        if (removedIds.isNotEmpty()) {
            dao.deleteByMobileIds(removedIds)
        }
        if (newIds.isNotEmpty()) {
            dao.deleteByMobileIds(newIds)
        }
        if (items.isNotEmpty()) {
            dao.insertOnly(items)
        }
        return newIds.takeIf { it.isNotEmpty() }?.joinToString(",")
    }

    /** 解析逗号拼接的 mobileId，忽略空白段。 */
    private fun parseMobileIds(ids: String?): List<String> =
        ids?.split(',')?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
}
