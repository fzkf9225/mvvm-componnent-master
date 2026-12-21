package io.coderf.arklab.gallery.bean

/**
 * 大图预览条目，与业务 [io.coderf.arklab.common.bean.AttachmentBean] 解耦。
 *
 * @param path      原图或视频地址
 * @param thumbnail 缩略图地址，可空
 * @param type      媒体类型，取值同附件 fileType
 * @param fileName  展示文件名，可空
 * @param liveInfo  实况扩展 JSON，可空
 * @param extra     业务透传数据，可空
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 11:30
 */
data class PreviewItem @JvmOverloads constructor(
    val path: String = "",
    val thumbnail: String? = null,
    val type: String = "image",
    val fileName: String? = null,
    val liveInfo: String? = null,
    val createTime: Long = 0L,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val extra: Any? = null,
) {
    /** 兼容旧 Adapter 对 fileType 的读取 */
    val fileType: String
        get() = type
}
