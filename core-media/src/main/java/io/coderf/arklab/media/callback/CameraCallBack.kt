package io.coderf.arklab.media.callback

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.result.ActivityResultCallback
import io.coderf.arklab.media.MediaBuilder
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.bean.MediaBean
import io.coderf.arklab.media.enums.MediaTypeEnum
import io.coderf.arklab.media.helper.CaptureMetadataHelper
import io.coderf.arklab.media.helper.TakeCameraUri
import io.coderf.arklab.media.helper.TakeVideoUri
import io.coderf.arklab.media.utils.ExifUtil
import io.coderf.arklab.media.utils.LogUtil
import java.io.FileNotFoundException
import java.io.IOException

/**
 * CameraCallBack 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/11/20 15:00
 * @updated 2026/12/1
 */
class CameraCallBack : ActivityResultCallback<Uri> {
    private val mediaBuilder: MediaBuilder?
    private val mediaHelper: MediaHelper?
    private var takeCameraUri: TakeCameraUri?
    private var takeVideoUri: TakeVideoUri?
    private val captureMetadataHelper: CaptureMetadataHelper?

    constructor(
        mediaBuilder: MediaBuilder?,
        takeCameraUri: TakeCameraUri?,
        captureMetadataHelper: CaptureMetadataHelper?,
        mediaHelper: MediaHelper?,
    ) {
        this.mediaBuilder = mediaBuilder
        this.takeCameraUri = takeCameraUri
        this.captureMetadataHelper = captureMetadataHelper
        this.mediaHelper = mediaHelper
        this.takeVideoUri = null
    }

    constructor(
        mediaBuilder: MediaBuilder?,
        takeVideoUri: TakeVideoUri?,
        mediaHelper: MediaHelper?,
    ) {
        this.mediaBuilder = mediaBuilder
        this.takeVideoUri = takeVideoUri
        this.captureMetadataHelper = null
        this.mediaHelper = mediaHelper
        this.takeCameraUri = null
    }

    override fun onActivityResult(result: Uri) {
        val helper = mediaHelper ?: return
        val builder = mediaBuilder ?: return
        if (result == Uri.EMPTY) {
            notifySelectionCancelled(helper)
            return
        }
        val uri = result
        LogUtil.logger(MediaHelper.TAG, "拍照录像：${getMediaType()}，回调：$uri")
        if (!isFileUriExists(builder, uri)) {
            notifySelectionCancelled(helper)
            return
        }
        when (getMediaType()) {
            MediaTypeEnum.IMAGE -> {
                writeCaptureExifIfEnabled(builder, uri)
                helper.postPickResult(MediaBean(listOf(uri), MediaTypeEnum.IMAGE))
            }
            MediaTypeEnum.VIDEO -> {
                helper.postPickResult(MediaBean(listOf(uri), MediaTypeEnum.VIDEO))
            }
            MediaTypeEnum.IMAGE_AND_VIDEO -> {
                helper.postPickResult(MediaBean(listOf(uri), MediaTypeEnum.IMAGE_AND_VIDEO))
            }
            else -> { /* no-op */ }
        }
    }

    private fun notifySelectionCancelled(helper: MediaHelper) {
        helper.postPickResult(MediaBean(emptyList(), getMediaType()))
    }

    private fun writeCaptureExifIfEnabled(builder: MediaBuilder, uri: Uri) {
        if (!builder.isWriteCaptureExifMetadata() || captureMetadataHelper == null) {
            return
        }
        val metadata = captureMetadataHelper.snapshot()
        val written = ExifUtil.tryWriteCaptureMetadata(builder.getContext(), uri, metadata)
        LogUtil.logger(MediaHelper.TAG, "拍照EXIF写入${if (written) "成功" else "跳过/失败"}：$metadata")
    }

    fun getMediaType(): MediaTypeEnum {
        val cameraType = takeCameraUri?.getMediaType()
        if (cameraType != null) {
            return cameraType
        }
        val videoType = takeVideoUri?.getMediaType()
        if (videoType != null) {
            return videoType
        }
        return MediaTypeEnum.IMAGE_AND_VIDEO
    }

    private fun isFileUriExists(builder: MediaBuilder, uri: Uri): Boolean {
        val contentResolver: ContentResolver = builder.getContext().contentResolver
        var inputStream: java.io.InputStream? = null
        try {
            inputStream = contentResolver.openInputStream(uri)
            if (inputStream != null) {
                inputStream.close()
                return true
            }
        } catch (e: FileNotFoundException) {
            return false
        } catch (e: IOException) {
            e.printStackTrace()
        } finally {
            try {
                inputStream?.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
        return false
    }
}