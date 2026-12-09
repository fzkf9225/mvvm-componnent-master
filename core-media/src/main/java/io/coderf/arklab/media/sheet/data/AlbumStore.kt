package io.coderf.arklab.media.sheet.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import io.coderf.arklab.media.R
import io.coderf.arklab.media.sheet.AlbumFilter
import io.coderf.arklab.media.sheet.model.AlbumBucket
import io.coderf.arklab.media.sheet.model.AlbumBucketKind
import io.coderf.arklab.media.sheet.model.AlbumMedia

/**
 * 分页读取 MediaStore 相册桶和媒体。
 *
 * 图片走 [MediaStore.Images]，视频走 [MediaStore.Video]；查询在调用线程执行，由界面切到后台。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 8:50
 */
class AlbumStore(
    context: Context,
    /** 图片 / 视频 / 混选过滤 */
    private val filter: AlbumFilter,
) {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver
    private val imageCollection: Uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    private val videoCollection: Uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

    /**
     * 最近项目、所有视频（视频或混选时），以及各系统相册。相机、截屏靠名称靠前。
     */
    fun loadBuckets(): List<AlbumBucket> {
        val recent = loadPage(recentBucket(), 0, 1)
        val buckets = LinkedHashMap<String, BucketAcc>()
        if (filter != AlbumFilter.VIDEO) {
            collectBuckets(buckets, imageCollection)
        }
        if (filter != AlbumFilter.IMAGE) {
            collectBuckets(buckets, videoCollection)
        }
        val ordered = buckets.values.sortedWith(
            compareBy<BucketAcc> { rank(it.name) }.thenByDescending { it.count },
        )
        val result = ArrayList<AlbumBucket>(ordered.size + 2)
        result.add(
            AlbumBucket(
                id = RECENT_ID,
                bucketId = null,
                name = appContext.getString(R.string.media_sheet_recent),
                count = countFor(filter),
                coverUri = recent.firstOrNull()?.uri,
                kind = AlbumBucketKind.RECENT,
            ),
        )
        if (filter != AlbumFilter.IMAGE) {
            val videoPage = loadPage(allVideoBucket(), 0, 1)
            result.add(
                AlbumBucket(
                    id = ALL_VIDEO_ID,
                    bucketId = null,
                    name = appContext.getString(R.string.media_sheet_all_video),
                    count = countOf(videoCollection, null),
                    coverUri = videoPage.firstOrNull()?.uri,
                    kind = AlbumBucketKind.ALL_VIDEO,
                ),
            )
        }
        ordered.forEach { acc ->
            result.add(
                AlbumBucket(
                    id = acc.bucketId,
                    bucketId = acc.bucketId,
                    name = acc.name,
                    count = acc.count,
                    coverUri = acc.coverUri,
                    kind = AlbumBucketKind.BUCKET,
                ),
            )
        }
        return result
    }

    /** 当前筛选下的「最近项目」桶，列表还没加载完时用来拉第一页 */
    fun recentBucket(): AlbumBucket {
        return AlbumBucket(
            id = RECENT_ID,
            bucketId = null,
            name = appContext.getString(R.string.media_sheet_recent),
            count = 0,
            coverUri = null,
            kind = AlbumBucketKind.RECENT,
        )
    }

    /**
     * 按「最新在上」取一页。返回条数小于 [limit] 表示没有更多。
     *
     * 排序键优先 DATE_MODIFIED，再和 DATE_TAKEN（毫秒转秒）取较大值，
     * 贴近系统相册 / 微信「最近项目」。
     *
     * @param offset 起始下标
     * @param limit 本页条数
     */
    fun loadPage(bucket: AlbumBucket, offset: Int, limit: Int): List<AlbumMedia> {
        val bucketId = if (bucket.kind == AlbumBucketKind.BUCKET) bucket.bucketId else null
        return when {
            bucket.kind == AlbumBucketKind.ALL_VIDEO || filter == AlbumFilter.VIDEO ->
                queryMedia(videoCollection, bucketId, offset, limit, video = true)
            filter == AlbumFilter.IMAGE ->
                queryMedia(imageCollection, bucketId, offset, limit, video = false)
            else -> mergePage(bucketId, offset, limit)
        }
    }

    /**
     * 图片库和视频库分开查再按时间合并。
     * Files 表在部分机型上不返回视频，所以不走 Files。
     */
    private fun mergePage(bucketId: String?, offset: Int, limit: Int): List<AlbumMedia> {
        val window = offset + limit
        val images = queryMedia(imageCollection, bucketId, 0, window, video = false)
        val videos = queryMedia(videoCollection, bucketId, 0, window, video = true)
        return newestFirst(images + videos)
            .drop(offset)
            .take(limit)
    }

    /** 单库分页查询；查完再按统一时间键内存倒序，避免部分 OEM 忽略 Bundle 排序 */
    private fun queryMedia(
        collection: Uri,
        bucketId: String?,
        offset: Int,
        limit: Int,
        video: Boolean,
    ): List<AlbumMedia> {
        val projection = if (video) {
            arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.DATE_ADDED,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.DATE_TAKEN,
                MediaStore.Video.VideoColumns.DURATION,
                MediaStore.MediaColumns.SIZE,
            )
        } else {
            arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.DATE_ADDED,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.DATE_TAKEN,
                MediaStore.MediaColumns.SIZE,
            )
        }
        val (selection, args) = bucketSelection(bucketId)
        val queryArgs = Bundle().apply {
            if (selection != null) {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, args)
            }
            // 官方 Bundle 排序：修改时间倒序；SQL_SORT_ORDER 作兼容兜底
            putStringArray(
                ContentResolver.QUERY_ARG_SORT_COLUMNS,
                arrayOf(MediaStore.MediaColumns.DATE_MODIFIED),
            )
            putInt(
                ContentResolver.QUERY_ARG_SORT_DIRECTION,
                ContentResolver.QUERY_SORT_DIRECTION_DESCENDING,
            )
            putString(
                ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC, ${MediaStore.MediaColumns._ID} DESC",
            )
            putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
            putInt(ContentResolver.QUERY_ARG_OFFSET, offset)
        }
        val items = ArrayList<AlbumMedia>(limit)
        resolver.query(collection, projection, queryArgs, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val modifiedCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val takenCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
            val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
            val durationCol = cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val dateAddedSec = cursor.getLong(addedCol)
                val dateModifiedSec = if (modifiedCol >= 0) cursor.getLong(modifiedCol) else 0L
                // DATE_TAKEN 是毫秒
                val dateTakenSec = if (takenCol >= 0) {
                    val takenMs = cursor.getLong(takenCol)
                    if (takenMs > 0L) takenMs / 1000L else 0L
                } else {
                    0L
                }
                items.add(
                    AlbumMedia(
                        id = id,
                        uri = ContentUris.withAppendedId(collection, id),
                        mime = cursor.getString(mimeCol).orEmpty(),
                        dateAdded = maxOf(dateModifiedSec, dateTakenSec, dateAddedSec),
                        durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L,
                        video = video,
                        sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L,
                    ),
                )
            }
        }
        return newestFirst(items)
    }

    /** 时间新的在前；同秒时 id 大的在前 */
    private fun newestFirst(items: List<AlbumMedia>): List<AlbumMedia> {
        return items.sortedWith(
            compareByDescending<AlbumMedia> { it.dateAdded }.thenByDescending { it.id },
        )
    }

    /** 扫描某一库的 BUCKET 聚合 */
    private fun collectBuckets(
        buckets: LinkedHashMap<String, BucketAcc>,
        collection: Uri,
    ) {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.BUCKET_ID,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED,
        )
        resolver.query(
            collection,
            projection,
            pendingSelection(),
            pendingArgs(),
            "${MediaStore.MediaColumns.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val bucketCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_ID)
            val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            if (bucketCol < 0) {
                return
            }
            while (cursor.moveToNext()) {
                val bucketId = cursor.getString(bucketCol) ?: continue
                val name = if (nameCol >= 0) {
                    cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: bucketId
                } else {
                    bucketId
                }
                val acc = buckets.getOrPut(bucketId) { BucketAcc(bucketId, name) }
                acc.count++
                val date = cursor.getLong(dateCol)
                if (date >= acc.coverDate) {
                    acc.coverDate = date
                    acc.coverUri = ContentUris.withAppendedId(collection, cursor.getLong(idCol))
                }
            }
        }
    }

    private fun countFor(current: AlbumFilter): Int {
        return when (current) {
            AlbumFilter.IMAGE -> countOf(imageCollection, null)
            AlbumFilter.VIDEO -> countOf(videoCollection, null)
            AlbumFilter.BOTH -> countOf(imageCollection, null) + countOf(videoCollection, null)
        }
    }

    private fun countOf(collection: Uri, bucketId: String?): Int {
        val (selection, args) = bucketSelection(bucketId)
        resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            selection,
            args,
            null,
        )?.use { return it.count }
        return 0
    }

    private fun bucketSelection(bucketId: String?): Pair<String?, Array<String>?> {
        val pending = pendingSelection()
        return if (bucketId.isNullOrEmpty()) {
            pending to pendingArgs()
        } else if (pending == null) {
            "${MediaStore.MediaColumns.BUCKET_ID}=?" to arrayOf(bucketId)
        } else {
            "$pending AND ${MediaStore.MediaColumns.BUCKET_ID}=?" to arrayOf(bucketId)
        }
    }

    /** API 29+ 过滤未完成写入的条目 */
    private fun pendingSelection(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return null
        }
        return "${MediaStore.MediaColumns.IS_PENDING}=0"
    }

    private fun pendingArgs(): Array<String>? = null

    private fun allVideoBucket(): AlbumBucket {
        return AlbumBucket(
            id = ALL_VIDEO_ID,
            bucketId = null,
            name = appContext.getString(R.string.media_sheet_all_video),
            count = 0,
            coverUri = null,
            kind = AlbumBucketKind.ALL_VIDEO,
        )
    }

    /** 相机、截屏排前面，其余按数量 */
    private fun rank(name: String): Int {
        val lower = name.lowercase()
        if (lower == "camera" || name == "相机" || name == "相機") {
            return 0
        }
        if (lower.contains("screenshot") || name.contains("截屏") || name.contains("截图") || name.contains("截圖")) {
            return 1
        }
        return 2
    }

    /** 扫描过程中的桶累加器 */
    private class BucketAcc(
        val bucketId: String,
        val name: String,
    ) {
        var count: Int = 0
        var coverDate: Long = Long.MIN_VALUE
        var coverUri: Uri? = null
    }

    companion object {
        /** 默认分页大小 */
        const val PAGE_SIZE = 80

        /** 「最近项目」合成桶 id */
        const val RECENT_ID = "recent"

        /** 「所有视频」合成桶 id */
        const val ALL_VIDEO_ID = "all_video"
    }
}
