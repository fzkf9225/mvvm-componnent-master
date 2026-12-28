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
 * @updated 2026/12/7
 */
class MediaBean @JvmOverloads constructor(
    /** 选中或处理后的 Uri 列表 */
    var mediaList: List<Uri>? = null,
    /** 媒体类型，见 [MediaTypeEnum] */
    var mediaType: MediaTypeEnum? = null,
    /**
     * 半屏选图「原图」开关，默认关。
     * 半屏未勾选原图且开启半屏压缩时，由 [io.coderf.arklab.media.MediaHelper] 先压缩再发 [io.coderf.arklab.media.bean.MediaResult.Compress]；
     * 勾选原图，或关闭半屏压缩时走 [io.coderf.arklab.media.bean.MediaResult.Pick]（勾选原图时本字段为 true，宿主勿再压）。
     */
    var sendOriginal: Boolean = false,
    /** 半屏选图「发送后合并展示」开关，默认关。宿主自行决定是否堆叠展示 */
    var mergeDisplay: Boolean = false,
)
