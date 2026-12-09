package io.coderf.arklab.media.sheet.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import android.util.Size
import android.widget.ImageView
import io.coderf.arklab.core.utils.CoreExecutors
import io.coderf.arklab.media.sheet.model.AlbumMedia

/**
 * 网格缩略图加载器。优先系统缩略图，低版本再采样解码。
 *
 * 解码走 [CoreExecutors.bounded]，回主线程用 [CoreExecutors.main]；
 * 进程级共享池，[clear] 只清缓存，不可 shutdown。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 9:25
 */
class AlbumThumbnailLoader(
    context: Context,
) {
    /** 应用级 Context */
    private val appContext = context.applicationContext

    /** mediaId → 缩略图缓存 */
    private val cache = LruCache<Long, Bitmap>(48)

    /**
     * 异步加载缩略图。
     *
     * @param target 目标 ImageView，用 [AlbumMedia.id] 做 tag 防错位
     * @param sizePx 期望边长像素
     */
    fun load(target: ImageView, media: AlbumMedia, sizePx: Int) {
        target.tag = media.id
        cache.get(media.id)?.let {
            target.setImageBitmap(it)
            return
        }
        target.setImageDrawable(null)
        CoreExecutors.bounded().execute {
            val bitmap = decode(media, sizePx)
            if (bitmap != null) {
                cache.put(media.id, bitmap)
            }
            CoreExecutors.main().execute {
                if (target.tag == media.id && bitmap != null) {
                    target.setImageBitmap(bitmap)
                }
            }
        }
    }

    /** 清空缓存；共享线程池勿 shutdown */
    fun clear() {
        cache.evictAll()
    }

    /** 优先 loadThumbnail，失败再按类型兜底 */
    private fun decode(media: AlbumMedia, sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                return appContext.contentResolver.loadThumbnail(media.uri, Size(sizePx, sizePx), null)
            } catch (_: Exception) {
            }
        }
        if (media.video) {
            return decodeVideoFrame(media)
        }
        return decodeSampled(media, sizePx)
    }

    /** 取视频首帧 */
    private fun decodeVideoFrame(media: AlbumMedia): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, media.uri)
            retriever.getFrameAtTime(0)
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    /** 图片按目标尺寸采样解码 */
    private fun decodeSampled(media: AlbumMedia, sizePx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(media.uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > sizePx * 2 && bounds.outHeight / sample > sizePx * 2) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            appContext.contentResolver.openInputStream(media.uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        } catch (_: Exception) {
            null
        }
    }
}
