package io.coderf.arklab.media.callback

import android.net.Uri
import androidx.activity.result.ActivityResultCallback
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.bean.MediaBean
import io.coderf.arklab.media.enums.MediaTypeEnum
import io.coderf.arklab.media.helper.OpenPickMediaSelector
import io.coderf.arklab.media.helper.OpenSingleSelector
import io.coderf.arklab.media.utils.LogUtil

/**
 * 传统单选 [OpenSingleSelector] 回调（合约输出为 [Uri]）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/11/20 15:00
 * @updated 2026/12/1
 */
class SingleSelectorCallBack(
    private val singleSelector: OpenSingleSelector?,
    private val mediaHelper: MediaHelper?,
) : ActivityResultCallback<Uri> {

    override fun onActivityResult(result: Uri) {
        handleResult(result)
    }

    private fun handleResult(result: Uri?) {
        val helper = mediaHelper ?: return
        LogUtil.logger(MediaHelper.TAG, "单选回调：$result")
        if (result == null || result == Uri.EMPTY) {
            helper.postPickResult(MediaBean(emptyList(), getMediaType()))
            return
        }
        when (getMediaType()) {
            MediaTypeEnum.IMAGE ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.IMAGE))
            MediaTypeEnum.VIDEO ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.VIDEO))
            MediaTypeEnum.AUDIO ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.AUDIO))
            MediaTypeEnum.FILE ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.FILE))
            MediaTypeEnum.IMAGE_AND_VIDEO ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.IMAGE_AND_VIDEO))
            else -> { /* no-op */ }
        }
    }

    fun getMediaType(): MediaTypeEnum {
        val singleType = singleSelector?.getMediaType()
        if (singleType != null) {
            return singleType
        }
        return MediaTypeEnum.IMAGE_AND_VIDEO
    }
}

/**
 * Photo Picker 单选 [OpenPickMediaSelector] 回调（合约输出为 [Uri]?）。
 */
class PickSingleSelectorCallBack(
    private val pickMediaSelector: OpenPickMediaSelector?,
    private val mediaHelper: MediaHelper?,
) : ActivityResultCallback<Uri?> {

    override fun onActivityResult(result: Uri?) {
        val helper = mediaHelper ?: return
        LogUtil.logger(MediaHelper.TAG, "单选回调：$result")
        if (result == null) {
            helper.postPickResult(MediaBean(emptyList(), getMediaType()))
            return
        }
        when (getMediaType()) {
            MediaTypeEnum.IMAGE ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.IMAGE))
            MediaTypeEnum.VIDEO ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.VIDEO))
            MediaTypeEnum.AUDIO ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.AUDIO))
            MediaTypeEnum.FILE ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.FILE))
            MediaTypeEnum.IMAGE_AND_VIDEO ->
                helper.postPickResult(MediaBean(listOf(result), MediaTypeEnum.IMAGE_AND_VIDEO))
            else -> { /* no-op */ }
        }
    }

    fun getMediaType(): MediaTypeEnum {
        return pickMediaSelector?.getMediaType() ?: MediaTypeEnum.IMAGE_AND_VIDEO
    }
}