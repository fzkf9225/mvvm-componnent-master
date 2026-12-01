package io.coderf.arklab.media.callback

import android.net.Uri
import androidx.activity.result.ActivityResultCallback
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.R
import io.coderf.arklab.media.bean.MediaBean
import io.coderf.arklab.media.enums.MediaTypeEnum
import io.coderf.arklab.media.helper.OpenMultiSelector
import io.coderf.arklab.media.helper.OpenPickMultipleMediaSelector
import io.coderf.arklab.media.utils.LogUtil

/**
 * MultiSelectorCallBack 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/11/20 15:00
 * @updated 2026/12/1
 */
class MultiSelectorCallBack : ActivityResultCallback<List<Uri>> {
    private val mediaHelper: MediaHelper?
    private var multiSelector: OpenMultiSelector?
    private var pickMultipleMediaSelector: OpenPickMultipleMediaSelector?

    constructor(mediaHelper: MediaHelper?, multiSelector: OpenMultiSelector?) {
        this.mediaHelper = mediaHelper
        this.multiSelector = multiSelector
        this.pickMultipleMediaSelector = null
    }

    constructor(mediaHelper: MediaHelper?, pickMultipleMediaSelector: OpenPickMultipleMediaSelector?) {
        this.mediaHelper = mediaHelper
        this.pickMultipleMediaSelector = pickMultipleMediaSelector
        this.multiSelector = null
    }

    override fun onActivityResult(result: List<Uri>) {
        val helper = mediaHelper ?: return
        val uris = result as List<Uri>?
        LogUtil.logger(MediaHelper.TAG, "多选回调：$uris")
        if (uris.isNullOrEmpty()) {
            helper.postPickResult(MediaBean(emptyList(), getMediaType()))
            return
        }
        val builder = helper.getMediaBuilder()
        when (getMediaType()) {
            MediaTypeEnum.IMAGE -> {
                builder.getImageSelectedListener()?.let { listener ->
                    if (uris.size > builder.getImageMaxSelectedCount() - listener.onSelectedCount()) {
                        helper.getUIController().showToast(
                            builder.getContext().getString(
                                R.string.media_can_select_more_images,
                                builder.getImageMaxSelectedCount() - listener.onSelectedCount()
                            )
                        )
                        return
                    }
                }
                helper.postPickResult(MediaBean(uris, MediaTypeEnum.IMAGE))
            }
            MediaTypeEnum.VIDEO -> {
                builder.getVideoSelectedListener()?.let { listener ->
                    if (uris.size > builder.getVideoMaxSelectedCount() - listener.onSelectedCount()) {
                        helper.getUIController().showToast(
                            builder.getContext().getString(
                                R.string.media_can_select_more_videos,
                                builder.getVideoMaxSelectedCount() - listener.onSelectedCount()
                            )
                        )
                        return
                    }
                }
                helper.postPickResult(MediaBean(uris, MediaTypeEnum.VIDEO))
            }
            MediaTypeEnum.AUDIO -> {
                builder.getAudioSelectedListener()?.let { listener ->
                    if (uris.size > builder.getAudioMaxSelectedCount() - listener.onSelectedCount()) {
                        helper.getUIController().showToast(
                            builder.getContext().getString(
                                R.string.media_can_select_more_audios,
                                builder.getAudioMaxSelectedCount() - listener.onSelectedCount()
                            )
                        )
                        return
                    }
                }
                helper.postPickResult(MediaBean(uris, MediaTypeEnum.AUDIO))
            }
            MediaTypeEnum.FILE -> {
                builder.getFileSelectedListener()?.let { listener ->
                    if (uris.size > builder.getFileMaxSelectedCount() - listener.onSelectedCount()) {
                        helper.getUIController().showToast(
                            builder.getContext().getString(
                                R.string.media_can_select_more_files,
                                builder.getFileMaxSelectedCount() - listener.onSelectedCount()
                            )
                        )
                        return
                    }
                }
                helper.postPickResult(MediaBean(uris, MediaTypeEnum.FILE))
            }
            MediaTypeEnum.IMAGE_AND_VIDEO -> {
                builder.getImageAndVideoSelectedListener()?.let { listener ->
                    if (uris.size > builder.getMediaMaxSelectedCount() - listener.onSelectedCount()) {
                        helper.getUIController().showToast(
                            builder.getContext().getString(
                                R.string.media_can_select_more_media,
                                builder.getMediaMaxSelectedCount() - listener.onSelectedCount()
                            )
                        )
                        return
                    }
                }
                helper.postPickResult(MediaBean(uris, MediaTypeEnum.IMAGE_AND_VIDEO))
            }
            else -> { /* no-op */ }
        }
    }

    fun getMediaType(): MediaTypeEnum {
        val multiType = multiSelector?.getMediaType()
        if (multiType != null) {
            return multiType
        }
        val pickType = pickMultipleMediaSelector?.getMediaType()
        if (pickType != null) {
            return pickType
        }
        return MediaTypeEnum.IMAGE_AND_VIDEO
    }
}