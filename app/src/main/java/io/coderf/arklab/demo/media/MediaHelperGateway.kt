package io.coderf.arklab.demo.media

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.lifecycle.LifecycleOwner
import io.coderf.arklab.base.gateway.MediaGateway
import io.coderf.arklab.base.gateway.MediaResultCallback
import io.coderf.arklab.base.gateway.media.GatewayImageCompressOptions
import io.coderf.arklab.base.gateway.media.GatewayVideoCompressOptions
import io.coderf.arklab.base.gateway.media.GatewayVideoPreset
import io.coderf.arklab.gallery.PreviewPhotoDialog
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.bean.MediaResult
import io.coderf.arklab.media.compress.image.ImageCompressOptions
import io.coderf.arklab.media.compress.image.ImageOutputFormat
import io.coderf.arklab.media.compress.video.VideoCompressOptions
import io.coderf.arklab.media.compress.video.VideoExportPreset
import io.coderf.arklab.media.dialog.OpenImageDialog
import io.coderf.arklab.media.dialog.OpenShootDialog
import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * Demo 组装层：将框架 [MediaHelper] 适配为 case 侧 [MediaGateway]。
 * core-media 不依赖 :base / userapi。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @param host 弹 Dialog / Preview 的窗口（一般为 ComponentActivity）
 * @param mediaHelper 注册 Activity Result 的 Helper（Activity 或 Fragment 作用域）
 * @param lifecycleOwner 观察 [MediaResult] 的生命周期（Fragment 场景应传 Fragment）
 * @updated 2026/12/7 Activity/Fragment 双作用域 + pickVideos / compressMedia
 */
class MediaHelperGateway(
    private val host: ComponentActivity,
    private val mediaHelper: MediaHelper,
    private val lifecycleOwner: LifecycleOwner = host,
) : MediaGateway {

    @Volatile
    private var pickCallback: MediaResultCallback? = null

    @Volatile
    private var expectedPickType: MediaTypeEnum? = null

    @Volatile
    private var compressCallback: MediaResultCallback? = null

    init {
        io.coderf.arklab.media.MediaUiStateBinder.bindResults(lifecycleOwner, mediaHelper) { result ->
            when (result) {
                is MediaResult.Pick -> {
                    val expected = expectedPickType ?: return@bindResults
                    val bean = result.mediaBean
                    if (bean.mediaType == expected) {
                        pickCallback?.onResult(bean.mediaList.orEmpty())
                        pickCallback = null
                        expectedPickType = null
                    }
                }
                is MediaResult.Compress -> {
                    when (result.mediaBean.mediaType) {
                        MediaTypeEnum.IMAGE,
                        MediaTypeEnum.VIDEO,
                        MediaTypeEnum.IMAGE_AND_VIDEO,
                        -> {
                            compressCallback?.onResult(result.mediaBean.mediaList.orEmpty())
                            compressCallback = null
                        }
                        else -> Unit
                    }
                }
                else -> Unit
            }
        }
    }

    override fun pickImages(maxCount: Int, onResult: MediaResultCallback) {
        pickCallback = onResult
        expectedPickType = MediaTypeEnum.IMAGE
        mediaHelper.getMediaBuilder().setImageMaxSelectedCount(maxCount)
        OpenImageDialog(host)
            .setMediaType(OpenImageDialog.CAMERA_ALBUM)
            .setOnOpenImageClickListener(mediaHelper)
            .builder()
            .show()
    }

    override fun pickVideos(maxCount: Int, onResult: MediaResultCallback) {
        pickCallback = onResult
        expectedPickType = MediaTypeEnum.VIDEO
        mediaHelper.getMediaBuilder().setVideoMaxSelectedCount(maxCount)
        OpenShootDialog(host)
            .setMediaType(OpenShootDialog.CAMERA_ALBUM)
            .setOnOpenVideoClickListener(mediaHelper)
            .builder()
            .show()
    }

    override fun compressImages(
        uris: List<Uri>,
        options: GatewayImageCompressOptions,
        onResult: MediaResultCallback,
    ) {
        compressCallback = onResult
        mediaHelper.startCompressImage(uris, options.toMediaOptions())
    }

    override fun compressVideos(
        uris: List<Uri>,
        options: GatewayVideoCompressOptions,
        onResult: MediaResultCallback,
    ) {
        compressCallback = onResult
        mediaHelper.startCompressVideo(uris, options.toMediaOptions())
    }

    override fun compressMedia(uris: List<Uri>, onResult: MediaResultCallback) {
        compressCallback = onResult
        mediaHelper.startCompressMedia(uris)
    }

    override fun previewImages(uris: List<Uri>, startIndex: Int) {
        if (uris.isEmpty()) {
            return
        }
        val safeIndex = startIndex.coerceIn(0, uris.lastIndex)
        PreviewPhotoDialog(host)
            .createUriImageInfo(uris)
            .currentPosition(safeIndex)
            .show()
    }

    override fun isAvailable(): Boolean = true

    private fun GatewayImageCompressOptions.toMediaOptions(): ImageCompressOptions {
        val format = when (format?.lowercase()) {
            "jpeg", "jpg" -> ImageOutputFormat.JPEG
            else -> ImageOutputFormat.WEBP
        }
        return ImageCompressOptions(
            maxLongSide = maxLongSide ?: 1920,
            targetSizeKb = targetSizeKb ?: 200,
            skipUnderKb = skipUnderKb ?: 200,
            format = format,
            quality = quality ?: 80,
        )
    }

    private fun GatewayVideoCompressOptions.toMediaOptions(): VideoCompressOptions {
        val mediaPreset = when (preset) {
            GatewayVideoPreset.LOW -> VideoExportPreset.LOW
            GatewayVideoPreset.MEDIUM -> VideoExportPreset.MEDIUM
            GatewayVideoPreset.HIGH -> VideoExportPreset.HIGH
        }
        return VideoCompressOptions(
            preset = mediaPreset,
            maxLongSide = maxLongSide,
            skipUnderKb = skipUnderKb ?: 0,
            timeoutMs = timeoutMs ?: 0L,
            preferHevc = preferHevc ?: true,
        )
    }
}
