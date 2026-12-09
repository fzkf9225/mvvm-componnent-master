package io.coderf.arklab.media.helper

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * Photo Picker 多选合约。
 *
 * 注册时用平台允许的较大上限；真正可选张数在 [createIntent] 里按
 * [maxItemsProvider] 写入 [MediaStore.EXTRA_PICK_IMAGES_MAX]（一般为剩余名额），
 * 避免 ON_CREATE 时把上限写死、后续 [MediaBuilder] 改 max / 已选数量无法生效。
 *
 * @param maxItemsProvider 本次打开允许选择的最大数量（至少会落到 2；剩 1 张应由单选合约打开）
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2025/8/7 15:16
 * @updated 2026/12/8 14:15
 */
class OpenPickMultipleMediaSelector(
    private val maxItemsProvider: () -> Int,
) : ActivityResultContracts.PickMultipleVisualMedia(platformPickMaxItems()) {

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
        val intent = super.createIntent(context, input)
        val platformMax = platformPickMaxItems()
        val max = maxItemsProvider().coerceIn(2, platformMax)
        intent.putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, max)
        return intent
    }

    companion object {
        /**
         * 注册合约用的平台上限。API 33+ 读系统 [MediaStore.getPickImagesMaxLimit]；
         * 更低版本用 100（与常见 Photo Picker 上限一致）。
         */
        @JvmStatic
        fun platformPickMaxItems(): Int {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                MediaStore.getPickImagesMaxLimit()
            } else {
                100
            }
        }
    }
}
