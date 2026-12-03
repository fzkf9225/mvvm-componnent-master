package io.coderf.arklab.common.utils.common

import android.content.Context
import android.os.Environment
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.cache.ExternalPreferredCacheDiskCacheFactory
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory
import io.coderf.arklab.core.utils.FileUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 缓存工具：Glide 图片缓存 + 应用内外 cache 目录。
 *
 * 耗时操作请用协程 API；Loading / Toast 由 ViewModel `launchRequest` 配置，本类不碰 UI。
 *
 * ```
 * launchRequest(RequestOptions(loadingMessage = "缓存清理中，请稍后...")) {
 *     CacheUtil.getInstance().clearCache(context)
 *     val size = CacheUtil.getInstance().calculateCacheSize(context)
 * }
 * ```
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/3
 */
class CacheUtil private constructor() {

    /**
     * 清除图片磁盘缓存（须在后台线程；[clearCache] 内部已切换）。
     */
    fun clearImageDiskCache(context: Context) {
        try {
            Glide.get(context).clearDiskCache()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 清除图片内存缓存（须在主线程）。
     */
    fun clearImageMemoryCache(context: Context) {
        try {
            Glide.get(context).clearMemory()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 清除图片磁盘 + 外部 Glide 目录；内存缓存在 [clearCache] 中于主线程清理。
     */
    private fun clearImageDiskAndExternal(context: Context) {
        clearImageDiskCache(context)
        val imageExternalCatchDir =
            context.externalCacheDir?.toString() + ExternalPreferredCacheDiskCacheFactory.DEFAULT_DISK_CACHE_DIR
        deleteFolderFile(imageExternalCatchDir, true)
    }

    /**
     * 获取 Glide 内部磁盘缓存大小（格式化字符串）。
     */
    fun getGlideCacheSize(context: Context): String {
        return try {
            FileUtil.formatFileSize(
                getFolderSize(
                    File(
                        context.cacheDir.toString() + File.separator +
                            InternalCacheDiskCacheFactory.DEFAULT_DISK_CACHE_DIR
                    )
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    /**
     * 计算应用总缓存大小（内部 + 外部 + Glide 目录），挂起，默认 [Dispatchers.IO]。
     */
    suspend fun calculateCacheSize(context: Context): String =
        withContext(Dispatchers.IO) {
            calculateCacheSizeSync(context)
        }

    /**
     * 同步计算缓存大小。供 DataBinding 等无法 suspend 的场景；勿在主线程扫超大目录。
     */
    fun calculateCacheSizeSync(context: Context): String {
        var cacheSize = 0L
        try {
            cacheSize += getFolderSize(context.cacheDir)
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                context.externalCacheDir?.let { cacheSize += getFolderSize(it) }
            }
            val glideInternalCache = File(
                context.cacheDir.toString() + File.separator +
                    InternalCacheDiskCacheFactory.DEFAULT_DISK_CACHE_DIR
            )
            if (glideInternalCache.exists()) {
                cacheSize += getFolderSize(glideInternalCache)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return FileUtil.formatFileSize(cacheSize)
    }

    /**
     * 清理应用内外 cache + Glide（磁盘在 IO，内存回主线程），无 UI。
     */
    suspend fun clearCache(context: Context) {
        withContext(Dispatchers.IO) {
            deleteFolderFile(context.cacheDir.absolutePath, false)
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                context.externalCacheDir?.absolutePath?.let { deleteFolderFile(it, false) }
            }
            clearImageDiskAndExternal(context)
        }
        withContext(Dispatchers.Main.immediate) {
            clearImageMemoryCache(context)
        }
    }

    /**
     * 指定目录递归大小（字节）。
     */
    @Throws(Exception::class)
    fun getFolderSize(file: File?): Long {
        if (file == null) return 0L
        var size = 0L
        try {
            val fileList = file.listFiles() ?: return 0L
            for (child in fileList) {
                size += if (child.isDirectory) {
                    getFolderSize(child)
                } else {
                    child.length()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return size
    }

    /**
     * 删除目录下文件；[deleteThisPath] 为 true 时再删路径自身。
     */
    fun deleteFolderFile(filePath: String?, deleteThisPath: Boolean) {
        if (filePath.isNullOrEmpty()) return
        try {
            val file = File(filePath)
            if (file.isDirectory) {
                file.listFiles()?.forEach { child ->
                    deleteFolderFile(child.absolutePath, true)
                }
            }
            if (deleteThisPath && file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        @JvmStatic
        fun getInstance(): CacheUtil = Holder.INSTANCE

        /**
         * @deprecated 请用 [FileUtil.formatFileSize]；保留仅为二进制兼容旧调用。
         */
        @JvmStatic
        @Deprecated(
            message = "Use FileUtil.formatFileSize",
            replaceWith = ReplaceWith(
                "FileUtil.formatFileSize(size.toLong())",
                "io.coderf.arklab.core.utils.FileUtil"
            )
        )
        fun getFormatSize(size: Double): String = FileUtil.formatFileSize(size.toLong())

        private object Holder {
            val INSTANCE = CacheUtil()
        }
    }
}
