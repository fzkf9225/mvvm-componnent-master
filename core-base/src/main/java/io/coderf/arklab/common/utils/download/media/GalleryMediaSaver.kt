package io.coderf.arklab.common.utils.download.media

import android.content.Context
import android.os.Environment
import com.bumptech.glide.Glide
import io.coderf.arklab.common.api.Config
import io.coderf.arklab.common.enums.AttachmentTypeEnum
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.core.utils.FileUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ExecutionException

/**
 * 大图预览「保存到本地/相册」：基于 Glide 取源（可吃缓存），再写入公共相册并通知图库。
 *
 * 支持 Glide 可加载的多种数据源（网络 URL、本地 path、Uri、资源 id 等）。
 * 不经过 [DownloadClient]；网络文件下载请继续用 DownloadClient。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/2 14:10
 */
object GalleryMediaSaver {

    private const val TAG = "GalleryMediaSaver"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /**
     * 异步保存；成功/失败回调均在主线程。
     *
     * @param source Glide 可加载对象；`null` / 空白字符串会失败
     * @param fileType 业务类型，默认 image；`video` 落到 Movies
     * @return 可用于取消的 [Job]
     */
    @JvmStatic
    @JvmOverloads
    fun saveAsync(
        context: Context,
        source: Any?,
        fileType: String? = AttachmentTypeEnum.IMAGE.typeValue,
        onSuccess: (File) -> Unit,
        onFailed: (String) -> Unit,
    ): Job {
        val appContext = context.applicationContext
        return scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    saveBlocking(appContext, source, fileType)
                }
            }
            result.fold(
                onSuccess = onSuccess,
                onFailure = { error ->
                    val message = error.message?.takeIf { it.isNotBlank() } ?: "保存失败"
                    LogUtil.loggerE(TAG, "保存失败: $message", error)
                    onFailed(message)
                },
            )
        }
    }

    /**
     * 挂起保存；请在 IO / 默认调度器调用。
     */
    @JvmStatic
    @Throws(Exception::class)
    suspend fun save(
        context: Context,
        source: Any?,
        fileType: String? = AttachmentTypeEnum.IMAGE.typeValue,
    ): File = withContext(Dispatchers.IO) {
        saveBlocking(context.applicationContext, source, fileType)
    }

    @Throws(Exception::class)
    private fun saveBlocking(
        context: Context,
        source: Any?,
        fileType: String?,
    ): File {
        val model = normalizeSource(source)
            ?: throw IllegalArgumentException("保存地址为空")

        val resolvedType = fileType?.takeIf { it.isNotBlank() }
            ?: AttachmentTypeEnum.IMAGE.typeValue
        val isVideo = AttachmentTypeEnum.VIDEO.typeValue.equals(resolvedType, ignoreCase = true)

        val extension = resolveExtension(model, isVideo)
        val publicRoot = when {
            isVideo -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            AttachmentTypeEnum.IMAGE.typeValue.equals(resolvedType, ignoreCase = true) ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            else -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
        }
        val folderName = Config.getInstance().folderName
        val subDir = File(publicRoot, FileUtil.getDefaultBasePath(context, folderName))
        if (!subDir.exists() && !subDir.mkdirs()) {
            throw IllegalStateException("无法创建保存目录")
        }
        val prefix = if (isVideo) "VIDEO_" else "IMG_"
        val baseName = FileUtil.getNoRepeatFileName(subDir, prefix, ".$extension")
        val destFile = File(subDir, "$baseName.$extension")

        val future = Glide.with(context)
            .downloadOnly()
            .load(model)
            .submit()
        try {
            val cached = try {
                future.get()
            } catch (e: ExecutionException) {
                throw e.cause ?: e
            } ?: throw IllegalStateException("文件保存失败")

            val copied = FileUtil.copyFile(cached.absolutePath, destFile.absolutePath)
            if (!copied) {
                throw IllegalStateException("文件写入失败")
            }
            FileUtil.notifyGallery(context, destFile)
            return destFile
        } finally {
            future.cancel(true)
        }
    }

    private fun normalizeSource(source: Any?): Any? {
        return when (source) {
            null -> null
            is String -> source.trim().takeIf { it.isNotEmpty() }
            else -> source
        }
    }

    private fun resolveExtension(model: Any, isVideo: Boolean): String {
        val fromPath = when (model) {
            is String -> FileUtil.getFileExtension(model).orEmpty().trim()
            is File -> FileUtil.getFileExtension(model.absolutePath).orEmpty().trim()
            else -> ""
        }.removePrefix(".")
        if (fromPath.isNotEmpty()) {
            return fromPath
        }
        return if (isVideo) "mp4" else "jpg"
    }
}
