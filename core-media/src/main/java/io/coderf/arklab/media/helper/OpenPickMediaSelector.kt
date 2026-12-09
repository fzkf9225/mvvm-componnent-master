package io.coderf.arklab.media.helper

import android.content.Context
import android.content.Intent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * Photo Picker 单选合约。
 *
 * 每种媒体入口各自持有实例，避免图/视频/混合共用一个合约时 request 被覆盖。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2025/8/7 15:16
 * @updated 2026/12/8 14:15
 */
class OpenPickMediaSelector : ActivityResultContracts.PickVisualMedia() {

    private var pickVisualMediaRequest: PickVisualMediaRequest? = null

    fun getPickVisualMediaRequest(): PickVisualMediaRequest? = pickVisualMediaRequest

    fun getPickVisualMediaType(): ActivityResultContracts.PickVisualMedia.VisualMediaType? {
        return pickVisualMediaRequest?.mediaType
    }

    fun getMediaType(): MediaTypeEnum {
        val mediaType = pickVisualMediaRequest?.mediaType ?: return MediaTypeEnum.IMAGE_AND_VIDEO
        return when (mediaType) {
            is ActivityResultContracts.PickVisualMedia.SingleMimeType -> {
                val mime = mediaType.mimeType.lowercase()
                when {
                    mime.startsWith("image/") -> MediaTypeEnum.IMAGE
                    mime.startsWith("video/") -> MediaTypeEnum.VIDEO
                    else -> MediaTypeEnum.IMAGE_AND_VIDEO
                }
            }
            ActivityResultContracts.PickVisualMedia.ImageOnly -> MediaTypeEnum.IMAGE
            ActivityResultContracts.PickVisualMedia.VideoOnly -> MediaTypeEnum.VIDEO
            else -> MediaTypeEnum.IMAGE_AND_VIDEO
        }
    }

    override fun createIntent(context: Context, input: PickVisualMediaRequest): Intent {
        pickVisualMediaRequest = input
        return super.createIntent(context, input)
    }
}
