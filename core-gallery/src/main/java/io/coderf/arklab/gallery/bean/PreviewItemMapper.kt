package io.coderf.arklab.gallery.bean

import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.enums.AttachmentTypeEnum
import io.coderf.arklab.core.utils.FileUtil

/**
 * 将业务附件映射为预览条目。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 11:30
 */
object PreviewItemMapper {

    /** 单个附件转预览条目 */
    @JvmStatic
    fun from(attachment: AttachmentBean): PreviewItem {
        val type = attachment.fileType?.takeIf { it.isNotBlank() }
            ?: AttachmentTypeEnum.IMAGE.typeValue
        return PreviewItem(
            path = attachment.path.orEmpty(),
            thumbnail = attachment.thumbnailPath,
            type = type,
            fileName = attachment.fileName?.takeIf { it.isNotBlank() }
                ?: FileUtil.getFileName(attachment.path),
            liveInfo = attachment.liveInfo,
            createTime = attachment.createTime,
            latitude = attachment.latitude,
            longitude = attachment.longitude,
            extra = attachment,
        )
    }

    /** 附件列表转预览条目；null 返回空列表 */
    @JvmStatic
    fun from(attachments: List<AttachmentBean>?): List<PreviewItem> {
        if (attachments.isNullOrEmpty()) {
            return emptyList()
        }
        return attachments.mapNotNull { item -> item?.let { from(it) } }
    }

    /** 路径列表转图片预览条目 */
    @JvmStatic
    fun fromPaths(paths: List<String>?): List<PreviewItem> {
        if (paths.isNullOrEmpty()) {
            return emptyList()
        }
        return paths.map { path ->
            PreviewItem(
                path = path,
                type = AttachmentTypeEnum.IMAGE.typeValue,
                fileName = FileUtil.getFileName(path),
            )
        }
    }
}
