package io.coderf.arklab.media.bean

import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * 媒体操作唯一结果模型：选择 / 压缩 / 水印。
 *
 * 作为 [io.coderf.arklab.media.state.MediaUiState.pendingResults] 中的一次性结果事件发布，
 * 由宿主在 Lifecycle STARTED 时收集并消费。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/1
 */
sealed class MediaResult(open val mediaBean: MediaBean) {

    /** 选择、拍照、拍摄、文件选择等 */
    data class Pick(override val mediaBean: MediaBean) : MediaResult(mediaBean)

    /** 压缩结果 */
    data class Compress(override val mediaBean: MediaBean) : MediaResult(mediaBean)

    /** 水印结果 */
    data class WaterMark(override val mediaBean: MediaBean) : MediaResult(mediaBean)

    val mediaType: MediaTypeEnum
        get() = mediaBean.mediaType ?: MediaTypeEnum.OTHER

    val isEmpty: Boolean
        get() = mediaBean.mediaList.isNullOrEmpty()
}
