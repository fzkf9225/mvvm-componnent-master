package io.coderf.arklab.media.sheet.model

import android.net.Uri

/**
 * 半屏网格里的一条媒体。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 8:50
 */
data class AlbumMedia(
    /** MediaStore _ID */
    val id: Long,
    /** 内容 Uri */
    val uri: Uri,
    /** MIME */
    val mime: String,
    /** 排序用时间戳（秒）。取 DATE_MODIFIED 与 DATE_TAKEN 中较新的值，越大越靠前 */
    val dateAdded: Long,
    /** 视频时长，图片为 0 */
    val durationMs: Long,
    /** 是否视频 */
    val video: Boolean,
    /** 文件字节数，用于原图总大小 */
    val sizeBytes: Long = 0L,
)