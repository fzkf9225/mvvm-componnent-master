package io.coderf.arklab.media.sheet

import android.net.Uri

/**
 * 半屏相册点发送后的结果。关闭或点遮罩不会产生结果。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 8:45
 */
data class AlbumSheetResult(
    /** 按选择顺序排列的 Uri */
    val uris: List<Uri>,
    /** 「原图」开关 */
    val original: Boolean,
    /** 「发送后合并展示」开关，仅选择不少于 3 张时可为 true */
    val mergeDisplay: Boolean,
)