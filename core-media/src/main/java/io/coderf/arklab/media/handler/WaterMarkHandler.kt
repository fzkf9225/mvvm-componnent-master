package io.coderf.arklab.media.handler

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.bean.MediaBean
import io.coderf.arklab.media.enums.MediaTypeEnum
import io.coderf.arklab.media.utils.MediaUtil
import java.io.File

/**
 * 水印处理 Handler（运行在 MediaHelper 后台 Looper）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/8/6 9:29
 * @updated 2026/12/1
 */
class WaterMarkHandler(
    private val mediaHelper: MediaHelper,
    looper: Looper,
) : Handler(looper) {

    companion object {
        /** 通过 Message 携带水印操作编号，确保并发任务结果关联正确。 */
        const val OPERATION_ID_KEY = "media.watermark.operation_id"
    }

    override fun handleMessage(msg: Message) {
        super.handleMessage(msg)
        if (mediaHelper.isReleased()) {
            return
        }
        val operationId = msg.data.getLong(OPERATION_ID_KEY)
        if (msg.obj == null) {
            if (mediaHelper.getMediaBuilder().isShowLoading()) {
                mediaHelper.getUIController().hideLoading()
            }
            mediaHelper.postWaterMarkResult(MediaBean(ArrayList(), MediaTypeEnum.IMAGE), operationId)
            return
        }
        val bitmapOld = msg.obj as Bitmap
        val alpha = msg.arg1
        val builder = mediaHelper.getMediaBuilder()
        val bitmapNew = MediaUtil.createWatermark(
            bitmapOld,
            builder.getWaterMark(),
            alpha,
            builder.getWaterMarkTextSize(),
            builder.getWaterMarkTextColor(),
        )
        val outputFile = builder.buildImageOutputFile("IMAGE_WM_")
        val saved = MediaUtil.saveBitmap(bitmapNew, outputFile.absolutePath)
        if (builder.isShowLoading()) {
            mediaHelper.getUIController().hideLoading()
        }
        if (saved && outputFile.isFile) {
            mediaHelper.postWaterMarkResult(
                MediaBean(
                    listOf(builder.fileProviderUri(outputFile)),
                    MediaTypeEnum.IMAGE,
                ),
                operationId,
            )
        } else {
            mediaHelper.postWaterMarkResult(MediaBean(ArrayList(), MediaTypeEnum.IMAGE), operationId)
        }
        if (bitmapNew != null && bitmapNew !== bitmapOld && !bitmapNew.isRecycled) {
            bitmapNew.recycle()
        }
        if (!bitmapOld.isRecycled) {
            bitmapOld.recycle()
        }
    }
}
