package io.coderf.arklab.media.sheet.model

/**
 * 相册桶来源。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 8:45
 */
enum class AlbumBucketKind {
    /** 合成桶：当前筛选下按时间倒序的全部媒体 */
    RECENT,

    /** 合成桶：全部视频 */
    ALL_VIDEO,

    /** MediaStore 的 BUCKET_ID */
    BUCKET,
}
