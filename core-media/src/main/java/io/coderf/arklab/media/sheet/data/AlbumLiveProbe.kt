package io.coderf.arklab.media.sheet.data

import android.content.Context
import io.coderf.arklab.core.utils.CoreExecutors
import io.coderf.arklab.media.compress.image.MotionPhotoCompat
import io.coderf.arklab.media.sheet.model.AlbumMedia
import java.util.concurrent.ConcurrentHashMap

/**
 * 判断网格图片是不是实况图。
 *
 * 探测规则与 core-base MotionPhotoResolver 的 XMP 标记一致，
 * 走 [MotionPhotoCompat.looksLikeMotionPhoto]，只读文件头。
 * 后台任务投递 [CoreExecutors.bounded]；[clear] 只清缓存，不可 shutdown 共享池。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 16:55
 * @updated 2026/12/8 9:25
 */
class AlbumLiveProbe(
    context: Context,
) {
    /** 应用级 Context，避免持有 Dialog/Activity */
    private val appContext = context.applicationContext

    /** mediaId → 是否实况；探测后写入，绑定时可先读缓存 */
    private val cache = ConcurrentHashMap<Long, Boolean>()

    /**
     * 读取已探测结果。
     *
     * @return null 表示尚未探测
     */
    fun cached(id: Long): Boolean? = cache[id]

    /**
     * 异步探测。视频直接跳过；已缓存则同步回调。
     *
     * @param onResult 回传 mediaId 与是否实况，可能在后台线程
     */
    fun probe(media: AlbumMedia, onResult: (Long, Boolean) -> Unit) {
        if (media.video) {
            return
        }
        cache[media.id]?.let {
            onResult(media.id, it)
            return
        }
        CoreExecutors.bounded().execute {
            val live = try {
                MotionPhotoCompat.looksLikeMotionPhoto(appContext, media.uri)
            } catch (_: Exception) {
                false
            }
            cache[media.id] = live
            onResult(media.id, live)
        }
    }

    /** 清空探测缓存；共享线程池勿 shutdown */
    fun clear() {
        cache.clear()
    }
}
