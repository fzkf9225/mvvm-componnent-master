package io.coderf.arklab.media.helper

import android.app.Activity
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextUtils
import androidx.activity.result.contract.ActivityResultContract
import io.coderf.arklab.media.MediaBuilder
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.enums.MediaTypeEnum
import io.coderf.arklab.media.utils.LogUtil
import io.coderf.arklab.media.utils.MediaUtil
import java.io.File

/**
 * 系统相机录像 ActivityResult 合约。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/4/25 17:23
 * @updated 2026/12/7 取消时清理预创建输出，避免空 MediaStore 行 / 空文件
 */
class TakeVideoUri : ActivityResultContract<MediaTypeEnum, Uri> {

    private var uri: Uri? = null
    private var outputFile: File? = null
    private var appContext: Context? = null
    private val mediaBuilder: MediaBuilder
    private var durationLimit: Int = 30
    private var mediaType: MediaTypeEnum? = null

    constructor(mediaBuilder: MediaBuilder) {
        this.mediaBuilder = mediaBuilder
    }

    constructor(mediaBuilder: MediaBuilder, durationLimit: Int) {
        this.mediaBuilder = mediaBuilder
        this.durationLimit = durationLimit
    }

    fun getMediaType(): MediaTypeEnum? = mediaType

    override fun createIntent(context: Context, input: MediaTypeEnum): Intent {
        mediaType = input
        appContext = context.applicationContext
        outputFile = null
        val mimeType = mediaBuilder.getCaptureVideoMimeType()
        val fileName = mediaBuilder.buildCaptureVideoFileName()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (mediaBuilder.isSavePublicPath()) {
                val values = ContentValues()
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (TextUtils.isEmpty(mediaBuilder.getVideoSubPath())) {
                    values.put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_MOVIES + File.separator +
                                MediaUtil.getDefaultBasePath(context) + File.separator + "video",
                    )
                } else {
                    values.put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_MOVIES + File.separator + mediaBuilder.getVideoSubPath(),
                    )
                }
                uri = context.contentResolver.insert(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    values
                )
            } else {
                val file = File(mediaBuilder.getVideoOutPutPath() + File.separator + fileName)
                val parent = file.parentFile
                if (parent != null && !parent.exists()) {
                    parent.mkdirs()
                }
                outputFile = file
                uri = mediaBuilder.fileProviderUri(file)
            }
        } else {
            val file = File(mediaBuilder.getVideoOutPutPath() + File.separator + fileName)
            val parent = file.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            outputFile = file
            uri = mediaBuilder.fileProviderUri(file)
        }
        val outputUri = uri
        return Intent(MediaStore.ACTION_VIDEO_CAPTURE)
            .putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 1)
            .putExtra(MediaStore.EXTRA_DURATION_LIMIT, durationLimit)
            .apply {
                if (outputUri != null) {
                    putExtra(MediaStore.EXTRA_OUTPUT, outputUri)
                }
            }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri {
        LogUtil.logger(MediaHelper.TAG, "录像回调resultCode：$resultCode")
        val outputUri = uri
        if (resultCode != Activity.RESULT_OK) {
            cleanupCancelledOutput(outputUri)
            uri = null
            outputFile = null
            return Uri.EMPTY
        }
        return outputUri ?: Uri.EMPTY
    }

    private fun cleanupCancelledOutput(outputUri: Uri?) {
        if (outputUri == null || outputUri == Uri.EMPTY) {
            return
        }
        val ctx = appContext
        try {
            val file = outputFile
            if (file != null) {
                if (file.exists() && !file.delete()) {
                    LogUtil.logger(MediaHelper.TAG, "取消录像：临时文件删除失败 ${file.absolutePath}")
                }
                return
            }
            if (ctx != null && ContentResolver.SCHEME_CONTENT == outputUri.scheme) {
                val deleted = ctx.contentResolver.delete(outputUri, null, null)
                LogUtil.logger(MediaHelper.TAG, "取消录像：清理 MediaStore 行 deleted=$deleted uri=$outputUri")
            }
        } catch (e: Exception) {
            LogUtil.logger(MediaHelper.TAG, "取消录像清理失败：${e.message}")
        }
    }
}
