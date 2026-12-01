package io.coderf.arklab.media.bean

import android.net.Uri
import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * 一次选择/压缩/水印的结果载体，经 [MediaResult] 统一分发。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2021/2/5 15:48
 * @updated 2026/12/1
 */
class MediaBean @JvmOverloads constructor(
    /** 选中或处理后的 Uri 列表 */
    var mediaList: List<Uri>? = null,
    /** 媒体类型，见 [MediaTypeEnum] */
    var mediaType: MediaTypeEnum? = null,
)
