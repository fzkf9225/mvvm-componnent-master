package io.coderf.arklab.media.helper

import android.content.Context
import android.content.Intent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * Photo Picker 多选合约。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/8/7 15:16
 * @updated 2026/12/1
 */
class OpenPickMultipleMediaSelector(
    maxItems: Int,
) : ActivityResultContracts.PickMultipleVisualMedia(maxItems) {

    private var pickVisualMediaRequest: PickVisualMediaRequest? = null

    fun getPickVisualMediaRequest(): PickVisualMediaRequest? = pickVisualMediaRequest

    fun getPickVisualMediaType(): ActivityResultContracts.PickVisualMedia.VisualMediaType? {
        return pickVisualMediaRequest?.mediaType
    }

    fun getMediaType(): MediaTypeEnum {
        val mediaType = pickVisualMediaRequest?.mediaType ?: return MediaTypeEnum.IMAGE_AND_VIDEO
        return when (mediaType) {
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