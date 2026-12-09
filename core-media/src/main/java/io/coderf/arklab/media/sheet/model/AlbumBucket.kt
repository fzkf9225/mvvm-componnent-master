package io.coderf.arklab.media.sheet.model

import android.net.Uri

/**
 * 半屏相册里的一个文件夹。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 8:45
 */
data class AlbumBucket(
    /** 合成桶用固定 id，系统桶用 [bucketId] */
    val id: String,
    /** 系统相册桶 id，合成桶为 null */
    val bucketId: String?,
    /** 展示名称 */
    val name: String,
    /** 条数 */
    val count: Int,
    /** 封面 */
    val coverUri: Uri?,
    /** 桶类型 */
    val kind: AlbumBucketKind,
)