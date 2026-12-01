package io.coderf.arklab.media.enums

import android.content.Context
import android.net.Uri
import io.coderf.arklab.media.utils.MediaUtil

/**
 * 媒体类型
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/9/2
 * @updated 2026/12/1
 */
enum class MediaTypeEnum(
    private val mediaType: Int,
) {
    /** 图片 */
    IMAGE(1),

    /** 视频 */
    VIDEO(2),

    /** 音频 */
    AUDIO(3),

    /** 文件、包含所有可选类型的文件，具体那些可选会根据系统 api 有一定的区别 */
    FILE(0),

    /** 未知类型 */
    OTHER(4),

    /** 图片和视频混合一起的 */
    IMAGE_AND_VIDEO(5);

    fun getMediaType(): Int = mediaType

    companion object {
        /**
         * 根据文件类型、文件地址获取文件类型
         *
         * @param context 上下文
         * @param uri uri 地址
         * @return 文件类型枚举
         */
        @JvmStatic
        fun getMediaType(context: Context?, uri: Uri?): MediaTypeEnum? {
            if (uri == null) {
                return null
            }
            if (context?.contentResolver == null) {
                return null
            }
            val type = context.contentResolver.getType(uri)
            return when {
                MediaUtil.isImageType(type) -> IMAGE
                MediaUtil.isVideoType(type) -> VIDEO
                MediaUtil.isAudioType(type) -> AUDIO
                else -> FILE
            }
        }

        @JvmStatic
        fun getMediaType(type: Int?): MediaTypeEnum {
            if (type == null) {
                return OTHER
            }
            for (value in entries) {
                if (value.mediaType == type) {
                    return value
                }
            }
            return OTHER
        }
    }
}
